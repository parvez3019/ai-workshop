#!/usr/bin/env bash
# Black-box graders for the workshop exercises. Run on the host (needs bash + git), from a committed branch.
#
#   ./scripts/grade.sh ex0 | ex1 | ex2 | ex3 | ex4   grade the last commit for that exercise
#   ./scripts/grade.sh ex5 <before-ref>             grade a "fix the system" change against the commit before it
#   ./scripts/grade.sh compare                      Ex 0 and Ex 1 scorecards side by side
#   Add --docker to build in Docker (docker compose) instead of ./mvnw.
#
# Grader cases live in graders/. Coding agents must not read that folder; only this script uses it.
# Graders for exercises you haven't done yet fail. That's expected.
set -uo pipefail

ROOT="$(git rev-parse --show-toplevel)" || exit 2
cd "$ROOT"
G="$ROOT/graders"
EX="${1:-}"
[[ $# -gt 0 ]] && shift
DOCKER=0
POS=()
for a in "$@"; do
  if [[ "$a" == "--docker" ]]; then DOCKER=1; else POS+=("$a"); fi
done

PASSED=0
TOTAL=0
pass() { PASSED=$((PASSED + 1)); TOTAL=$((TOTAL + 1)); echo "  PASS  $*"; }
fail() { TOTAL=$((TOTAL + 1)); echo "  FAIL  $*"; }
info() { echo "        $*"; }

WORKTREES=()
cleanup() {
  for t in ${WORKTREES[@]+"${WORKTREES[@]}"}; do
    git -C "$ROOT" worktree remove --force "$t" >/dev/null 2>&1
    rm -rf "$t"
  done
  git -C "$ROOT" worktree prune
}
trap cleanup EXIT
trap 'echo; echo "interrupted"; exit 130' INT TERM

require_clean() {
  if [[ -n "$(git status --porcelain)" ]]; then
    echo "commit first: grade.sh grades your last commit, and you have uncommitted changes."
    exit 2
  fi
}

base_branch() { # where exercises branch from
  if git rev-parse -q --verify origin/main >/dev/null; then echo origin/main; else echo main; fi
}

checkpoint() { # checkpoint <name>: the remote copy if there is one, else the local branch
  if git rev-parse -q --verify "origin/$1" >/dev/null; then echo "origin/$1"
  elif git rev-parse -q --verify "$1" >/dev/null; then echo "$1"
  else echo ""; fi
}

new_worktree() { # new_worktree <ref>: detached copy outside the repo, in $WT
  WT="$(mktemp -d "${TMPDIR:-/tmp}/grade-XXXXXX")"
  rmdir "$WT"
  git worktree add -q --detach "$WT" "$1" || { echo "cannot check out $1"; exit 2; }
  WORKTREES+=("$WT")
}

run_tests() { # run_tests <worktree> <scenario dir relative to worktree, or ""> [extra -D flags...]
  local wt="$1" rel="$2"
  shift 2
  local props=("$@")
  [[ -n "$rel" ]] && props+=("-Dscenario.dir=$rel") # relative to the worktree: same for native, Docker and Windows
  rm -rf "$wt/target/scenario-results.tsv" "$wt/target/surefire-reports"
  if ((DOCKER)); then
    (cd "$wt" && docker compose run --rm test mvn -B -q test ${props[@]+"${props[@]}"}) >"$wt/.grade.log" 2>&1
    # Linux: the container writes target/ as root; hand it back so cleanup and the next run can delete it
    (cd "$wt" && docker compose run --rm test chown -R "$(id -u):$(id -g)" target) >/dev/null 2>&1
  else
    (cd "$wt" && ./mvnw -B -q test ${props[@]+"${props[@]}"}) >"$wt/.grade.log" 2>&1
  fi
  RESULTS="$wt/target/scenario-results.tsv"
  if [[ ! -f "$RESULTS" ]]; then
    echo "  The build failed before any scenario ran. Last lines:"
    tail -15 "$wt/.grade.log" | sed 's/^/    /'
    : >"$RESULTS"
  fi
}

run_grader_rows() { # run_grader_rows <worktree> <files...>: copy grader files in and run only them
  local wt="$1"
  shift
  mkdir -p "$wt/.grader"
  cp -R "$@" "$wt/.grader/"
  run_tests "$wt" ".grader"
}

report_rows() { # one PASS/FAIL line per scenario row in $RESULTS; returns 1 if none ran
  [[ -s "$RESULTS" ]] || { fail "no scenario rows ran"; return 1; }
  while IFS=$'\t' read -r outcome name message; do
    if [[ "$outcome" == "PASS" ]]; then pass "$name"; else fail "$name: $message"; fi
  done <"$RESULTS"
}

failing_rows() { # names of failing rows in $1, sorted
  awk -F'\t' '$1=="FAIL"{print $2}' "$1" | sort
}

summary() {
  echo
  if ((PASSED == TOTAL && TOTAL > 0)); then
    echo "RESULT $EX: PASS ($PASSED/$TOTAL checks)"
    exit 0
  fi
  echo "RESULT $EX: FAIL ($PASSED/$TOTAL checks)"
  exit 1
}

# ---------- Ex 0 / Ex 1: before and after ----------

scorecard() {
  local base rows lines tests questions minutes note file
  base="$(base_branch)"
  rows="$PASSED/$TOTAL"
  lines="$(git diff --shortstat "$base"...HEAD | sed 's/^ //')"
  tests="$(git diff --name-only "$base"...HEAD -- src/test | wc -l | tr -d ' ')"
  questions="-"; minutes="-"; note="-"
  if [[ -t 0 ]]; then
    echo
    read -r -p "How many questions did the agent ask before writing code? " questions
    read -r -p "Minutes it took: " minutes
    read -r -p "One-line note: " note
  fi
  mkdir -p .workshop
  file=".workshop/scorecard-$EX.txt"
  {
    echo "grader rows passed|$rows"
    echo "lines changed vs main|${lines:-none}"
    echo "test files changed|$tests"
    echo "questions before code|${questions:--}"
    echo "minutes|${minutes:--}"
    echo "note|${note:--}"
  } >"$file"
  echo
  echo "Scorecard saved to $file"
  sed 's/|/: /' "$file" | sed 's/^/  /'
  push_scorecard "$file"
}

push_scorecard() { # push_scorecard <file>: commit it as <ex>.txt on scorecards/<you> and push, without touching your branch
  local file="$1" who branch parent blob tree commit idx
  who="$(git config user.name || whoami)"
  who="$(echo "$who" | tr '[:upper:]' '[:lower:]' | tr -cs 'a-z0-9' '-' | sed 's/^-//;s/-$//')"
  branch="scorecards/${who:-anonymous}"
  git fetch -q origin "$branch:refs/remotes/origin/$branch" 2>/dev/null
  parent="$(git rev-parse -q --verify "refs/remotes/origin/$branch")" ||
    parent="$(git rev-parse -q --verify "refs/heads/$branch")"
  idx="$(mktemp "${TMPDIR:-/tmp}/grade-index-XXXXXX")"
  blob="$(git hash-object -w "$file")"
  # A private index builds the commit; the working tree and the checked-out branch stay as they are.
  if [[ -n "$parent" ]]; then GIT_INDEX_FILE="$idx" git read-tree "$parent"; else rm -f "$idx"; fi
  GIT_INDEX_FILE="$idx" git update-index --add --cacheinfo "100644,$blob,$EX.txt"
  tree="$(GIT_INDEX_FILE="$idx" git write-tree)"
  rm -f "$idx"
  commit="$(git commit-tree "$tree" ${parent:+-p "$parent"} -m "Scorecard $EX for $(git rev-parse --short HEAD)")"
  git update-ref "refs/heads/$branch" "$commit"
  if git push -q origin "refs/heads/$branch" 2>/dev/null; then
    echo "Scorecard pushed to origin/$branch"
  else
    echo "Could not push the scorecard. Push it later: git push origin $branch"
  fi
}

grade_moderation() {
  require_clean
  echo "Grading $(git rev-parse --short HEAD) for $EX (moderation)..."
  new_worktree HEAD
  run_grader_rows "$WT" "$G/ex0/moderation.csv"
  report_rows
  scorecard
  summary
}

compare() {
  local before=.workshop/scorecard-ex0.txt after=.workshop/scorecard-ex1.txt
  [[ -f "$before" && -f "$after" ]] || { echo "Run grade.sh ex0 (on before) and ex1 (on after) first."; exit 2; }
  printf '%-26s %-34s %s\n' "" "BEFORE (ex0)" "AFTER (ex1)"
  paste -d'|' "$before" "$after" | awk -F'|' '{printf "%-26s %-34s %s\n", $1, $2, $4}'
}

# ---------- Ex 2: context + spec ----------

grade_ex2() {
  require_clean
  local csv=src/test/resources/scenarios/lifecycle.csv base ref
  base="$(base_branch)"
  echo "Grading $(git rev-parse --short HEAD) for ex2 (context + spec)..."

  echo "AGENTS.md"
  if [[ -s AGENTS.md ]]; then
    if grep -qiE 'make (verify|test)|mvnw|docker compose' AGENTS.md; then pass "has the build/test command"; else fail "no build/test command (make verify / make test)"; fi
    if grep -q 'Clock' AGENTS.md; then pass "mentions the Clock rule"; else fail "no Clock rule"; fi
    if grep -q 'ActivationCheck' AGENTS.md; then pass "mentions ActivationCheck"; else fail "no ActivationCheck extension point"; fi
    if grep -q 'locked-paths' AGENTS.md; then pass "mentions .locked-paths"; else fail "no .locked-paths rule"; fi
  else
    fail "AGENTS.md is empty or missing"
  fi

  echo "lifecycle.csv"
  if [[ ! -f "$csv" ]]; then fail "$csv is missing"; summary; fi
  # Comment and blank lines are skipped (as the runner does); CRLF is tolerated.
  local skip='{sub(/\r$/, "")} /^#/ || NF==0 {next}'
  local bad
  bad="$(awk -F, "$skip"' !h++ {n=NF; next} NF!=n {print "    line " NR ": " NF " cells, header has " n}' "$csv")"
  if [[ -z "$bad" ]]; then
    pass "every row has the header's columns"
  else
    fail "rows with the wrong number of cells (use ; inside a cell, not ,):"
    echo "$bad"
    echo "  Fix these rows first: the runner can't read the file, so the other checks can't run."
    summary
  fi
  local col
  for col in tier category action day; do
    if ! awk -F, "$skip"' !h++ {for(i=1;i<=NF;i++) if ($i=="'"$col"'") f=1; exit} END{exit !f}' "$csv"; then
      fail "header has no '$col' column"
      summary
    fi
  done

  # column positions by header name
  local cols
  cols="$skip"' !h++ {for(i=1;i<=NF;i++) c[$i]=i; next}'
  local missing=""
  for action in submit approve reject edit renew; do
    awk -F, "$cols"' $c["tier"]=="core" && $c["action"]=="'"$action"'" {found=1} END{exit !found}' "$csv" || missing="$missing $action"
  done
  if [[ -z "$missing" ]]; then pass "core rows cover submit, approve, reject, edit, renew"; else fail "no core rows for:$missing"; fi

  if awk -F, "$cols"' { live = ($c["category"]=="cars") ? 30 : ($c["category"]=="mobiles") ? 15 : 60
        if ($c["day"]==live) on[$c["category"]]=1; if ($c["day"]==live+1) after[$c["category"]]=1 }
        END { for (k in on) if (k in after) exit 0; exit 1 }' "$csv"; then
    pass "expiry boundary: a category has rows on its expiry day and the day after"
  else
    fail "no expiry boundary (e.g. cars on day 30 and day 31)"
  fi

  if awk -F, "$cols"' $c["action"]=="renew" { live = ($c["category"]=="cars") ? 30 : ($c["category"]=="mobiles") ? 15 : 60
        d=$c["day"]; if (d==live-7 || d==live-8 || d==live+14 || d==live+15) found=1 } END{exit !found}' "$csv"; then
    pass "renewal window edge covered"
  else
    fail "no renewal window edge (e.g. cars renew on day 22/23 or 44/45)"
  fi

  echo "Spec PR"
  local touched
  touched="$(git diff --name-only "$base"...HEAD -- src/main)"
  if [[ -z "$touched" ]]; then pass "no production code changed (spec only)"; else fail "spec changes production code:"; echo "$touched" | sed 's/^/    /'; fi

  echo "Spec strength (mutation testing against the reference implementation)"
  ref="$(checkpoint ex3-done)"
  if [[ -z "$ref" ]]; then fail "no ex3-done branch: run git fetch origin"; summary; fi
  new_worktree "$ref"
  rm -f "$WT"/src/test/resources/scenarios/*.csv
  cp "$csv" "$WT/src/test/resources/scenarios/lifecycle.csv"
  local svc="$WT/src/main/java/com/olx/ads/service/AdService.java" baseline="$WT/.baseline" mutant_fails killed=0 n=0 name
  run_tests "$WT" ""
  failing_rows "$RESULTS" >"$baseline"
  for m in "$G"/ex2/mutants/*.sed; do
    name="$(basename "$m" .sed)"
    n=$((n + 1))
    sed -i.orig -f "$m" "$svc"
    if cmp -s "$svc" "$svc.orig"; then
      fail "mutant $name did not apply (grader out of date with ex3-done)"
      continue
    fi
    run_tests "$WT" ""
    mutant_fails="$(failing_rows "$RESULTS" | comm -13 "$baseline" -)"
    mv "$svc.orig" "$svc"
    if [[ -n "$mutant_fails" ]]; then
      killed=$((killed + 1))
      info "killed $name by: $(echo "$mutant_fails" | head -1)"
    else
      info "survived $name: no row noticed"
    fi
  done
  if ((killed >= n - 1)); then pass "killed $killed/$n mutants"; else fail "killed only $killed/$n mutants: add rows for the rules that survived"; fi
  if [[ -s "$baseline" ]]; then
    info "Rows that disagree with the reference (usually a different answer to a gap; discuss, don't fix):"
    sed 's/^/          /' "$baseline"
  fi
  summary
}

# ---------- Ex 3: TDD ----------

grade_ex3() {
  require_clean
  echo "Grading $(git rev-parse --short HEAD) for ex3 (lifecycle, test-first)..."
  new_worktree HEAD
  echo "Your core rows"
  run_tests "$WT" "" "-Dscenario.tier=core"
  report_rows
  echo "Hidden rows (rules the brief states plainly)"
  run_grader_rows "$WT" "$G/ex3/lifecycle-hidden.csv"
  report_rows
  echo "Locked files"
  if ./scripts/check-locked.sh >/dev/null 2>&1; then pass "check-locked.sh OK"; else fail "check-locked.sh: $(./scripts/check-locked.sh 2>&1 | head -1)"; fi
  summary
}

# ---------- Ex 4: parallel agents ----------

grade_ex4() {
  require_clean
  echo "Grading $(git rev-parse --short HEAD) for ex4 (price, search, quota)..."
  new_worktree HEAD
  echo "Task scenarios"
  run_tests "$WT" "" "-Dscenario.tier=price,search,quota"
  report_rows
  echo "What the review should have caught"
  cp "$G/ex4/QuotaRaceTest.java" "$WT/src/test/java/com/olx/ads/"
  run_grader_rows "$WT" "$G"/ex4/*.csv
  report_rows
  local race="$WT/target/surefire-reports/TEST-com.olx.ads.QuotaRaceTest.xml"
  if [[ -f "$race" ]] && ! grep -qE '<(failure|error)' "$race"; then
    pass "quota: two approvals at once can't both take the last slot"
  else
    fail "quota: two approvals at once both took the last slot (race)"
  fi
  echo "Locked files"
  if ./scripts/check-locked.sh >/dev/null 2>&1; then pass "check-locked.sh OK"; else fail "check-locked.sh: $(./scripts/check-locked.sh 2>&1 | head -1)"; fi
  summary
}

# ---------- Ex 5: fix the system ----------

grade_ex5() {
  require_clean
  local ref="${POS[0]:-}" any=0 rows_dir added header f
  [[ -n "$ref" ]] || { echo "usage: grade.sh ex5 <commit before your fix>"; exit 2; }
  git rev-parse -q --verify "$ref^{commit}" >/dev/null || { echo "unknown commit: $ref"; exit 2; }
  echo "Grading $(git rev-parse --short HEAD) against $ref for ex5 (fix the system)..."

  added="$(git diff "$ref" HEAD -- AGENTS.md | grep -c '^+[^+]')"
  if ((added > 0)); then pass "AGENTS.md: $added new line(s)"; any=1; fi
  added="$(git diff "$ref" HEAD -- .locked-paths | grep -c '^+[^+]')"
  if ((added > 0)); then pass ".locked-paths: $added new lock(s)"; any=1; fi

  rows_dir="$(mktemp -d "${TMPDIR:-/tmp}/grade-rows-XXXXXX")"
  WORKTREES+=("$rows_dir")
  for f in $(git diff --name-only "$ref" HEAD -- 'src/test/resources/scenarios/*.csv'); do
    [[ -f "$f" ]] || continue
    header="$(head -1 "$f")"
    added="$(git diff -U0 "$ref" HEAD -- "$f" | grep '^+[^+]' | sed 's/^+//' | grep -v '^#' | grep -vxF "$header")"
    [[ -n "$added" ]] || continue
    { echo "$header"; echo "$added"; } >"$rows_dir/$(basename "$f")"
  done
  if compgen -G "$rows_dir/*.csv" >/dev/null; then
    any=1
    echo "New scenario rows must be red before the fix and green after it"
    new_worktree "$ref"
    run_grader_rows "$WT" "$rows_dir"/*.csv
    local before="$RESULTS"
    while IFS=$'\t' read -r outcome name _; do
      if [[ "$outcome" == "FAIL" ]]; then pass "red before: $name"; else fail "already green before the fix (doesn't prove it): $name"; fi
    done <"$before"
    new_worktree HEAD
    run_grader_rows "$WT" "$rows_dir"/*.csv
    report_rows
  fi
  ((any)) || fail "no new AGENTS.md line, lock, or scenario row since $ref"
  summary
}

case "$EX" in
  ex0 | ex1) grade_moderation ;;
  ex2) grade_ex2 ;;
  ex3) grade_ex3 ;;
  ex4) grade_ex4 ;;
  ex5) grade_ex5 ;;
  compare) compare ;;
  *) sed -n '2,10p' "$0" | sed 's/^# \{0,1\}//'; exit 2 ;;
esac

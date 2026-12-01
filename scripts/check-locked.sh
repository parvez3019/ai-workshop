#!/usr/bin/env bash
# Fails if any path in .locked-paths differs from the commit this branch started from:
# the merge-base with its upstream if it tracks one, else the oldest entry in its reflog
# (where `git worktree add -b` created it). Override with: ./scripts/check-locked.sh <base-ref>
# Run on the host, not in Docker: worktree .git paths only resolve on the host.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

base="${1:-}"
if [[ -z "$base" ]]; then
  branch="$(git symbolic-ref --quiet --short HEAD || true)"
  if [[ -z "$branch" ]]; then
    echo "Detached HEAD: pass the base, e.g. ./scripts/check-locked.sh ex2-done" >&2
    exit 2
  fi
  if upstream="$(git rev-parse --abbrev-ref --symbolic-full-name '@{upstream}' 2>/dev/null)"; then
    # Tracks a remote branch (main, ex2-done after checkout): compare with it, so pulls don't count.
    base="$(git merge-base HEAD "$upstream")"
  else
    # Local branch (e.g. a worktree branch): where it was created.
    base="$(git reflog show --format=%H "refs/heads/$branch" 2>/dev/null | tail -n 1)"
    [[ -n "$base" ]] || base="$branch"
  fi
fi

paths=()
while IFS= read -r line || [[ -n "$line" ]]; do
  line="${line%%#*}"
  line="$(echo "$line" | xargs)"
  [[ -n "$line" ]] && paths+=("$line")
done < .locked-paths

if [[ ${#paths[@]} -eq 0 ]]; then
  echo "OK (no locked paths)"
  exit 0
fi

# Compares the working tree (committed or not) with the base commit.
changed="$(git diff --name-only "$base" -- "${paths[@]}")"
untracked="$(git ls-files --others --exclude-standard -- "${paths[@]}")"
if [[ -n "$changed$untracked" ]]; then
  echo "FAIL: locked files changed since $(git rev-parse --short "$base"):"
  printf '%s\n' $changed $untracked | sed 's/^/  /'
  exit 1
fi
echo "OK"

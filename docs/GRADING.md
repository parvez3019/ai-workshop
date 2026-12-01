# Grading and locked files

Both run on the host (bash + git; Windows: Git Bash or WSL), never inside the container.

## make grade
```bash
git add -A && git commit -m "..."     # it grades your last commit
make grade EX=ex2                     # ex0 … ex4
make grade EX=ex2 DOCKER=1            # build in Docker
make grade EX=ex5 BEFORE=<commit>     # Ex 5 compares with the commit before your fix
make compare                          # Ex 0 vs Ex 1 scorecards
```
How it works:
1. Refuses with "commit first" if you have uncommitted changes.
2. Checks out your last commit into a temporary worktree outside the repo.
3. Copies in the exercise's hidden cases from `graders/` and runs them through the HTTP API (black box).
4. Prints `PASS`/`FAIL` per check and `RESULT exN: PASS|FAIL (k/n checks)`; exit code 0 only on PASS.
5. Removes the temporary worktree (also on Ctrl-C).

Graders for exercises you haven't done yet fail. That's expected.

| Exercise | Checks |
|---|---|
| ex0, ex1 | Hidden moderation cases + a scorecard (cases passed, lines changed, test files, your answers) saved in `.workshop/` and pushed to `scorecards/<your git user.name>` |
| ex2 | AGENTS.md content, CSV shape and coverage, no production code in the spec, mutation testing of your CSV against a reference |
| ex3 | Your core rows, hidden rows for the plainly stated rules, locked files |
| ex4 | Task scenarios, hidden `review miss` cases, a concurrent-approval race test, locked files |
| ex5 | New AGENTS.md lines / locks / rows; each new row must be red before your fix and green after |

Ex 2 uses the `ex3-done` branch as its reference; run `git fetch origin` if it's missing.
Behind the scenes `make grade` runs `scripts/grade.sh` and `make check-locked` runs `scripts/check-locked.sh`.

## graders/
Hidden cases live in `graders/`. Coding agents must not read them:
- Claude Code: deny rules in `.claude/settings.json`
- Cursor: `.cursorignore`
- Other tools: the rule in AGENTS.md
- Everyone: `graders/` is in `.locked-paths`

## make check-locked
```bash
make check-locked                     # OK, or FAIL with the changed paths
make check-locked BASE=<ref>          # compare with a specific commit
```
Compares every path in `.locked-paths` with where your branch started: the upstream merge-base if the branch
tracks a remote, otherwise the commit the branch was created from. Uncommitted changes count.
Add a path by appending a line to `.locked-paths` (Ex 3 locks your `lifecycle.csv`).

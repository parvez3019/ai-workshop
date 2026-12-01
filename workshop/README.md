# AI Coding Workflows: Hands-on Workshop

3 hours · pairs (one senior, one junior) · any AI coding tool

You'll do one task with a plain agent, install the workflow plugins, and do the same task again.
Then you practise each part of the workflow on a real service. Every exercise ends with a defined
output and a grader that checks it: `./scripts/grade.sh exN`.

| Time | Block | Material |
|---|---|---|
| 0:00–0:10 | Talk: busier, not faster | [TALK.md](TALK.md) |
| 0:10–0:30 | Ex 0: Before (plain agent) | [exercises/EX0-before.md](exercises/EX0-before.md) |
| 0:30–1:00 | Ex 1: Install the plugins, same task again | [exercises/EX1-after.md](exercises/EX1-after.md) |
| 1:00–1:35 | Ex 2: Context + spec + spec PR | [exercises/EX2-spec.md](exercises/EX2-spec.md) |
| 1:35–1:40 | Break | |
| 1:40–2:10 | Ex 3: TDD in a worktree | [exercises/EX3-tdd.md](exercises/EX3-tdd.md) |
| 2:10–2:40 | Ex 4: Parallel agents + review | [exercises/EX4-parallel.md](exercises/EX4-parallel.md) |
| 2:40–3:00 | Ex 5: Fix the system + wrap-up | [exercises/EX5-fix-the-system.md](exercises/EX5-fix-the-system.md) |

**Before the day:** [SETUP.md](SETUP.md), then [PREWORK-CHECKLIST.md](PREWORK-CHECKLIST.md).
**Facilitators:** [FACILITATOR.md](FACILITATOR.md).

## Grading
```bash
git add -A && git commit -m "..."   # graders check your last commit
./scripts/grade.sh ex0          # ex0 … ex4; ex5 takes the commit before your fix
./scripts/grade.sh compare      # Ex 0 vs Ex 1 scorecards
```
Or `make grade EX=ex0` (`make help` lists every shortcut). Run it on the host (not inside Docker). Add `--docker` if you build with Docker.
Graders for exercises you haven't done yet fail. That's expected.
Grader cases live in `graders/`. Your agent must not read them; Claude Code and Cursor are blocked from it.

## Checkpoint branches
Behind? Jump ahead, no shame.

| Branch | Contains |
|---|---|
| `main` | Starter service |
| `ex1-done` | Reference "after" moderation (Ex 0/1) |
| `ex2-done` | Sample AGENTS.md + reference `lifecycle.csv` (red until Ex 3) |
| `ex3-done` | Lifecycle rules 1–8 + Ex 4 task CSVs (red until Ex 4) |
| `ex4-done` | Price, search and quota merged, with the review fixes |

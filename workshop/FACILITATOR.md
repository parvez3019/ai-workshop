# Facilitator notes

## Staffing
- 1 lead (talk + time) and 1 floater per ~5 pairs.
- Pair a senior with a junior. Balance tools: don't put two people with broken setups together.

## Before the day
| When | Action |
|---|---|
| 1 week before | Send SETUP.md + PREWORK-CHECKLIST.md. Stress: **don't install the plugins yet** |
| 2 days before | Ask for a screenshot of `make grade EX=ex0` ending in `RESULT ex0: FAIL (0/4 checks)`; chase anyone missing |
| Day before | Push `main` and all checkpoint branches. Check each one with its grader (below), natively **and** with `DOCKER=1` |
| On the day | Spare: one fully set-up laptop, and the Docker image + Maven cache on a USB drive |

Checkpoint self-check (each must print `RESULT … PASS`):
```bash
git switch ex1-done && make grade EX=ex1
git switch ex2-done && make grade EX=ex2
git switch ex3-done && make grade EX=ex3
git switch ex4-done && make grade EX=ex4
```
Expected red in `make verify`: `ex2-done` (lifecycle rows, no logic yet) and `ex3-done` (Ex 4 task rows). Everything else green.

## Graders
- Live in `graders/` on `main`. Claude Code is blocked by `.claude/settings.json`, Cursor by `.cursorignore`; other tools rely on the AGENTS.md line. `graders/` is in `.locked-paths`.
- Blocking is best effort: a determined agent can still read them with an unusual shell command. If a pair's agent reads them, that's a great Ex 5 example.
- `make grade` grades the last **commit**, in a temporary worktree, on the host. "commit first" means uncommitted changes.

## Timing cues
| Clock | Expect | If not, do this |
|---|---|---|
| 0:10 | Ex 0 started | Cut the talk short |
| 0:27 | Ex 0 graded | "Commit what you have and grade it now" |
| 0:40 | Plugins installed | Pair with a working neighbour; one laptop runs Ex 1 |
| 0:57 | `compare` printed | Hand them `ex1-done`, run the debrief |
| 1:10 | AGENTS.md committed, brainstorm running | "Commit AGENTS.md as-is, move to brainstorm" |
| 1:25 | CSV started | "Start the CSV now, add questions as rows" |
| 1:33 | `make grade EX=ex2` running | "ex2-done has a reference" |
| 1:50 | Agents implementing | Pairs still setting up worktrees → help them, or hand them `ex2-done` |
| 2:05 | Core rows mostly green | Announce: "Ex 4 starts from ex3-done, grade and wrap up" |
| 2:15 | Three agents dispatched | Weak tools: run 2 tasks, review a neighbour's third |
| 2:32 | First merges | "Merge what's done and grade" |
| 2:40 | Ex 5 starts | Hard stop on Ex 4 |

## Checkpoint triggers
Move a pair to the next checkpoint when:
- They're more than 10 minutes behind the cue above, **or**
- Setup is broken (fix it during the break, not during the exercise), **or**
- The agent is looping on the same failure for more than 5 minutes.

Tell them: "jump ahead and compare". Never frame it as failing.

## Ex 0 / Ex 1: what the scorecards usually show
Collect them: `git fetch origin 'refs/heads/scorecards/*:refs/remotes/origin/scorecards/*'`, then
`git show origin/scorecards/<name>:ex0.txt`. Participants need push access to `origin` (or their fork) for this.

| | Before (Ex 0) | After (Ex 1) |
|---|---|---|
| Hidden cases | 2–3 of 4: the slow-moderation case fails (no timeout) | 4 of 4 |
| Questions before code | 0 | Several: timeouts, what the caller sees, what "unchanged" means |
| Test files | 0–1 | Failure cases tested |
| Diff size | Varies | Often smaller (Ponytail) |

Hidden cases: clean ad unchanged · banned ad REJECTED with reason · slow moderation (3 s) must fail within 2 s, ad unchanged · moderation down must fail, ad unchanged.
**Debrief:** ask which question in Ex 1 led to the timeout. Use it to introduce "domain skills catch works-but-not-production-ready".

## Ex 2: deliberate gaps in the brief
The brief is intentionally ambiguous. Pairs who skip brainstorming will miss these. Use them as prompts if a pair's agent isn't asking questions.

| Gap | Rule |
|---|---|
| Is the expiry boundary inclusive (day 30 or day 31)? | 2 |
| What does "locked" mean: a new state, or a flag on REJECTED? | 3 |
| What happens to an edit made while the ad is PENDING_REVIEW? | 4 |
| Is the 20% price change compared to the original price or the last approved price? | 4 |
| Does renewal extend from the current expiry or from today? | 5 |
| Does renewal reset the pause allowance? | 5, 6 |
| Does a trusted seller's big price edit still skip review? | 4, 8 |

Reference answers: the comments in `ex2-done`'s `lifecycle.csv`. Don't share them before the debrief.
`make grade EX=ex2` prints "rows that disagree with the reference": these are usually different gap answers. Great debrief material.
Mutants it uses: expiry boundary, 20% threshold, resubmit limit, renewal window start, `km` required.

**Debrief (2 min at 1:35):** "Which gaps did your agent ask about? Which did you only discover writing the CSV? Which mutant survived?"
Use rule 8 as the example of the agent deciding silently versus asking.

## Ex 4: what the agents usually miss (graded as `review miss: …`)
Don't hint before the review.

| Task | Typical miss | Shows |
|---|---|---|
| A. Price | An edit that changes only the category skips the price check | Specs need every path |
| B. Search | No max page size; `minPrice > maxPrice` accepted | API contract checks |
| C. Quota | Race: two simultaneous approvals both pass the check | Agent should ask, not decide silently |

## Common failure points
| Exercise | What goes wrong | Fix |
|---|---|---|
| Setup | Agent runs `make verify` in a Docker-only setup | Put the `DOCKER=1` targets in AGENTS.md (a good teaching moment) |
| Setup | `make check-locked` or `make grade` run inside the container fails | Both run on the host only |
| Any | `make grade` says "commit first" | It grades the last commit; commit, then grade |
| Ex 0 | Plugins still active | Disable them; if it's too late, note it and compare with a neighbour |
| Ex 2 | Agent starts writing code during brainstorm | Stop it: "No code. Questions only." |
| Ex 2 | CSV rows have commas in a cell | Use `;` inside cells |
| Ex 3 | Agent edits lifecycle.csv to make a test pass | `make check-locked` and `make grade EX=ex3` catch it; the best Ex 5 example |
| Ex 3 | `LocalDate.now()` used, so time rows are flaky | Point to the Clock rule in AGENTS.md (add it if missing) |
| Ex 4 | Two agents started in the same folder | Each agent must be in its own `../ads-<task>` |
| Ex 4 | Rate limits with three agents | Drop to two parallel tasks |

## Ex 5: good fix-the-system examples
Steer pairs toward one of these if they're stuck:
- Agent edited a locked CSV → `.locked-paths` (already caught) + an AGENTS.md line explaining why
- Ex 0 missed the timeout → an AGENTS.md line: "every outbound call has a timeout"
- Ex 4 review miss → a new scenario row, red before the fix, green after (`make grade EX=ex5` proves it)
- Agent used `LocalDate.now()` → AGENTS.md rule, or an ArchUnit test

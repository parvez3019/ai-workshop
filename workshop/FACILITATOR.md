# Facilitator notes

## Staffing
- 1 lead (talk + time) and 1 floater per ~5 pairs.
- Pair a senior with a junior. Balance tools: don't put two people with broken setups together.

## Before the day
| When | Action |
|---|---|
| 1 week before | Send SETUP.md + PREWORK-CHECKLIST.md |
| 2 days before | Ask for a screenshot of a green build; chase anyone missing |
| Day before | Push all checkpoint branches; verify each one builds natively **and** in Docker. Expected red: `ex1-done` (all lifecycle rows), `ex2-done` (the unimplemented Ex 3 rows). Everything else green. |
| On the day | Spare: one fully set-up laptop, and the Docker image + Maven cache on a USB drive |

## Timing cues
| Clock | Expect | If not, do this |
|---|---|---|
| 0:15 | Ex 1 started | Cut the talk short |
| 0:25 | AGENTS.md drafted | "Commit it as-is, move to brainstorm" |
| 0:40 | Brainstorm done, CSV started | Announce: "Start the CSV now, add questions as rows" |
| 0:55 | CSV committed | "Commit what you have; ex1-done has a reference" |
| 1:05 | Agents implementing | Pairs still setting up worktrees → help them, or hand them ex1-done |
| 1:25 | Core scenarios mostly green | Announce: "Ex 3 starts from ex2-done, wrap up" |
| 1:40 | Four agents dispatched | Pairs with weak tools: run 2 tasks, review a neighbour's other 2 |
| 2:00 | First merges | Announce: "Merge what's done; unfinished tasks are fine" |
| 2:10 | Wrap-up starts | Hard stop on Ex 3 |

## Checkpoint triggers
Move a pair to the next checkpoint when:
- They're more than 10 minutes behind the cue above, **or**
- Setup is broken (fix it during the break, not during the exercise), **or**
- The agent is looping on the same failure for more than 5 minutes.

Tell them: "jump ahead and compare". Never frame it as failing.

## Ex 1: deliberate gaps in the brief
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

Reference answers: the comments in `ex1-done`'s `lifecycle.csv`. Don't share them before the debrief.

**Debrief (2 min at 1:00):** "Which of these did your agent ask about? Which did you only discover writing the CSV?"
Use rule 8 as the example of the agent deciding silently versus asking.

## Common failure points
| Exercise | What goes wrong | Fix |
|---|---|---|
| Setup | Agent runs `./mvnw` in a Docker-only setup | Put the Docker commands in AGENTS.md (this is a good teaching moment) |
| Setup | `check-locked.sh` run inside the container fails | It runs on the host only |
| Ex 1 | Agent starts writing code during brainstorm | Stop it: "No code. Questions only." |
| Ex 1 | CSV rows have commas in `expected` | Use `;` inside cells |
| Ex 2 | Agent edits lifecycle.csv to make a test pass | `check-locked.sh` catches it; this is the best wrap-up example |
| Ex 2 | `LocalDate.now()` used, so time rows are flaky | Point to the Clock rule in AGENTS.md (add it if missing) |
| Ex 3 | Two agents started in the same folder | Each agent must be in its own `../ads-<task>` |
| Ex 3 | Port clash running apps in several worktrees | Tests don't need the app; use `PORT=8081` only if needed |
| Ex 3 | Rate limits with four agents | Drop to two parallel tasks |

## Ex 3: what the agents usually miss
These are the review findings to fish for. Don't hint before the review.

| Task | Typical miss | Shows |
|---|---|---|
| A. Price | Validates on submit but not on edit | Specs need both paths |
| B. Moderation | No timeout, no retry, no fallback when the stub is slow (`moderation.stub.delay-ms=5000`) | Domain skills catch "works but not production-ready" |
| C. Search | No max page size; `minPrice > maxPrice` accepted | API contract checks |
| D. Quota | Race: two simultaneous approvals both pass the check | Agent should ask, not decide silently |

## Wrap-up: good fix-the-system examples
Steer pairs toward one of these if they're stuck:
- Agent edited a locked CSV → `.locked-paths` (already caught) + an AGENTS.md line explaining why
- Moderation timeout missed → new row in moderation.csv with a slow stub
- Agent used `LocalDate.now()` → AGENTS.md rule, or an ArchUnit test

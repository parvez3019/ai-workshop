# Fix the system + wrap-up (20 min)

## Fix the system (7 min, in pairs)
Pick **one** mistake your agent made today. Don't fix the code; fix the setup, so it can't happen again.

| Mistake type | Encode it as |
|---|---|
| Broke a convention | A line in AGENTS.md |
| Edited a file it shouldn't | An entry in `.locked-paths` |
| Missed a case (e.g. moderation timeout) | A new scenario row |
| Repeated pattern problem | A rule or skill |

Commit it. Be ready to show it in one sentence.

## Show and tell (8 min)
Two or three pairs, 2 minutes each:
1. What mistake did the agent make?
2. What did you change so it can't repeat?

## Adoption checklist: take this back to your team (5 min)
- [ ] Brainstorm before code, on your next real task
- [ ] Add an AGENTS.md to one repo you own
- [ ] Write one feature's acceptance cases as data, and lock them
- [ ] Raise a spec PR (design + test data, no code) before implementation
- [ ] Run two tasks in parallel with worktrees
- [ ] Every agent mistake becomes a rule, test, or check

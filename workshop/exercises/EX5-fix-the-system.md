# Ex 5: Fix the system + wrap-up (20 min)

**Goal:** Turn one agent mistake from today into a rule, test or check, so it can't happen again.
**Article:** §8 Fix the system, not just the code.

## Fix the system (7 min, in pairs)
Pick **one** mistake your agent made today (Ex 0 is a good source). Don't fix the code; fix the setup.

| Mistake type | Encode it as |
|---|---|
| Broke a convention | A line in AGENTS.md |
| Edited a file it shouldn't | An entry in `.locked-paths` |
| Missed a case (e.g. a review miss from Ex 4) | A new scenario row that fails before the fix and passes after |
| Repeated pattern problem | A rule or skill |

```bash
before=$(git rev-parse HEAD)          # the commit before your fix
# ... add the line / lock / row, and the code fix if you added a row ...
git add -A && git commit -m "Ex5: fix the system"
make grade EX=ex5 BEFORE=$before
```

## Expected output
- One commit on top of `$before` containing at least one new AGENTS.md line, `.locked-paths` entry, or scenario row
  (plus the code fix, if you added a row).
- `make grade EX=ex5 BEFORE=$before`. Each kind of change you made gets its own lines. Illustrative:
  ```
  Grading 1a2b3c4 against 9f8e7d6 for ex5 (fix the system)...
    PASS  AGENTS.md: 1 new line(s)
    PASS  .locked-paths: 1 new lock(s)
  New scenario rows must be red before the fix and green after it
    PASS  red before: <your row>
    PASS  <your row>

  RESULT ex5: PASS (4/4 checks)
  ```
  A row that already passes at `$before` prints `FAIL  already green before the fix (doesn't prove it): <row>`.

## How it's tested
`make grade EX=ex5 BEFORE=<commit>` lists what changed in AGENTS.md, `.locked-paths` and the scenario CSVs. Each new
scenario row is run at `<before>` and at your commit: it must be **red before and green after**. A row that was
already green proves nothing and fails.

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

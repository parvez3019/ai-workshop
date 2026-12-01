# Ex 3: TDD in a worktree (30 min)

**Goal:** Let the agent implement rules 1–5 against your spec, in isolation, without touching the spec.
**Article:** §1 Why git worktrees matter · §2 Protect the contract.

## 1. Isolate (3 min)
```bash
git worktree add ../ads-lifecycle -b lifecycle spec      # or: ... -b lifecycle ex2-done
cd ../ads-lifecycle
echo "src/test/resources/scenarios/lifecycle.csv" >> .locked-paths
git commit -am "Lock lifecycle spec"
```
Superpowers does the worktree step for you; make sure the lock is still added.

## 2. Baseline (2 min)
Run all tests. Everything **except** lifecycle scenarios should be green. Lifecycle scenarios should be red.
A red test you didn't expect? Fix it or note it **before** the agent starts.

## 3. Implement (20 min)
Superpowers: write a plan, then execute. Fallback prompt:
> Implement the ad lifecycle so the `core` rows in lifecycle.csv pass. Work test-first: run the scenarios, make one failing case pass with minimal code, re-run, repeat. Do not edit any file listed in .locked-paths. Never read graders/. Use the injected Clock. Stop and ask me if a CSV row seems wrong rather than changing it.

**While the agent works:** the senior reviews each step. Is it changing tests to pass? Is it adding things nobody asked for?

## 4. Grade (5 min)
```bash
git add -A && git commit -m "Ex3: lifecycle"
make grade EX=ex3
```

## Expected output
- Branch `lifecycle` in `../ads-lifecycle`: the "Lock lifecycle spec" commit, then your implementation commit(s).
  Rules 1–5 implemented; `lifecycle.csv` unchanged and listed in `.locked-paths`.
- `make test TIER=core` is green.
- `make grade EX=ex3` (run inside `../ads-lifecycle`). Illustrative:
  ```
  Grading 1a2b3c4 for ex3 (lifecycle, test-first)...
  Your core rows
    PASS  missing km
    PASS  renew too early
    ...
  Hidden rows (rules the brief states plainly)
    PASS  <case name>
    FAIL  <case name>: <what went wrong>
    ...
  Locked files
    PASS  check-locked.sh OK

  RESULT ex3: FAIL (23/24 checks)
  ```

## How it's tested
`make grade EX=ex3`, black box through the HTTP API:
- Your own `core` rows all pass.
- Hidden rows pass: the rules the brief states plainly (required fields, durations, review triggers, limits). They don't
  depend on your answers to the ambiguous rules, and they check only that a refused call fails, not its message.
- `make check-locked` is OK: your spec wasn't edited to make tests pass.

## Done when
- [ ] `make grade EX=ex3` passes
- [ ] You can explain every file the agent changed

**Stretch:** rules 6–8 (`make test TIER=stretch`).
**Behind at 2:05?** Ex 4 starts from `ex3-done`, so you lose nothing.
**Note anything the agent got wrong.** You'll use it in Ex 5.

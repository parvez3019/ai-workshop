# Ex 2: TDD in a worktree (30 min)

**Goal:** Let the agent implement rules 1–5 against your spec, in isolation, without touching the spec.

## 1. Isolate (3 min)
```bash
git worktree add ../ads-lifecycle -b lifecycle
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
> Implement the ad lifecycle so the `core` rows in lifecycle.csv pass. Work test-first: run the scenarios, make one failing case pass with minimal code, re-run, repeat. Do not edit any file listed in .locked-paths. Use the injected Clock. Stop and ask me if a CSV row seems wrong rather than changing it.

**While the agent works:** the senior reviews each step. Is it changing tests to pass? Is it adding things nobody asked for?

## 4. Verify (5 min)
```bash
./mvnw -B test -Dscenario.tier=core      # or the Docker equivalent
./scripts/check-locked.sh
```

## Done when
- [ ] All `core` lifecycle scenarios pass
- [ ] `check-locked.sh` prints OK
- [ ] You can explain every file the agent changed
- [ ] Committed on branch `lifecycle`

**Stretch:** implement rules 6–8 (`-Dscenario.tier=stretch`).
**Behind at 1:28?** Ex 3 starts from `ex2-done`, so you lose nothing.

**Note anything the agent got wrong.** You'll use it in the wrap-up.

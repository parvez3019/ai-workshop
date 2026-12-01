# Ex 4: Parallel agents + review (30 min)

**Goal:** Stop typing, start orchestrating. Three tasks, three worktrees, three agents, running at once. Then review.
**Article:** §4 Break the sequential habit · §6 Domain skills (review).
Everything starts from `ex3-done`. Each task has a prefilled, locked scenario CSV.
Run one task's scenarios with `make test TIER=<price|search|quota>`.

## 1. Dispatch (5 min)
```bash
git fetch && git switch ex3-done
for t in price search quota; do
  git worktree add ../ads-$t -b task-$t ex3-done
done
```
Open one agent per folder and give each its brief below. Use a separate terminal or window per agent.

Prompt template:
> Read AGENTS.md. Task: <paste brief>. Make the scenarios in <csv> pass, test-first. Only touch the files listed. Don't edit locked files. Never read graders/. If a decision isn't covered by the brief, stop and ask me.

## 2. Review as they finish (15 min)
Don't wait for all three. Review each one the moment it reports done. Junior and senior split the reviews.
Run the review skill on each task (`/review-service` if installed). Fallback prompt:
> Review this change as a senior backend engineer. Check: input validation at the API, limits, concurrency, failure behaviour, and test coverage of edge cases. List findings by severity with file:line.

Fix what the review finds, in the task's worktree, with a test first.

## 3. Merge and grade (10 min)
```bash
git switch -c ex4-merge ex3-done
git merge task-price      # one at a time: resolve any conflict, then the next
git merge task-search
git merge task-quota
make verify && make check-locked
make grade EX=ex4
```

---

## Task A: Price validation
Reject zero or negative prices. Enforce per-category min/max from `rules/price-rules.yml` on submit and on price edits.
**Files:** `rules/price-rules.yml`, new `PriceValidator`, call it from the lifecycle service (`AdService`).
**Scenarios:** `scenarios/price.csv`. Error messages must match the CSV exactly.

## Task B: Search and filter
`GET /ads/search?category=&minPrice=&maxPrice=&status=&page=&size=` returns a page of ads, newest first.
Response: `{"items": [<ad>, ...], "page": 0, "size": 20, "total": 7}`. Newest = latest `createdAt`.
**Files:** new `AdSearchController`, repository query (`AdRepository`).
**Scenarios:** `scenarios/search.csv` (`tier,case,query,expected`, where `expected` is `titles: A|B` in order). The runner loads the ads in `scenarios/seed/search-ads.csv` before each row.

## Task C: Seller quota
A seller can have at most N active ads per category (`rules/quotas.yml`). Approval beyond the quota is rejected: the ad goes to REJECTED with reason `quota exceeded`.
**Files:** `rules/quotas.yml`, new `SellerQuotaCheck implements ActivationCheck`.
**Scenarios:** `scenarios/quota.csv`. Setup `activeAds=N` gives the seller N other ACTIVE ads in the same category.

---

## Expected output
- Branches `task-price`, `task-search`, `task-quota`, each in its own worktree (`../ads-<task>`) with its commits.
- Branch `ex4-merge` (from `ex3-done`) with all three merged. `make verify` green, `make check-locked` OK.
- `make grade EX=ex4` (on `ex4-merge`). Illustrative:
  ```
  Grading 1a2b3c4 for ex4 (price, search, quota)...
  Task scenarios
    PASS  <price/search/quota row>
    ...
  What the review should have caught
    PASS  <case name>
    FAIL  <case name>: <what went wrong>
    ...
    FAIL  quota: two approvals at once both took the last slot (race)
  Locked files
    PASS  check-locked.sh OK

  RESULT ex4: FAIL (30/33 checks)
  ```

## How it's tested
`make grade EX=ex4`, black box:
- All task scenarios pass.
- Hidden cases a good review catches, listed under `What the review should have caught`: API limits on search,
  validation on every path that changes a price, and two simultaneous approvals racing for the last quota slot
  (a real HTTP race test).
- `make check-locked` is OK.

## Done when
- [ ] `make grade EX=ex4` passes, or you know which review misses remain and why
- [ ] For Task C: did your agent ask anything you didn't expect? Note it.

**Behind at 2:38?** `git switch ex4-done && make grade EX=ex4` shows the reference result.

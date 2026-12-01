# Ex 3: Parallel agents (35 min)

**Goal:** Stop typing, start orchestrating. Four tasks, four worktrees, four agents, running at once.
Everything starts from `ex2-done`. Each task has a prefilled, locked scenario CSV.
Run one task's scenarios with `-Dscenario.tier=<price|moderation|search|quota>`.

## 1. Dispatch (5 min)
```bash
git fetch && git checkout ex2-done
for t in price moderation search quota; do
  git worktree add ../ads-$t -b task-$t ex2-done
done
```
Open one agent per folder and give each its brief below. Use a separate terminal or window per agent.

Prompt template:
> Read AGENTS.md. Task: <paste brief>. Make the scenarios in <csv> pass, test-first. Only touch the files listed. Don't edit locked files. If a decision isn't covered by the brief, stop and ask me.

## 2. Review as they finish (20 min)
Don't wait for all four. Review each one the moment it reports done. Junior and senior split the reviews.

## 3. Merge (10 min)
```bash
git checkout -b ex3-merge ex2-done
git merge task-price task-moderation task-search task-quota
./mvnw -B verify && ./scripts/check-locked.sh
```
Then run the review skill on Task B (`/review-service` if installed). Fallback prompt:
> Review the moderation change as a senior backend engineer. Check: timeouts, retries, failure behaviour, idempotency, and test coverage of failures. List findings by severity with file:line.

---

## Task A: Price validation
Reject zero or negative prices. Enforce per-category min/max from `rules/price-rules.yml` on submit and on price edits.
**Files:** `rules/price-rules.yml`, new `PriceValidator`, call it from the lifecycle service (`AdService`).
**Scenarios:** `scenarios/price.csv`. Error messages must match the CSV exactly.

## Task B: Moderation check
Before an ad goes ACTIVE, call the moderation service (`ModerationClient`). If moderation rejects, the ad goes to REJECTED with the returned reason. The stub runs at `/stub/moderation`.
Stub contract: `POST /stub/moderation {"title", "description"}` returns `{"decision": "approve"}` or `{"decision": "reject", "reason": "..."}`.
Its base URL is the property `moderation.base-url` (this app's own port, which is only known once the server has started).
**Files:** new `ModerationCheck implements ActivationCheck`, new `HttpModerationClient`.
**Scenarios:** `scenarios/moderation.csv`

## Task C: Search and filter
`GET /ads/search?category=&minPrice=&maxPrice=&status=&page=&size=` returns a page of ads, newest first.
Response: `{"items": [<ad>, ...], "page": 0, "size": 20, "total": 7}`. Newest = latest `createdAt`.
**Files:** new `AdSearchController`, repository query (`AdRepository`).
**Scenarios:** `scenarios/search.csv` (`tier,case,query,expected`, where `expected` is `titles: A|B` in order). The runner loads the ads in `scenarios/seed/search-ads.csv` before each row.

## Task D: Seller quota
A seller can have at most N active ads per category (`rules/quotas.yml`). Approval beyond the quota is rejected: the ad goes to REJECTED with reason `quota exceeded`.
**Files:** `rules/quotas.yml`, new `SellerQuotaCheck implements ActivationCheck`.
**Scenarios:** `scenarios/quota.csv`. Setup `activeAds=N` gives the seller N other ACTIVE ads in the same category.

---

**Scenario setup keys added for Ex 3:** `activeAds=N` (quota), `stubDelayMs=N` and `stubFail=true` (make the moderation stub slow or failing for one row).

## Done when
- [ ] All four merged cleanly into `ex3-merge`
- [ ] Full suite green, `check-locked.sh` OK
- [ ] Review findings on Task B written down
- [ ] For Task D: did your agent ask anything you didn't expect? Note it.

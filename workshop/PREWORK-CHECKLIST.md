# Pre-work checklist

Complete **at least 2 days before** the workshop. Takes about 30 minutes.
Stuck? Post in the workshop channel. Don't wait for the day.

## Runtime (pick one)
- [ ] Native: `java -version` shows 21, **or**
- [ ] Docker: `docker compose version` shows v2

## Repo
- [ ] Cloned `ad-management-service`
- [ ] Build is green: `./mvnw -B verify` **or** `docker compose run --rm test`
- [ ] App starts and `curl localhost:8080/ads` returns a JSON list
- [ ] `./scripts/check-locked.sh` runs and prints `OK`

## Worktrees
- [ ] `git worktree add ../ads-smoke -b smoke` works
- [ ] Build is green inside `../ads-smoke`
- [ ] Cleaned up: `git worktree remove ../ads-smoke && git branch -D smoke`

## Read (10 min)
- [ ] [Tests as data](https://martinfowler.com/articles/tests-as-data.html), skim the first half
- [ ] [exercises/EX1-spec.md](exercises/EX1-spec.md), the business brief only

## On the day
- [ ] Laptop charged, `git pull` done, dependency download done (nothing to download on venue wifi)

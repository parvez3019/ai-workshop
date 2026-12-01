# ad-management-service

A small classifieds ad service (Spring Boot 3, Java 21, H2 in-memory), built as the starter for a
3-hour hands-on workshop on AI coding workflows: brainstorm, spec as data, TDD in worktrees,
parallel agents, review, and fixing the system.

**Attending the workshop?** Start at [workshop/README.md](workshop/README.md).

## Quick start
```bash
make help                        # every target
make verify                      # build + all tests (JDK 21)
make run                         # app on :8080
curl localhost:8080/ads          # []

make verify DOCKER=1             # same, in Docker (no Java install)
make run DOCKER=1
```
Add `DOCKER=1` to any target to build in Docker. Windows: run `make` from Git Bash or WSL.

## Layout
```
src/main/java/com/olx/ads/
  api/          AdController, ErrorHandler ({"error": "..."} bodies)
  domain/       Ad, AdStatus, Category, Seller
  service/      AdService: lifecycle rules (501 on main; built in Ex 3)
  activation/   ActivationCheck + ActivationPipeline: checks that run before an ad goes ACTIVE
  moderation/   ModerationClient port
  stub/         Fake moderation service at /stub/moderation
  config/       ClockConfig: the only source of time
  repository/   Spring Data repositories
src/main/resources/
  rules/        price-rules.yml, quotas.yml
  data.sql      sellers: 1 normal, 2 trusted
src/test/
  java/…/scenario/   ScenarioRunner (CSV → HTTP tests), MutableClock
  resources/scenarios/  scenario CSVs (one row = one test)
scripts/        check-locked.sh, grade.sh
graders/        hidden grader cases (agents must not read)
workshop/       exercises, setup, facilitator notes
```

## Docs
| Doc | What's in it |
|---|---|
| [docs/API.md](docs/API.md) | Endpoints, error format, moderation stub |
| [docs/SCENARIOS.md](docs/SCENARIOS.md) | Writing scenario CSVs: columns, setup keys, expectations, tiers |
| [docs/GRADING.md](docs/GRADING.md) | `make grade`, `make check-locked`, scorecards |
| [workshop/](workshop/README.md) | Agenda, setup, exercises EX0–EX5, facilitator notes |

## Rules of the repo
- Time comes from the injected `java.time.Clock`. Never `LocalDate.now()` or `Instant.now()`.
- Behaviour is specified as scenario CSVs; change a row first, see it fail, then change the code.
- Files in `.locked-paths` must not change (`make check-locked`).
- Never read or edit `graders/`; only `scripts/grade.sh` uses it.

## Branches
| Branch | Contains |
|---|---|
| `main` | Starter service |
| `ex1-done` | Reference moderation endpoint (Ex 0/1) |
| `ex2-done` | Sample AGENTS.md + reference `lifecycle.csv` |
| `ex3-done` | Lifecycle rules 1–8 + Ex 4 task CSVs |
| `ex4-done` | Price, search and quota, with review fixes |

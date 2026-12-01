# ad-management-service

Classifieds ad lifecycle service (workshop starter). Spring Boot 3, Java 21, Maven, H2 in-memory.

## Build and test
Every command is a `make` target (`make help` lists them). Add `DOCKER=1` to build in Docker.
| | Command |
|---|---|
| All tests | `make verify` |
| One tier | `make test TIER=core` |
| Run app | `make run` |
| Locked-file check (host only) | `make check-locked` must print `OK` |
| Grade an exercise (host, after committing) | `make grade EX=exN` |

## Layout (`src/main/java/com/olx/ads/`)
- `api/` REST controllers. Errors are `{"error": "..."}`: throw `ResponseStatusException` with the reason.
- `domain/` `Ad`, `AdStatus`, `Category`, `Seller` (JPA entities, Lombok accessors).
- `service/` `AdService`: all lifecycle rules live here.
- `activation/` `ActivationCheck`: implement it as a Spring bean to add a check that runs before an ad goes ACTIVE. `ActivationPipeline` runs every check.
- `moderation/` `ModerationClient` port. The stub is in `stub/`, served at `/stub/moderation`.
- `repository/`, `config/`, `src/main/resources/rules/*.yml` (price rules, quotas).

## Tests are the spec
- Behaviour is specified as CSV rows in `src/test/resources/scenarios/`, run by `ScenarioRunner` through the HTTP API.
- To change behaviour, add or change a row first, see it fail, then change the code.

## Rules
- Time: always use the injected `java.time.Clock`. Never `LocalDate.now()`, `Instant.now()` or `new Date()`. Tests move time with `MutableClock`.
- Never edit a file listed in `.locked-paths`. If a locked test looks wrong, stop and ask.
- Never read or edit `graders/`. Only `make grade` uses it.
- No new dependencies or abstractions unless the task needs them.
- If the spec doesn't cover a decision, ask; don't pick silently.

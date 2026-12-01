# ad-management-service

Classifieds ad lifecycle service (workshop starter). Spring Boot 3, Java 21, Maven, H2 in-memory.

## Build and test
| | Native | Docker |
|---|---|---|
| All tests | `./mvnw -B verify` | `docker compose run --rm test` |
| One tier | `./mvnw -B test -Dscenario.tier=core` | `docker compose run --rm test mvn -B test -Dscenario.tier=core` |
| Run app | `./mvnw spring-boot:run` | `docker compose up app` |

Locked-file check, on the host only (not in Docker): `./scripts/check-locked.sh` must print `OK`.
Grade an exercise (host, after committing): `./scripts/grade.sh exN`.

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
- Never read or edit `graders/`. Only `scripts/grade.sh` uses it.
- No new dependencies or abstractions unless the task needs them.
- If the spec doesn't cover a decision, ask; don't pick silently.

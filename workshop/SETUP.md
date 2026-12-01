# Setup guide

Pick **one** way to run the code: native Java or Docker. Everything else is the same.
**Don't install the workflow plugins yet.** You install them during Ex 1, after a "before" run without them.

## 1. Get the repo
```bash
git clone <repo-url> ad-management-service
cd ad-management-service
git --version        # needs 2.20+ for worktrees
git branch -a        # you should see main and ex1-done … ex4-done
```

## 2a. Native (Java)
- Install JDK 21 (Temurin recommended). Maven is not needed; the wrapper downloads it.
```bash
./mvnw -B verify                              # build + all tests
./mvnw -B test -Dscenario.tier=core           # core lifecycle scenarios only
./mvnw spring-boot:run                        # app on :8080
```

## 2b. Docker (no Java install)
- Install Docker Desktop (or Docker Engine + Compose v2).
```bash
docker compose run --rm test                                   # build + all tests
docker compose run --rm test mvn -B test -Dscenario.tier=core  # core scenarios only
docker compose up app                                          # app on :8080
```
- First run downloads Maven dependencies into a shared volume. Do this **before** the workshop.
- Each worktree runs `docker compose` from its own folder; the dependency cache is shared.
- Linux: files in `target/` may end up root-owned. Fix with `sudo chown -R "$USER" target`.
- **Tell your agent** to use the Docker commands (you'll write them into AGENTS.md in Ex 2).

## 3. Scripts (both setups, on the host)
Need bash and git (Windows: Git Bash or WSL). Never run them inside the container.
```bash
./scripts/check-locked.sh        # OK unless a file in .locked-paths changed
./scripts/grade.sh ex0           # fails on main (nothing built yet); proves the grader runs
./scripts/grade.sh ex0 --docker  # same, building in Docker
```

**Shortcuts:** `make help` lists them all (`make test TIER=core`, `make grade EX=ex2`, `make run`; add `DOCKER=1` for Docker).
Windows without `make`: use the commands above.

## 4. AI coding tool
Use whatever you already have: Claude Code, Cursor, Codex, Copilot, or another agent.
It must be able to read and edit files in the repo, run shell commands, and run in more than one folder at once (Ex 4).

**Already have Superpowers, Caveman, Ponytail or the microservices skills installed?** Disable them before Ex 0
(Claude Code: `/plugin` → disable; other tools: see their docs). You'll turn them back on in Ex 1.

**Project instructions:** Cursor and Codex read `AGENTS.md`. Claude Code reads `CLAUDE.md`, so in Ex 2 you'll create
a `CLAUDE.md` containing the single line `@AGENTS.md`. For other tools, check their docs.

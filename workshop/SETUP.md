# Setup guide

Pick **one** way to run the code: native Java or Docker. Everything else is the same.

## 1. Get the repo
```bash
git clone <repo-url> ad-management-service
cd ad-management-service
git --version        # needs 2.20+ for worktrees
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
- **Tell your agent** to use the Docker commands. Put them in AGENTS.md during Ex 1.

## 3. Locked-file check (both setups)
Runs on the host. Needs bash and git (Windows: Git Bash or WSL).
```bash
./scripts/check-locked.sh
```
It fails if any path listed in `.locked-paths` changed versus the branch you started from.

## 4. AI coding tool
Use whatever you already have: Claude Code, Cursor, Codex, Copilot, or another agent.
It must be able to: read and edit files in the repo, run shell commands, and run in more than one folder at once (needed for Ex 3).

**AGENTS.md:** Cursor and Codex read it automatically. Claude Code reads `CLAUDE.md`, so create a `CLAUDE.md` containing the single line `@AGENTS.md`. For other tools, check their docs, or paste "Read AGENTS.md first" at the start of each session.

## 5. Workflow and skills (recommended)
Install steps change often, so follow each project's README for your tool.

| What | Link | Needed for |
|---|---|---|
| Superpowers (workflow) | https://github.com/obra/superpowers | Ex 1–3 |
| Microservices skills | https://github.com/parvez3019/ai-coding-microservices-skills | Ex 3 review |
| Caveman (optional) | https://github.com/JuliusBrussee/caveman | Shorter output |
| Ponytail (optional) | https://github.com/DietrichGebert/ponytail | Simpler solutions |

Claude Code, microservices skills:
```bash
claude plugin marketplace add parvez3019/ai-coding-microservices-skills
claude plugin install microservices-skills@ai-coding-microservices-skills --yes
```

**Tool doesn't support these?** You can still do every exercise. Each one includes plain prompts that reproduce the workflow step by hand.

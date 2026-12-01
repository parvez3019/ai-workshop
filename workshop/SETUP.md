# Setup guide

Pick **one** way to run the code: native Java or Docker. Every command is a `make` target; Docker users add `DOCKER=1`.
You need `make` (macOS: Xcode command line tools; Linux: your package manager; Windows: Git Bash with make, or WSL).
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
make verify                  # build + all tests
make test TIER=core          # core lifecycle scenarios only
make run                     # app on :8080
```

## 2b. Docker (no Java install)
- Install Docker Desktop (or Docker Engine + Compose v2).
```bash
make verify DOCKER=1         # build + all tests
make test TIER=core DOCKER=1 # core scenarios only
make run DOCKER=1            # app on :8080 (PORT=8081 make run DOCKER=1 to change it)
```
- First run downloads Maven dependencies into a shared volume. Do this **before** the workshop.
- Each worktree runs `make … DOCKER=1` from its own folder; the dependency cache is shared.
- Linux: files in `target/` may end up root-owned. Fix with `sudo chown -R "$USER" target`.
- **Tell your agent** to use the `DOCKER=1` targets (you'll write them into AGENTS.md in Ex 2).

## 3. Checks and grading (both setups, on the host)
Need bash and git (Windows: Git Bash or WSL). Never run them inside the container.
```bash
make check-locked            # OK unless a file in .locked-paths changed
make grade EX=ex0            # fails on main (nothing built yet); proves the grader runs
make grade EX=ex0 DOCKER=1   # same, building in Docker
make help                    # every target
```

## 4. AI coding tool
Use whatever you already have: Claude Code, Cursor, Codex, Copilot, or another agent.
It must be able to read and edit files in the repo, run shell commands, and run in more than one folder at once (Ex 4).

**Already have Superpowers, Caveman, Ponytail or the microservices skills installed?** Disable them before Ex 0
(Claude Code: `/plugin` → disable; other tools: see their docs). You'll turn them back on in Ex 1.

**Project instructions:** Cursor and Codex read `AGENTS.md`. Claude Code reads `CLAUDE.md`, so in Ex 2 you'll create
a `CLAUDE.md` containing the single line `@AGENTS.md`. For other tools, check their docs.

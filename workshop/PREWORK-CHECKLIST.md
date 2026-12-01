# Pre-work checklist

Complete **at least 2 days before** the workshop. Takes about 30 minutes.
Stuck? Post in the workshop channel. Don't wait for the day.

## Runtime (pick one)
- [ ] Native: `java -version` shows 21, **or**
- [ ] Docker: `docker compose version` shows v2
- [ ] `make --version` works (Windows: from Git Bash or WSL)

## Repo
- [ ] Cloned `ad-management-service`; `git branch -a` shows `ex1-done` … `ex4-done`
- [ ] Build is green: `make verify` (Docker: `make verify DOCKER=1`)
- [ ] App starts (`make run`) and `curl localhost:8080/ads` returns a JSON list
- [ ] `make check-locked` prints `OK`
- [ ] `make grade EX=ex0` (add `DOCKER=1` if you use Docker) runs and ends with `RESULT ex0: FAIL (0/4 checks)`

## Worktrees
- [ ] `make worktree-smoke` creates a worktree, builds it green, and removes it

## AI tool
- [ ] Your agent can open the repo, edit a file, and run the test command
- [ ] Your agent can run in **two folders at the same time** (two terminals or windows)
- [ ] You know where your tool reads project instructions (AGENTS.md / CLAUDE.md / rules)
- [ ] Usage limits are enough for ~2 hours of heavy use (3 agents at once in Ex 4)
- [ ] Workflow plugins are **not** installed, or are disabled (you install them in Ex 1)

## Read (10 min)
- [ ] [Tests as data](https://martinfowler.com/articles/tests-as-data.html), skim the first half

## On the day
- [ ] Laptop charged, `git pull` done, dependency download done (nothing to download on venue wifi)

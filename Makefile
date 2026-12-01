# Shortcuts for the workshop. Add DOCKER=1 to build in Docker instead of ./mvnw.
#   make test                 build + all tests
#   make test TIER=core       one scenario tier (core, stretch, price, search, quota, ...)
#   make grade EX=ex2         grade your last commit for an exercise (host only)
# Windows: run make from Git Bash or WSL.

TIER ?=
EX ?=
BEFORE ?=
BASE ?=
DOCKER ?=

ifeq ($(DOCKER),1)
MVN := docker compose run --rm test mvn -B
GRADE_FLAGS := --docker
else
MVN := ./mvnw -B
GRADE_FLAGS :=
endif

.DEFAULT_GOAL := help
.PHONY: help test verify run clean check-locked grade compare worktree-smoke

help: ## List the targets
	@grep -E '^[a-z-]+:.*## ' $(MAKEFILE_LIST) | awk -F':.*## ' '{printf "  make %-16s %s\n", $$1, $$2}'
	@echo "  Variables: DOCKER=1, TIER=<tier>, EX=<ex0..ex5>, BEFORE=<commit> (ex5), BASE=<ref> (check-locked)"

test: ## Run tests (TIER=core to run one scenario tier)
	$(MVN) test $(if $(TIER),-Dscenario.tier=$(TIER))

verify: ## Build and run all tests
	$(MVN) verify

run: ## Start the app on :8080 (PORT=8081 with DOCKER=1 to change the port)
ifeq ($(DOCKER),1)
	docker compose up app
else
	./mvnw spring-boot:run
endif

clean: ## Remove build output
	$(MVN) clean

check-locked: ## Fail if a file in .locked-paths changed; BASE=<ref> to compare with a commit (host only)
	./scripts/check-locked.sh $(BASE)

grade: ## Grade the last commit: EX=ex0..ex4, or EX=ex5 BEFORE=<commit> (host only)
	@test -n "$(EX)" || { echo "usage: make grade EX=ex0  (ex0..ex4, or EX=ex5 BEFORE=<commit>)"; exit 2; }
	./scripts/grade.sh $(EX) $(BEFORE) $(GRADE_FLAGS)

compare: ## Show the Ex 0 and Ex 1 scorecards side by side
	./scripts/grade.sh compare

worktree-smoke: ## Pre-work check: create a worktree, build it, remove it
	git worktree add ../ads-smoke -b smoke
	cd ../ads-smoke && $(MVN) verify
	git worktree remove ../ads-smoke && git branch -D smoke

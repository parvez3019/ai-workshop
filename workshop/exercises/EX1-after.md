# Ex 1: Install the plugins, same task again (30 min)

**Goal:** Do the Ex 0 task again with a defined workflow, domain skills and output control. Measure the difference.
**Article:** §1 Define a workflow · §6 Domain skills · §7 Keep output reviewable and simple.

## 1. Install (8 min)
Install steps change often; follow each project's README for your tool.

| Plugin | Link | Fixes |
|---|---|---|
| Superpowers | https://github.com/obra/superpowers | Code before understanding, inconsistent results |
| Microservices skills | https://github.com/parvez3019/ai-coding-microservices-skills | Ignores domain standards |
| Caveman | https://github.com/JuliusBrussee/caveman | Review fatigue |
| Ponytail | https://github.com/DietrichGebert/ponytail | Overengineering |
| i-have-adhd (optional) | https://github.com/ayghri/i-have-adhd | Actionable output |

Claude Code, microservices skills:
```bash
claude plugin marketplace add parvez3019/ai-coding-microservices-skills
claude plugin install microservices-skills@ai-coding-microservices-skills --yes
```
Restart your agent. Check: ask it "which skills do you have?" and find brainstorming, review-service, caveman, ponytail in the answer.

## 2. Same task, with the workflow (17 min)
1. Start from `main`, not from `before`: `git switch main && git switch -c after` (Superpowers may offer a worktree instead; accept it).
2. Prompt:
   > Use the brainstorming skill first. Task: <paste the Ex 0 task, unchanged>
3. Answer its questions. **Senior: notice which questions the Ex 0 run never asked.**
4. Let it plan and implement test-first. When it's done, run the review: `/review-service` (or the fallback prompt).
5. Commit and grade:
   ```bash
   git add -A && git commit -m "Ex1: after"
   make grade EX=ex1
   make compare
   ```

**Tool without plugins?** Fallback prompts, in order:
> Don't write code yet. Ask me questions one at a time until the task is unambiguous: failure cases, timeouts, what the caller sees.

> Write a short plan. Then implement it test-first: a failing test, minimal code, passing test. Keep the change as small as possible.

> Review this change as a senior backend engineer: timeouts, retries, failure behaviour, tests for failures. List findings by severity with file:line.

## Expected output
- Plugins installed and visible to the agent.
- Branch `after` (from `main`, not from `before`) with one or more commits, including tests.
- `make grade EX=ex1`: same output shape as Ex 0, ending in `RESULT ex1: PASS (4/4 checks)` if every hidden case passes.
- `.workshop/scorecard-ex1.txt`: same `field|value` format as Ex 0's scorecard, also pushed as `ex1.txt` on `scorecards/<your git user.name>`.
- `make compare` prints both scorecards side by side (it needs both files; otherwise it says
  `Run grade.sh ex0 (on before) and ex1 (on after) first.`). Numbers are illustrative:
  ```
                             BEFORE (ex0)                       AFTER (ex1)
  grader rows passed         1/4                                4/4
  lines changed vs main      3 files changed, 85 insertions(+)  5 files changed, 140 insertions(+)
  test files changed         0                                  2
  questions before code      0                                  5
  minutes                    12                                 22
  note                       added a bean nobody asked for      asked about timeouts first
  ```

## How it's tested
Same hidden cases as Ex 0 (`make grade EX=ex1`), same scorecard. `compare` puts both side by side:
cases passed, lines changed, test files, questions asked, minutes.

## Debrief (3 min, whole room)
- Which hidden case did Ex 0 miss and Ex 1 catch? Which question led to it?
- Did the "after" diff get bigger or smaller? Why?
- What did the agent's replies look like with Caveman on?

## Done when
- [ ] `make compare` shows both runs
- [ ] One sentence written down: what changed between the runs, and which plugin caused it

**Behind?** `git switch ex1-done` and run `make grade EX=ex1` to see the reference result.

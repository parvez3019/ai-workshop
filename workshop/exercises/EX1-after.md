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
   ./scripts/grade.sh ex1
   ./scripts/grade.sh compare
   ```

**Tool without plugins?** Fallback prompts, in order:
> Don't write code yet. Ask me questions one at a time until the task is unambiguous: failure cases, timeouts, what the caller sees.

> Write a short plan. Then implement it test-first: a failing test, minimal code, passing test. Keep the change as small as possible.

> Review this change as a senior backend engineer: timeouts, retries, failure behaviour, tests for failures. List findings by severity with file:line.

## Expected output
- Plugins installed and visible to the agent.
- Branch `after` (from `main`) with one or more commits.
- `.workshop/scorecard-ex1.txt` and the `compare` table.

## How it's tested
Same hidden cases as Ex 0 (`./scripts/grade.sh ex1`), same scorecard. `compare` puts both side by side:
cases passed, lines changed, test files, questions asked, minutes.

## Debrief (3 min, whole room)
- Which hidden case did Ex 0 miss and Ex 1 catch? Which question led to it?
- Did the "after" diff get bigger or smaller? Why?
- What did the agent's replies look like with Caveman on?

## Done when
- [ ] `grade.sh compare` shows both runs
- [ ] One sentence written down: what changed between the runs, and which plugin caused it

**Behind?** `git switch ex1-done` and run `./scripts/grade.sh ex1` to see the reference result.

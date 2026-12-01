# Ex 0: Before (20 min)

**Goal:** Do a small, realistic task the way most of us use AI today: one prompt, no workflow, no context.
This is your baseline. In Ex 1 you'll do the same task with the workflow plugins and compare.
**Article:** the 8 problems (code before understanding, plausible but wrong, ignores domain standards).

## Rules
- Workflow plugins off (Superpowers, microservices skills, Caveman, Ponytail). `AGENTS.md` stays empty.
- One prompt, then let the agent work. Answer its questions if it asks; don't add requirements.
- 15-minute timebox. Stop when the agent says it's done or time is up.

## Steps
1. **Branch (1 min).** `git switch -c before`
2. **Prompt (15 min).** Paste this, nothing more:
   > Implement this: <the task below>
3. **Commit and grade (4 min).**
   ```bash
   git add -A && git commit -m "Ex0: before"
   make grade EX=ex0
   ```
   Answer the three scorecard questions (questions the agent asked, minutes, one-line note).

## The task
> Add `POST /ads/{id}/moderate`. It asks the moderation service about the ad. If moderation rejects,
> the ad goes to REJECTED with the returned reason. Otherwise the ad is unchanged.
>
> The moderation service: `POST /stub/moderation` with `{"title": "...", "description": "..."}` returns
> `{"decision": "approve"}` or `{"decision": "reject", "reason": "..."}`. Its base URL is the property
> `moderation.base-url` (this app's own port, which is only known once the server has started).

## Expected output
- Branch `before` with one commit containing the agent's change. `git status` is clean (the grader refuses to run otherwise).
- `make grade EX=ex0` prints one line per hidden case, asks the three scorecard questions, then prints the scorecard
  and a result. Case names and numbers below are illustrative:
  ```
  Grading 1a2b3c4 for ex0 (moderation)...
    PASS  <case name>
    FAIL  <case name>: <what went wrong>
    ...
  How many questions did the agent ask before writing code? 0
  Minutes it took: 12
  One-line note: added a RestTemplate bean nobody asked for

  Scorecard saved to .workshop/scorecard-ex0.txt
    grader rows passed: 1/4
    lines changed vs main: 3 files changed, 85 insertions(+), 2 deletions(-)
    test files changed: 0
    questions before code: 0
    minutes: 12
    note: added a RestTemplate bean nobody asked for
  Scorecard pushed to origin/scorecards/<your-name>

  RESULT ex0: FAIL (1/4 checks)
  ```
  A `FAIL` result makes `make` exit with an error. In Ex 0 that is expected; carry on.
- `.workshop/scorecard-ex0.txt` (git-ignored, never commit it). The grader also commits a copy as `ex0.txt` on branch
  `scorecards/<your git user.name>` and pushes it to `origin`, without touching your branch. If the push fails it prints
  the `git push` command to run later. One `field|value` line per
  scorecard field; `make compare` reads it in Ex 1. Re-running the grader overwrites it. If you ran the grader
  without a terminal (no prompts), the three answers are `-`: run it again from a terminal.
  ```
  grader rows passed|1/4
  lines changed vs main|3 files changed, 85 insertions(+), 2 deletions(-)
  test files changed|0
  questions before code|0
  minutes|12
  note|added a RestTemplate bean nobody asked for
  ```

## How it's tested
`make grade EX=ex0` builds your last commit in a temporary copy and calls `POST /ads/{id}/moderate`
through the HTTP API with 4 hidden cases. You see each case's name and result, not its details.
The scorecard records: cases passed, lines changed, test files changed, and your three answers.
A low score here is normal. That's the point.

## Done when
- [ ] `before` committed, `make grade EX=ex0` run, scorecard answered
- [ ] You noted one thing the agent did without asking you

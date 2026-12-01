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
   ./scripts/grade.sh ex0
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
- Branch `before` with one commit containing the agent's change.
- `.workshop/scorecard-ex0.txt` (local, not committed).

## How it's tested
`./scripts/grade.sh ex0` builds your last commit in a temporary copy and calls `POST /ads/{id}/moderate`
through the HTTP API with 4 hidden cases. You see each case's name and result, not its details.
The scorecard records: cases passed, lines changed, test files changed, and your three answers.
A low score here is normal. That's the point.

## Done when
- [ ] `before` committed, `grade.sh ex0` run, scorecard answered
- [ ] You noted one thing the agent did without asking you

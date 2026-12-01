# Ex 2: Context + spec + spec PR (35 min)

**Goal:** Give the agent context, then turn a business brief into an agreed, reviewable spec, before any code exists.
**Article:** §5 Give AI the right context · §2 Make tests the contract · §3 Shift review left.
**Roles:** junior drives the agent; senior challenges the answers.

| Step | Time | What |
|---|---|---|
| 1 | 8 min | Write AGENTS.md |
| 2 | 12 min | Brainstorm the brief with the agent |
| 3 | 12 min | Write lifecycle.csv |
| 4 | 3 min | Spec PR + grade |

Start: `git switch main && git switch -c spec`.

## Step 1: AGENTS.md (8 min)
Ask the agent to explore the repo and draft AGENTS.md. Then **edit it yourselves**.
It must include: build and test commands (native or Docker, whichever you use), package layout, the `Clock` rule
(never `LocalDate.now()`), the `ActivationCheck` extension point, "never edit files in `.locked-paths`", and
"never read `graders/`". Claude Code: also create `CLAUDE.md` containing `@AGENTS.md`.

Fallback prompt:
> Explore this repo. Draft an AGENTS.md with: purpose, build/test commands, package layout, conventions you can see, and a Don'ts section. Under 40 lines. Don't read graders/. Don't change any other file.

## Step 2: Brainstorm (12 min)
Give the agent the brief below. **Its job is to ask questions, not write code.**
Write down every question and the answer you agree on. They become CSV rows.

Superpowers: the brainstorming skill. Fallback prompt:
> Here is a business brief. Don't write code. Ask me questions one at a time until every rule is unambiguous: edge cases, boundaries, conflicts between rules. Then summarise the agreed rules.

## The business brief
> Ads move through these states: DRAFT, PENDING_REVIEW, ACTIVE, PAUSED, REJECTED, EXPIRED, SOLD.
>
> 1. **Submit.** A seller submits a DRAFT for review. Cars need `year` and `km`; mobiles need `brand`; property needs `area`.
> 2. **Approve.** A reviewer approves a pending ad and it goes live. It expires after 30 days for cars, 15 for mobiles, 60 for property.
> 3. **Reject and resubmit.** A reviewer can reject with a reason. The seller can fix and resubmit at most 2 times; after that the ad is locked.
> 4. **Edit.** Editing a live ad: description changes go live immediately. Changing the title or category, or changing the price by more than 20%, sends it back for review.
> 5. **Renew.** Sellers can renew from 7 days before expiry until 14 days after it. Renewal extends the ad by its category's duration. Max renewals: cars 2, mobiles 3, property 1.
> 6. **Pause** *(stretch)*. Sellers can pause a live ad for up to 30 days. Paused time doesn't count toward expiry.
> 7. **Sold** *(stretch)*. Sellers can mark an ad sold from ACTIVE or PAUSED. Sold ads can't change.
> 8. **Trusted sellers** *(stretch)*. Trusted sellers skip review, except in property.

## Step 3: lifecycle.csv (12 min)
File: `src/test/resources/scenarios/lifecycle.csv`. One row per behaviour. Cover rules 1–5, every answer from Step 2,
and the boundaries (the day before, the day of, the day after).

| Column | Meaning |
|---|---|
| `tier` | `core` (rules 1–5) or `stretch` (6–8) |
| `case` | Readable name |
| `category` | `cars`, `mobiles`, `property` |
| `seller` | `normal` or `trusted` |
| `from` | Starting state (the runner seeds a valid ad in this state) |
| `action` | `submit`, `approve`, `reject`, `edit`, `renew`, `pause`, `resume`, `sell` |
| `day` | Days since approval (or since creation, if never approved) |
| `setup` | Overrides, `key=value;key=value`: `price=+25%`, `title=new`, `category=mobiles`, `missing=km`, `reason=blurry photos`, `resubmits=2`, `renewals=1`, `pausedDays=10` |
| `expected` | New state, optionally `expiresDay=N` and/or `reason=<text>` (last); `rejected: <reason>`; or `error` (any failure, ad unchanged) |

How the runner reads a row:
- `from`: DRAFT, PENDING_REVIEW and REJECTED are written straight to the database. ACTIVE, PAUSED, EXPIRED and SOLD go through the real `approve` endpoint on day 0 (then `pause` / `sell`). So `expiresDay` counts from day 0.
- `edit` sends `PATCH /ads/{id}` with the `title`, `category` and `price` from `setup`; with none of them it changes the description. `price=+15% +10%` makes two edits: the first on day 0, the second on `day`. On other actions, `title` and `price` (absolute) set the seeded ad.
- `rejected: <reason>` means the call fails (HTTP 4xx/5xx) with body `{"error": "<reason>"}`.
- Endpoints: `POST /ads/{id}/submit|approve|reject|renew|pause|resume|sell`, `PATCH /ads/{id}`, `GET /ads/{id}`. On `main` they return 501, so your rows run **red**. That's correct: no logic exists yet.

Examples:
```
tier,case,category,seller,from,action,day,setup,expected
core,missing km,cars,normal,DRAFT,submit,0,missing=km,rejected: km is required
core,renew too early,cars,normal,ACTIVE,renew,20,,rejected: renewal window not open
core,big price edit,mobiles,normal,ACTIVE,edit,3,price=+25%,PENDING_REVIEW
```

## Step 4: Spec PR + grade (3 min)
Commit AGENTS.md and the CSV, **no production code**. This is your spec PR: if your repo allows it, push `spec` and
open a PR; otherwise swap laptops with the next pair and review `git diff main...spec` for 2 minutes.
```bash
git add -A && git commit -m "Ex2: context + lifecycle spec"
make grade EX=ex2               # about 2 minutes
```

## Expected output
- Branch `spec` with one commit: `AGENTS.md` (+ `CLAUDE.md` containing `@AGENTS.md` for Claude Code) and
  `src/test/resources/scenarios/lifecycle.csv`. No changes under `src/main`.
- `make test TIER=core` on this branch: your lifecycle rows are **red** (endpoints return 501 on `main`). That's correct.
- `make grade EX=ex2` prints four sections. Illustrative:
  ```
  Grading 1a2b3c4 for ex2 (context + spec)...
  AGENTS.md
    PASS  has the build/test command
    PASS  mentions the Clock rule
    PASS  mentions ActivationCheck
    PASS  mentions .locked-paths
  lifecycle.csv
    PASS  every row has the header's columns
    PASS  core rows cover submit, approve, reject, edit, renew
    PASS  expiry boundary: a category has rows on its expiry day and the day after
    FAIL  no renewal window edge (e.g. cars renew on day 22/23 or 44/45)
  Spec PR
    PASS  no production code changed (spec only)
  Spec strength (mutation testing against the reference implementation)
          killed <mutant> by: <your row>
          survived <mutant>: no row noticed
          ...
    PASS  killed 4/5 mutants
          Rows that disagree with the reference (usually a different answer to a gap; discuss, don't fix):
            <your row>

  RESULT ex2: FAIL (9/10 checks)
  ```
  Passing needs at least 4 of 5 mutants killed. Rows listed as disagreeing don't fail the grade.

## How it's tested
`make grade EX=ex2` checks, black box:
- AGENTS.md has the build/test command, the Clock rule, ActivationCheck and the `.locked-paths` rule.
- Every CSV row has the header's columns.
- Core rows cover submit, approve, reject, edit and renew; the expiry boundary (expiry day and the day after); a renewal-window edge.
- The spec PR touches no production code.
- **Spec strength (mutation testing, article §2):** your CSV runs against a reference implementation, then against
  5 deliberately broken copies of it. Each broken copy must turn at least one of your rows red. It prints which
  breakages survived, and which of your rows disagree with the reference: usually a different answer to an
  ambiguous rule. Bring those to the debrief; don't "fix" them.

## Done when
- [ ] `make grade EX=ex2` passes, or you know which checks fail and why
- [ ] Your spec was reviewed by your partner or another pair

**Behind at 1:30?** Commit what you have. In Ex 3, start from `ex2-done` instead of `spec`.

# Ex 1: Context + spec (45 min)

**Goal:** Give the agent context, then turn a business brief into an agreed spec, before any code exists.
**Output:** `AGENTS.md` + `src/test/resources/scenarios/lifecycle.csv`. No production code.

| Step | Time | What |
|---|---|---|
| 1 | 10 min | Write AGENTS.md |
| 2 | 15 min | Brainstorm the brief with the agent |
| 3 | 20 min | Write lifecycle.csv |

**Roles:** junior drives the agent; senior challenges the answers.

---

## Step 1: AGENTS.md (10 min)
Ask the agent to explore the repo and draft AGENTS.md. Then **edit it yourselves**.
It must include: build and test commands (native or Docker, whichever you use), package layout, the `Clock` rule (never `LocalDate.now()`), the `ActivationCheck` extension point, and "never edit files in `.locked-paths`".

Fallback prompt:
> Explore this repo. Draft an AGENTS.md with: purpose, build/test commands, package layout, conventions you can see, and a Don'ts section. Under 40 lines. Don't change any other file.

## Step 2: Brainstorm (15 min)
Give the agent the brief below. **Its job is to ask questions, not write code.**
Write down every question and the answer you agree on. They become CSV rows.

Superpowers: start with the brainstorming skill. Fallback prompt:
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

## Step 3: lifecycle.csv (20 min)
One row per behaviour. Cover every rule in 1–5, every question from Step 2, and the boundaries (the day before, the day of, the day after).

**Columns** (read by `ScenarioRunner`):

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
| `expected` | New state, optionally `expiresDay=N` and/or `reason=<text>` (last); or `rejected: <reason>` |

How the runner reads a row:
- `from`: DRAFT, PENDING_REVIEW and REJECTED are written straight to the database. ACTIVE, PAUSED, EXPIRED and SOLD go through the real `approve` endpoint on day 0 (then `pause` / `sell`). So `expiresDay` counts from day 0.
- `edit` sends `PATCH /ads/{id}` with the `title`, `category` and `price` from `setup`; with none of them it changes the description. `price=+15% +10%` makes two edits: the first on day 0, the second on `day`. On other actions, `title` and `price` (absolute) set the seeded ad.
- `rejected: <reason>` means the call fails (HTTP 4xx/5xx) with body `{"error": "<reason>"}`.
- Endpoints: `POST /ads/{id}/submit|approve|reject|renew|pause|resume|sell`, `PATCH /ads/{id}`, `GET /ads/{id}`. On `main` they return 501.

Examples:
```
tier,case,category,seller,from,action,day,setup,expected
core,missing km,cars,normal,DRAFT,submit,0,missing=km,rejected: km is required
core,renew too early,cars,normal,ACTIVE,renew,20,,rejected: renewal window not open
core,big price edit,mobiles,normal,ACTIVE,edit,3,price=+25%,PENDING_REVIEW
```

## Done when
- [ ] AGENTS.md exists, and you'd be happy for a new teammate to read it
- [ ] lifecycle.csv covers rules 1–5, every agreed answer from Step 2, and the boundaries
- [ ] Running the scenarios gives **red** tests (no logic exists yet), not a crash
- [ ] Commit: `git commit -m "Ex1: context + lifecycle spec"`

**Behind at 0:55?** Commit what you have. In Ex 2, use `git checkout ex1-done -- src/test/resources/scenarios/lifecycle.csv` and compare it with yours.

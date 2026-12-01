# Scenario CSVs

Tests are data. Every CSV in `src/test/resources/scenarios/` (not sub-folders) is run by `ScenarioRunner`
through the HTTP API. One row = one test, named `file: case`.

```bash
make test                                   # all rows
make test TIER=core                         # one tier; a comma list works too: TIER=core,stretch
make test TIER=core DOCKER=1                # in Docker
```
Rules: no commas inside a cell (use `;`), lines starting with `#` are comments.
After a run, `target/scenario-results.tsv` lists each row with PASS/FAIL and the first line of the failure.

## Ad scenarios
```
tier,case,category,seller,from,action,day,setup,expected
core,missing km,cars,normal,DRAFT,submit,0,missing=km,rejected: km is required
```

| Column | Meaning |
|---|---|
| `tier` | Group name for `make test TIER=…` (`core`, `stretch`, `price`, …) |
| `case` | Readable name |
| `category` | `cars`, `mobiles`, `property` |
| `seller` | `normal` or `trusted` |
| `from` | Starting state; the runner seeds a valid ad (all required attributes) in it |
| `action` | `submit`, `approve`, `reject`, `edit`, `renew`, `pause`, `resume`, `sell`, `moderate` |
| `day` | Days since approval (or since creation if never approved); set on the `MutableClock` |
| `setup` | `key=value;key=value` (below) |
| `expected` | See below |

### Seeding (`from`)
- DRAFT, PENDING_REVIEW, REJECTED: written straight to the database on day 0.
- ACTIVE, PAUSED, EXPIRED, SOLD: through the real `approve` endpoint on day 0 (then `pause` / `sell`; EXPIRED is set after approval).
  So `expiresDay` counts from day 0, and on `main` (no lifecycle yet) these rows fail at seeding.

### Setup keys
| Key | Effect |
|---|---|
| `price` | On `edit`: new price, absolute or `+N%`/`-N%`; `+15% +10%` makes two edits (day 0, then `day`). Otherwise: the seeded price |
| `title` | On `edit`: new title. Otherwise: the seeded title |
| `category` | On `edit`: new category |
| `missing` | Seed without this attribute (`missing=km`) |
| `reason` | Reason sent by `reject` (default `photos are blurry`) |
| `resubmits`, `renewals`, `pausedDays` | Seed these counters |
| `activeAds` | Seed N other ACTIVE ads for the same seller and category |
| `stubDelayMs`, `stubFail` | Make the moderation stub slow / failing for this row |
| `maxMs` | The action must answer within N ms |

An `edit` with none of `title`, `category`, `price` changes the description.

### Expected
| Form | Passes when |
|---|---|
| `ACTIVE` | Call succeeds and `GET /ads/{id}` shows this status |
| `ACTIVE expiresDay=30` | … and `expiresAt` is day 30 |
| `REJECTED reason=prohibited content` | … and `rejectionReason` matches (`reason=` goes last) |
| `rejected: km is required` | Call fails (4xx/5xx) with exactly this `error` |
| `error` | Call fails with any message (not 404/405/501), and the ad's status is unchanged |

## Search scenarios
A CSV whose header has a `query` column:
```
tier,case,query,expected
search,cars newest first,category=cars&status=ACTIVE,titles: Creta 2022|City 2020|Swift 2018
```
Before each row the runner loads the ads in `scenarios/seed/search-ads.csv` and calls `GET /ads/search?<query>`.
`expected` is `titles: A|B` (in order; `titles:` alone for none), `rejected: <reason>`, or `error`.

## Running another folder
The runner property `scenario.dir` points it at another folder of CSVs. `make grade` uses it to run hidden cases; you don't need it yourself.

# API

Base URL `http://localhost:8080`. JSON in and out.

## Errors
Every error body is `{"error": "<reason>"}` with a 4xx/5xx status.
In code: throw `ResponseStatusException(status, reason)`; `ErrorHandler` formats it.

## Ads
| Method | Path | Body | On `main` |
|---|---|---|---|
| `POST` | `/ads` | `{"title", "description", "category", "price", "attributes", "sellerId"}` | Creates a DRAFT (201) |
| `GET` | `/ads` | | Lists all ads |
| `GET` | `/ads/{id}` | | One ad, 404 if unknown |
| `PATCH` | `/ads/{id}` | Any of `title`, `description`, `category`, `price`, `attributes` | 501 |
| `POST` | `/ads/{id}/submit` | | 501 |
| `POST` | `/ads/{id}/approve` | | 501 |
| `POST` | `/ads/{id}/reject` | `{"reason": "..."}` | 501 |
| `POST` | `/ads/{id}/renew` | | 501 |
| `POST` | `/ads/{id}/pause` | | 501 |
| `POST` | `/ads/{id}/resume` | | 501 |
| `POST` | `/ads/{id}/sell` | | 501 |

The 501 actions are the lifecycle you specify in Ex 2 and build in Ex 3.

Example:
```bash
curl -X POST localhost:8080/ads -H 'Content-Type: application/json' -d '{
  "title": "Swift VXi", "description": "One owner", "category": "cars", "price": 450000,
  "attributes": {"year": "2018", "km": "52000"}, "sellerId": 1 }'
```

### Ad
| Field | Notes |
|---|---|
| `id` | Generated |
| `title`, `description` | |
| `category` | `cars`, `mobiles`, `property` |
| `price` | Rupees, whole number |
| `status` | `DRAFT`, `PENDING_REVIEW`, `ACTIVE`, `PAUSED`, `REJECTED`, `EXPIRED`, `SOLD` |
| `attributes` | `year`, `km` (cars), `brand` (mobiles), `area` (property) |
| `sellerId` | `1` normal seller, `2` trusted seller (seeded by `data.sql`) |
| `createdAt`, `approvedAt`, `expiresAt` | ISO-8601 instants, from the injected `Clock` |
| `rejectionReason` | Set when REJECTED |
| `resubmitCount`, `renewalCount`, `pausedDays` | Counters for the lifecycle rules |

## Moderation stub
A fake moderation service, served by the same app.

`POST /stub/moderation` with `{"title": "...", "description": "..."}` returns:
- `{"decision": "approve"}`, or
- `{"decision": "reject", "reason": "prohibited content"}` when the title or description contains "banned".

Its base URL is the property `moderation.base-url` (this app's own port, known only once the server has started).
Make it slow or failing with `moderation.stub.delay-ms` and `moderation.stub.fail=true`
(scenario rows can set both per row: `stubDelayMs`, `stubFail`).

## Built during the exercises
| Exercise | Endpoint |
|---|---|
| Ex 0/1 | `POST /ads/{id}/moderate`: asks moderation; rejected → REJECTED with the reason |
| Ex 4 | `GET /ads/search?category=&minPrice=&maxPrice=&status=&page=&size=` → `{"items", "page", "size", "total"}`, newest first |

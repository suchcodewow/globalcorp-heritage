# Backend API contracts

The UI calls three backend services when their mode is `http`. Each service must implement
the endpoints below. `HttpClientContractTest` pins the exact paths and JSON shapes.

## Rules for every service

- **Get or create.** Any `/users/{username}/...` request for an unknown username creates that
  customer's data, then answers. There is no separate sign-up call.
- **Deterministic seed.** Generate a new customer from a seeded RNG, where
  `seed = most significant 64 bits of UUIDv3(MD5("<domain>:<username>"))` and domain is
  `finance`, `insurance` or `retail` (retail also uses `retail-profile` for the shipping address
  and card, so order generation is unaffected). In-memory mode then rebuilds the same customer after a restart.
- **Usernames** arrive lower-cased and match `[a-z0-9._@-]{1,64}`.
- **Storage:** `STORAGE_MODE=memory|db`. Memory is the default. Finance uses MySQL 8.4;
  insurance and retail use PostgreSQL. Harness Database DevOps supports both.
- **JSON:** camelCase fields, money as JSON numbers with 2 decimal places, dates as ISO `yyyy-MM-dd`,
  enums as UPPER_SNAKE strings.
- **Business failures** (insufficient funds, unknown SKU) return 200 with `success: false`
  and a human-readable `message`. Reserve 4xx/5xx for real errors; the UI shows a
  "temporarily unavailable" page for those.
- **Health:** `GET /health/live` and `GET /health/ready`.

## globalcorp-finance

| Method | Path | Body | Response |
|---|---|---|---|
| GET | `/api/v1/users/{u}/accounts` | | `Account[]` |
| GET | `/api/v1/users/{u}/transactions?limit=25&accountId=` | | `Transaction[]`, newest first |
| POST | `/api/v1/users/{u}/transfers` | `TransferRequest` | `TransferResult` |

```jsonc
// Account. type: CHECKING | SAVINGS | CREDIT_CARD | BROKERAGE
{ "id": "uuid", "type": "CHECKING", "name": "Everyday Checking", "maskedNumber": "•••• 1234",
  "balance": 1520.75, "currency": "USD" }
// Transaction (negative amount = money out)
{ "id": "uuid", "accountId": "uuid", "date": "2026-11-01", "description": "Corner Coffee",
  "category": "Dining", "amount": -4.50 }
// TransferRequest / TransferResult. Only CHECKING and SAVINGS can transfer.
{ "fromAccountId": "uuid", "toAccountId": "uuid", "amount": 100.00, "memo": "Rent" }
{ "success": true, "message": "Transferred $100.00 to High-Yield Savings.", "confirmationId": "TRF-1A2B3C4D" }
```

## globalcorp-insurance

| Method | Path | Body | Response |
|---|---|---|---|
| GET | `/api/v1/users/{u}/policies` | | `Policy[]` |
| GET | `/api/v1/users/{u}/claims` | | `Claim[]`, newest first |
| POST | `/api/v1/users/{u}/claims` | `ClaimRequest` | `ClaimResult` |

```jsonc
// Policy. type: AUTO | HOME | RENTERS | LIFE | PET; status: ACTIVE | PENDING_RENEWAL | LAPSED
{ "id": "uuid", "type": "AUTO", "policyNumber": "A-12345678", "insuredItem": "2022 Subaru Outback",
  "monthlyPremium": 142.10, "coverageAmount": 250000, "deductible": 500, "status": "ACTIVE",
  "effectiveDate": "2026-03-01", "expirationDate": "2027-03-01" }
// Claim. status: SUBMITTED | IN_REVIEW | APPROVED | PAID | DENIED
{ "id": "uuid", "policyId": "uuid", "claimNumber": "CLM-123456", "filedDate": "2026-10-02",
  "description": "Windshield chip repair", "amount": 350.00, "status": "PAID" }
// ClaimRequest / ClaimResult. Claims against LAPSED policies fail.
{ "policyId": "uuid", "description": "Hail damage", "amount": 1200.00 }
{ "success": true, "message": "Claim CLM-654321 submitted.", "claim": { /* Claim */ } }
```

## globalcorp-retail

| Method | Path | Body | Response |
|---|---|---|---|
| GET | `/api/v1/products` | | `Product[]` |
| GET | `/api/v1/users/{u}/orders` | | `Order[]`, newest first |
| GET | `/api/v1/users/{u}/orders/{id}` | | `Order`, or 404 |
| GET | `/api/v1/users/{u}/profile` | | `Profile` |
| POST | `/api/v1/users/{u}/orders` | `OrderRequest` | `OrderResult` |

```jsonc
// Product. icon is a Bootstrap Icons name without the "bi-" prefix.
{ "sku": "GC-1001", "name": "Noise-Cancelling Headphones", "category": "Electronics",
  "icon": "headphones", "price": 249.99 }
// Order. status: PROCESSING | SHIPPED | DELIVERED | RETURNED
{ "id": "uuid", "orderNumber": "GC12345678", "placedDate": "2026-09-14", "status": "DELIVERED",
  "items": [ { "sku": "GC-2002", "name": "Pour-Over Coffee Set", "quantity": 2, "unitPrice": 54.00 } ],
  "total": 108.00,
  "shippingAddress": { /* Address */ } }
// Address. line2 is "" when there is none. Never null.
{ "fullName": "Avery Chen", "line1": "412 Maple Street", "line2": "", "city": "Springfield",
  "state": "IL", "postalCode": "62704", "country": "US" }
// Profile: the shipping address and card on file, generated for a new customer.
// Only the last four card digits exist anywhere; the full number is never stored or sent.
{ "shippingAddress": { /* Address */ },
  "card": { "brand": "VISA", "last4": "4242", "expMonth": 9, "expYear": 2029, "holderName": "AVERY CHEN" } }
// OrderRequest / OrderResult. quantity 1..99. shippingAddress is optional: leave it out (or null)
// to ship to the address on file. When given, fullName, line1, city, state, postalCode (3 to 10
// characters) and country are required, and no field may pass 100 characters.
{ "items": [ { "sku": "GC-1002", "quantity": 1 } ], "shippingAddress": { /* Address */ } }
{ "success": true, "message": "Order GC87654321 placed.", "order": { /* Order */ } }
// An incomplete address answers 200 with success false and "Enter a complete shipping address."
```

`Order.shippingAddress` is null only for orders created before the field existed.

The cart is not part of this API. The UI keeps it in the session and sends the whole cart as one
`OrderRequest` at checkout.

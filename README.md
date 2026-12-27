# Multi-Tenant GST Invoicing Platform

[![CI](https://github.com/navaneeth06/multi-tenant-gst-platform/actions/workflows/ci.yml/badge.svg)](https://github.com/navaneeth06/multi-tenant-gst-platform/actions/workflows/ci.yml)

A backend for Indian businesses that bill from several branches and states. It keeps each business's data separate,
works out CGST/SGST or IGST, and issues gap-free invoice numbers even when many invoices are created at once. A React
frontend covers signing in, the invoice list and creating invoices.

**Live demo:** https://gst.nt-lab.xyz. Click **Use demo account** to sign in to a sample business with 24 invoices.

**Java 21 · Spring Boot 3.5 · Spring Security (JWT) · PostgreSQL · Flyway · JPA/Hibernate · MapStruct · Testcontainers ·
React · TypeScript · Docker · GitHub Actions**

> **Status:** in active development. Invoicing, e-invoice registration, access control and automated tests are done.

## Engineering highlights

| Problem | Solution |
|---|---|
| Two invoices created at once must not share a number, or leave a gap | One counter row per GSTIN and financial year, locked with `SELECT ... FOR UPDATE` in the same transaction as the invoice |
| The first invoice of a year has no counter row to lock | `INSERT ... ON CONFLICT DO NOTHING` before taking the lock |
| A client retries, or a user double-clicks | `Idempotency-Key` header, checked again after the lock, so parallel duplicates return the original invoice. Reusing a key for a different invoice gets 409 |
| One business must never see another's data | The tenant comes from the logged-in user, never from the request. Every query on tenant data includes the tenant, including the customer and products on an invoice, and another business's records return 404 |
| Users should only do what their role allows, where they are allowed | A permission check on every business route, plus branch access for invoices. Permissions are read on each request, so changes apply at once |
| Old invoices must not change when a product does | Unit price and GST rate are copied onto each invoice line |
| Totals must match their lines to the paisa | `BigDecimal` with one rounding rule; totals are the sum of the rounded lines |
| Each invoice must be registered with the e-invoice portal, which can be slow or down | Transactional outbox: the invoice and an outbox event are saved together, and a background worker registers it with retries and backoff |
| Several workers must not register the same invoice twice | The worker claims events with `FOR UPDATE SKIP LOCKED` |

**Tested against real PostgreSQL.** The suite runs over HTTP with Testcontainers. It sends 50 parallel invoice requests
across two branches and checks for numbers 1 to 50 exactly, then sends 20 parallel duplicates and checks that only one
invoice exists. It also covers reused idempotency keys, inactive branches and products, e-invoice retries, parallel
outbox workers, permissions, branch access, tenant isolation and refresh tokens.

## How an invoice is created

```mermaid
sequenceDiagram
    participant C as Client
    participant S as Invoice service
    participant DB as PostgreSQL
    C->>S: POST /api/v1/invoices (Idempotency-Key)
    Note over S,DB: One transaction
    S->>DB: Look for an invoice with this key
    S->>DB: Load branch, customer and products for this tenant
    S->>S: Calculate tax for each line
    S->>DB: Create the counter row if missing
    S->>DB: Lock the counter row
    S->>DB: Check the key again
    S->>DB: Save the next number, invoice, lines and outbox event
    S-->>C: 201 Created (PENDING_IRN)
```

If any step fails, the whole transaction rolls back, including the counter, so no number is lost.

## How an invoice is registered (e-invoicing)

```mermaid
sequenceDiagram
    participant W as Outbox worker
    participant DB as PostgreSQL
    participant P as E-invoice portal (mock)
    loop Every 2 seconds
        W->>DB: Claim due events (FOR UPDATE SKIP LOCKED)
        W->>P: Register invoice
        alt Success
            P-->>W: IRN
            W->>DB: Save IRN, invoice IRN_GENERATED, event PROCESSED
        else Failure
            W->>DB: Retry after 10s, 20s, 40s ... then IRN_FAILED after 5 attempts
        end
    end
```

The portal is mocked and fails 20% of calls by default (`EINVOICE_MOCK_FAILURE_RATE`), so the retries can be seen in
the logs. Like the real one, it returns a SHA-256 IRN built from the GSTIN, financial year and invoice number, so
registering an invoice twice gives the same IRN.

## Data model

```mermaid
erDiagram
    TENANT ||--o{ GST_REGISTRATION : "holds, one per state"
    TENANT ||--o{ USER : employs
    TENANT ||--o{ CUSTOMER : bills
    TENANT ||--o{ PRODUCT : sells
    GST_REGISTRATION ||--o{ BRANCH : covers
    GST_REGISTRATION ||--o{ INVOICE_COUNTER : "numbers, one per year"
    BRANCH ||--o{ INVOICE : issues
    CUSTOMER ||--o{ INVOICE : receives
    INVOICE ||--|{ INVOICE_ITEM : contains
    PRODUCT ||--o{ INVOICE_ITEM : "copied into"
    INVOICE ||--o| OUTBOX_EVENT : "registered through"
    USER }o--o{ BRANCH : "is granted access to"
```

## Design decisions

- **Numbers are per GSTIN, not per branch.** GST requires them to be unique within a GSTIN for each financial year, so
  branches that share a GSTIN share a series. The cost is that their invoices wait briefly for each other.
- **A locked row, not a database sequence.** Sequences are faster but leave gaps when a transaction rolls back.
- **Tax depends on the branch's state, not the tenant's.** A business can be registered in several states. If the
  customer is in the same state as the branch, CGST and SGST apply; otherwise IGST does.
- **Email is the login, unique across the platform.** Login doesn't need to ask for the business. The trade-off is that one
  email can belong to only one business.
- **Permissions are not stored in the token.** Each request costs one extra query, but a deactivated user or changed role
  takes effect immediately instead of when the token expires.
- **Short access tokens, single-use refresh tokens.** Access tokens last 15 minutes. Each refresh replaces the 7-day
  refresh token, and only its hash is stored, so a leaked database doesn't expose usable tokens.
- **An outbox, not a call to the portal during the request.** Calling it inside `createInvoice` would make invoicing fail
  whenever the portal is down, and a crash between the call and the commit would leave a registered IRN with no invoice.
  Writing an outbox row in the same transaction means every saved invoice is registered eventually. The outbox could later
  publish to Kafka instead of calling the portal directly.
- **The worker keeps its lock while calling the portal.** This keeps the code simple and stops two workers taking the
  same event. The cost is a held database connection during the call, which is fine at this scale.
- **Tenant filtering in every query, not a global filter.** Each repository call takes the tenant, and tests try to reach
  another business's records through every resource. It depends on discipline, so the next layer would be PostgreSQL
  row-level security, which makes the database refuse other tenants' rows even if a query forgets the tenant.
- **A modular monolith.** Each feature has its own package. One database transaction keeps the invoice and its number
  consistent, which would be much harder across services.

## API

All routes start with `/api/v1` and need `Authorization: Bearer <token>`, except the login routes. Only the platform admin can
manage tenants and change GST rates, HSN codes and units.

| Area | Routes |
|---|---|
| Login | `POST /auth/login`, `/auth/refresh`, `/auth/logout` |
| Invoices | `/invoices` |
| Customers, products | `/customers`, `/products` |
| Business setup | `/tenants`, `/gst-registrations`, `/branches` |
| Users and roles | `/users`, `/roles`, `/roles/{id}/permissions` |
| Master data | `/gst-rates`, `/hsn-codes`, `/units`, `/states` |

Create an invoice:

```http
POST /api/v1/invoices
Authorization: Bearer <token>
Idempotency-Key: order-1042

{
  "branchId": "<uuid>",
  "customerId": "<uuid>",
  "items": [{ "productId": "<uuid>", "quantity": 3 }]
}
```

For a product priced at ₹99.99 with 18% GST, sold within one state (shortened):

```json
{
  "success": true,
  "message": "Invoice created successfully",
  "data": {
    "invoiceNumber": "INV-2026-0001",
    "financialYear": "2026-2027",
    "taxType": "INTRA_STATE",
    "subtotal": 299.97,
    "totalCgst": 27.00,
    "totalSgst": 27.00,
    "totalIgst": 0.00,
    "grandTotal": 353.97
  }
}
```

Errors use the same response format, with status 400, 401, 403, 404 or 409 as appropriate.

## Run it with Docker

You only need Docker.

```bash
git clone https://github.com/navaneeth06/multi-tenant-gst-platform.git
cd multi-tenant-gst-platform
cp .env.example .env      # set JWT_SECRET and SUPERADMIN_PASSWORD
docker compose up --build
```

This starts PostgreSQL and the API at `http://localhost:8080`, with the Indian states and a demo business already
loaded (sign in as `demo@example.com` / `Demo@1234`). Open `http://localhost:8080/swagger-ui.html` to try the API: call
`POST /api/v1/auth/login`, click **Authorize** and paste the access token.

To run the frontend against it (Node 20):

```bash
cd frontend
npm install
npm run dev               # http://localhost:5173, forwards /api to port 8080
```

## Run it without Docker

You need Java 21 and PostgreSQL. The tests also need Docker running.

```bash
git clone https://github.com/navaneeth06/multi-tenant-gst-platform.git
cd multi-tenant-gst-platform
createdb gst_platform
```

Create a `.env` file in the project folder (Git ignores it):

```env
JWT_SECRET=replace-with-a-random-secret-of-at-least-32-characters
DB_URL=jdbc:postgresql://localhost:5432/gst_platform
DB_USERNAME=your_username
DB_PASSWORD=your_password
SUPERADMIN_EMAIL=admin@example.com
SUPERADMIN_PASSWORD=choose-a-strong-password
```

Build and start it. Flyway creates the tables, `--seed=states` adds the Indian states and `--seed=demo` adds the demo
business:

```bash
./mvnw clean package -DskipTests
java -jar target/multi-tenant-gst-platform-0.0.1-SNAPSHOT.jar --seed=states --seed=demo
```

The API runs at `http://localhost:8080`. The first start creates the platform admin from your `.env`. To set up a
business, log in as that admin and call `POST /api/v1/tenants`, which also creates the business's first user:

```json
{
  "name": "ABC Traders",
  "slug": "abc-traders",
  "email": "office@abctraders.in",
  "admin": { "name": "Asha", "email": "asha@abctraders.in", "password": "choose-a-password" }
}
```

Run the tests with `./mvnw test`, and the frontend's with `npm test` in `frontend/`. GitHub Actions runs both on every
push and pull request.

## Next steps

1. Customers and products screens in the frontend
2. PostgreSQL row-level security as a second layer of tenant isolation
3. Daily database backups for the demo server

**Out of scope:** filing GST returns, cess, reverse charge and composition schemes.

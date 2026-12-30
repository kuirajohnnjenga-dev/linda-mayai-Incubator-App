# Linda Mayai Incubator App — API Contracts Overview

**App:** Linda Mayai Incubator App (by **VoltGo Systems** — Eng John Kuira, VoltGo Team)  
**Default Build-Time Server:** `https://keeping-mayor-demanding-malpractice.trycloudflare.com/` (`BuildConfig.SERVER_BASE_URL`)  
**API Prefix:** `/api/v1/` (mounted in Django via `path("api/v1/", include("hatch.urls"))`)

Full specifications live in:
- **OpenAPI 3.1 Spec (v2.5.0):** [`docs/api-contracts.yaml`](./api-contracts.yaml)
- **Implementation Guide & Django Bug-Fix Checklist:** [`DJANGO_BACKEND_API_CONTRACT.md`](../DJANGO_BACKEND_API_CONTRACT.md)

## Quick Summary of Active Endpoints

| Domain | Endpoints | Trailing Slash | Key Rules |
|--------|-----------|----------------|-----------|
| **WhatsApp OTP Auth** | `POST /api/v1/auth/whatsapp-otp/request`<br>`POST /api/v1/auth/whatsapp-otp/verify`<br>`POST /api/v1/auth/token/refresh` | **NO** | Primary login & registration for existing and new farmers. Existing users send blank `display_name`/`county` — do **not** overwrite saved profile fields. Local quick-unlock PIN is **never** sent to Django. Sessions expire after **30 days** (`expires_at` / `expires_in_seconds`). |
| **Shop Products** | `GET /api/v1/products?include_backups=true&is_poultry=true` | **NO** | Must return a bare JSON array `[...]`. Supports `INCUBATOR`, `SPARE_PART`, `DRINKERS_FEEDERS`, `FEEDS`, `POULTRY_EQUIPMENT`, `BACKUP_POWER`, `EGGS`, `TECHNICIAN`. |
| **Direct Orders & Media** | `GET /api/v1/orders`<br>`POST /api/v1/orders`<br>`POST /api/v1/orders/{invoiceNumber}/media`<br>`GET /api/v1/receipts/{invoiceNumber}` | **NO** | Manual WhatsApp order sharing is removed. All orders submit directly to Django Admin → Invoices/Orders. Upsert idempotently by `client_order_id`. `GET /orders` must return a bare JSON array `[...]`. |
| **4-Tab Market** | `GET /api/v1/market/listings/`<br>`POST /api/v1/market/listings/`<br>`POST /api/v1/market/listings/{listingId}/media/`<br>`POST /api/v1/market/listings/{listingId}/view/`<br>`POST /api/v1/market/inquiries/` | **YES** | Tab 1: Official Incubators & Spares (`GET /products`). Tab 2: Farmers Market (`ACTIVE` only, PII-stripped). Tab 3: My Postings (`?mine=true` **must** return `PENDING_VERIFICATION`, `ACTIVE`, `REJECTED`, `SOLD`). Tab 4: My Orders (shop orders + inquiries). Categories include `DRINKERS_FEEDERS` and `FEED` ("Feeds"). |
| **Market Admin** | `GET /api/v1/admin/market/listings/`<br>`PATCH /api/v1/admin/market/listings/{listingId}/verify/`<br>`PATCH /api/v1/admin/market/inquiries/{inquiryId}/` | **YES** | Admin-only verification queue (`/admin/market/` → **Waiting for approval**). |
| **KPLC Outages** | `GET /api/v1/kplc/regions`<br>`GET /api/v1/kplc/interruptions?region=&date=&town=` | **NO** | Daily scheduled outage notices (snake_case fields). |
| **News Feed** | `GET /api/v1/news` | **NO** | Must return a bare JSON array `[...]` with nullable `image_url`/`image`. |
| **Thin-Node Sync** | `GET /api/v1/sync/pull/?since=`<br>`POST /api/v1/sync/push/` | **YES** | Push sends `node_id` + up to 500 items per list (`batches`, `power_logs`, `repair_requests`, `service_orders`, `market_inquiries`). Real purchases use `POST /api/v1/orders`. Response must return `rejected_positions` (0-based indices). |

## Critical Django Rules
1. **Return bare JSON arrays `[...]`** (not `{ "products": [...] }` wrappers) for `GET /products`, `GET /orders`, `GET /market/listings/`, `GET /admin/market/listings/`, and `GET /news`.
2. **Nullable media URLs:** Return valid absolute HTTPS URLs, relative `/media/...` paths, or `null`/omitted — never literal `"null"` or `"none"` strings.
3. **Structured errors:** Return `{ "errorCode": "...", "message": "..." }` on `4xx`/`5xx` (never HTML error pages).
4. **Match trailing slashes exactly** (especially on `POST` endpoints, since Django's `APPEND_SLASH` does not safely redirect `POST` bodies).
5. **Legacy auth endpoints** (`phone-login`, passkeys) are hidden/deprecated in the Android app — do not require them.

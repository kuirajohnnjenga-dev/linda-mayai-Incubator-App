# Linda Mayai Incubator App — Django REST Backend API Contract

**Single Source of Truth:** Django / Django REST Framework (DRF) — including the `hatch` shop app inside `~/kilimo`  
**Android Client Role:** Thin Offline-First Node (Room local cache + Firestore realtime mirror)  
**Brand / Operator:** VoltGo Systems (`kuirajohnnjenga@gmail.com`) — Developed by Eng John Kuira, VoltGo Team  
**Default Build-Time Server:** `https://keeping-mayor-demanding-malpractice.trycloudflare.com/` (`BuildConfig.SERVER_BASE_URL`)  
**API Prefix:** `/api/v1/` (mounted with `path("api/v1/", include("hatch.urls"))`)  
**OpenAPI Spec:** `docs/api-contracts.yaml` (**v2.5.0**)

---

## 0. Django-Side Bug-Fix Checklist (Fix These First!)

The Android client is already wired to these exact behaviors. Fix each item on the Django side (`~/kilimo/hatch`):

1. **Exact Trailing Slashes (`APPEND_SLASH` breaks `POST` redirects!):**
   - **NO trailing slash:** `auth/whatsapp-otp/request`, `auth/whatsapp-otp/verify`, `auth/token/refresh`, `products`, `orders`, `orders/{invoiceNumber}/media`, `receipts/{invoiceNumber}`, `kplc/regions`, `kplc/interruptions`, `news`.
   - **WITH trailing slash:** `market/listings/`, `market/listings/{listingId}/media/`, `market/listings/{listingId}/view/`, `market/inquiries/`, `admin/market/listings/`, `admin/market/listings/{listingId}/verify/`, `admin/market/inquiries/{inquiryId}/`, `sync/pull/`, `sync/push/`, `config/`, `catalog/`.
2. **Return Bare JSON Arrays `[...]`** (NOT `{ "products": [...] }` or `{ "orders": [...] }` wrappers) for:
   `GET /api/v1/products`, `GET /api/v1/orders`, `GET /api/v1/market/listings/`, `GET /api/v1/admin/market/listings/`, and `GET /api/v1/news`.
3. **Existing-User OTP Login Must NOT Overwrite Profile:** On `POST /api/v1/auth/whatsapp-otp/verify`, existing-user login sends `display_name: ""` and `county: ""`. Only save those fields when non-blank (new accounts).
4. **30-Day Monthly Session Expiry:** Return `expires_in_seconds` (max `2592000`) and/or `expires_at` (ISO-8601) from `/auth/whatsapp-otp/verify` and `/auth/token/refresh`. Reject silent refreshes after 30 days so farmers re-verify via WhatsApp OTP.
5. **Direct-to-Admin Idempotent Orders:** `POST /api/v1/orders` MUST upsert idempotently by `client_order_id` and save directly into Django Admin → Invoices/Orders. Manual WhatsApp order sharing has been removed from the app.
6. **Market Verification Queue & `?mine=true`:**
   - `POST /api/v1/market/listings/` MUST store every farmer post in `/admin/market/` (**Waiting for approval**) with `status = "PENDING_VERIFICATION"` and `is_verified_by_sv = false`.
   - `GET /api/v1/market/listings/?mine=true` **MUST** return the farmer's own listings across **ALL statuses** (`PENDING_VERIFICATION`, `ACTIVE`, `REJECTED`, `SOLD`) so Tab 3 (**My Postings**) never hides pending or rejected posts.
   - `GET /api/v1/market/listings/` (without `mine=true`) returns `ACTIVE` listings only (PII-stripped) for Tab 2 (**Farmers Market**).
7. **Nullable / Valid Media URLs (Null-Photo Fix):** Return valid absolute HTTPS URLs, relative `/media/...` paths, or `null`/omitted for `image_url`, `photo_url`, `machine_photo_url`, `old_part_photo_url`. **Never** return literal `"null"` or `"none"` strings.
8. **New Categories (`DRINKERS_FEEDERS` & `FEEDS`/`FEED`):** Add `DRINKERS_FEEDERS` and `FEEDS` to `/api/v1/products` & `/api/v1/orders` (`order_type`), and add `DRINKERS_FEEDERS` to `MarketCategory` (`/api/v1/market/listings/`).
9. **`is_poultry` Flag on `/api/v1/products`:** Tag every product with `is_poultry: true|false` and `is_backup_power: true|false`. Items with both `false` are excluded by the app.
10. **`rejected_positions` on `POST /api/v1/sync/push/`:** Return `"rejected_positions": { "batches": [], "power_logs": [2], ... }` using **0-based indices** (NOT `"rejected": []`). Cap lists at 500 items each.
11. **Structured `4xx`/`5xx` JSON Errors:** Always return `{ "errorCode": "...", "message": "..." }` (never HTML error pages) so the app surfaces actionable error messages on retry.

---

## 1. Architecture Principles (Thin-Node Design)

1. **Zero hardcoded business variables on Android.**  
   All incubators, spare parts, drinkers & feeders, feeds, fertilized eggs, technician services, unit prices, commission percentages, free listing quotas, paid listing fees, M-Pesa paybill numbers, payment instructions, broker terms, news, and KPLC outage notices are owned and served by Django.
2. **Direct Orders & Bidirectional Sync.**  
   - **Real Purchases:** ALL shop orders (from **Service → Order** and **Market Tab 1: Incubators & Spares**) submit directly to `POST /api/v1/orders` (reusing `client_order_id` on retry) and appear in Django Admin → Invoices/Orders. Manual WhatsApp order sharing has been removed.
   - **Downstream (Django → Android):** Client pulls `/api/v1/products?include_backups=true&is_poultry=true`, `/api/v1/orders`, `/api/v1/market/listings/`, `/api/v1/market/listings/?mine=true`, `/api/v1/news`, `/api/v1/kplc/regions`, `/api/v1/kplc/interruptions`, and `/api/v1/sync/pull/?since=<iso_timestamp>`.
   - **Upstream (Android → Django):** Market submissions push via `POST /api/v1/market/listings/`; buyer inquiries push via `POST /api/v1/market/inquiries/`; offline-queued batches, power logs, repair requests, service logs, and inquiries flush via `POST /api/v1/sync/push/` (max 500 items per list, idempotent by permanent `id`).
3. **Strict PII isolation in Brokered Marketplace.**  
   Buyers NEVER receive seller phone numbers, WhatsApp numbers, names, emails, or user IDs in public market endpoints. Django strips all seller contact fields from `/api/v1/market/listings/` and returns `"sv_display_label": "VoltGo Verified Seller"`. Only **Admin** users (`is_admin=True`) can access `private_seller_*`.
4. **Admin-only mutations.**  
   Catalog CRUD, App Config, Market Verification, Inquiry Status/Commission Ledger, and KPLC PDF upload require authenticated Admin JWT (`role == "ADMIN"` or verified email matching `ADMIN_EMAILS`).
5. **Pure Farmer Node (Zero In-App Verification/Approval).**  
   - **Build-Time Server URL:** `SERVER_BASE_URL` is baked into `BuildConfig.SERVER_BASE_URL` before building the APK (via `-PSERVER_BASE_URL=...` or env var). Runtime URL editing has been removed.
   - **Monthly WhatsApp OTP Verification (30-Day Expiry):** Both existing and new customers verify via `POST /api/v1/auth/whatsapp-otp/request` and `/verify`. Django saves the account and returns `expires_in_seconds` / `expires_at` (max 30 days). After 30 days, the app clears the session and forces re-verification via WhatsApp OTP.
   - **Server-Only Market Approval:** Every listing submitted from the app (`POST /api/v1/market/listings/`) is sent with `status = "PENDING_VERIFICATION"` and `is_verified_by_sv = false`. All approvals/rejections happen in Django Admin (`/admin/market/`). Tab 2 (**Farmers Market**) displays **only** `ACTIVE` listings.
   - **Poultry-Only Product Pull:** `GET /api/v1/products?include_backups=true&is_poultry=true` must tag items with `"is_poultry": true|false` (and `"is_backup_power": true|false`). Items marked `is_poultry: false` (and not backup power) are excluded in the app.
   - **Nullable Photo Safety:** Returning `null` (or omitting) photo fields is safe; never return literal `"null"` or `"none"` strings. Relative `/media/...` paths are resolved against `BuildConfig.SERVER_BASE_URL`.

---

## 2. Authentication & RBAC

### Primary Flow: WhatsApp OTP (30-Day Monthly Verification)

| Flow | Endpoint (NO trailing slash!) | Request Body | Response |
|------|-------------------------------|--------------|----------|
| **1. Request WhatsApp OTP** | `POST /api/v1/auth/whatsapp-otp/request` | `{ "phone": "+254712345678", "device_id": "node_...", "deviceIdCamel": "node_..." }` | `{ "challenge_id": "...", "expires_in_seconds": 300, "message": "Verification code sent to WhatsApp." }` |
| **2a. Verify — Existing User (`LOGIN_OTP`)** | `POST /api/v1/auth/whatsapp-otp/verify` | `{ "challenge_id": "...", "code": "482910", "phone": "+254712345678", "device_id": "node_...", "display_name": "", "county": "", "farm_name": "" }` | `{ "accessToken", "refreshToken", "farmerId", "customer_name", "phone", "expires_in_seconds": 2592000, "expires_at": "2027-01-29T..." }` |
| **2b. Verify — New User (`CREATE_ACCOUNT`)** | `POST /api/v1/auth/whatsapp-otp/verify` | `{ "challenge_id": "...", "code": "482910", "phone": "+254712345678", "device_id": "node_...", "display_name": "Mary W.", "county": "Nakuru", "farm_name": "Green Hatch" }` | Same as above (creates user record on Django with 30-day expiry) |
| **3. Refresh Access Token** | `POST /api/v1/auth/token/refresh` | `{ "refreshToken": "<jwt>", "refresh": "<jwt>", "deviceId": "android" }` | `{ "accessToken", "refreshToken", "expires_in_seconds", "expires_at" }` |
| *Legacy / Admin Optional* Firebase ID Token Exchange | `POST /api/v1/auth/firebase/` | `{ "id_token": "<firebase_or_google_jwt>" }` | `{ "access": "<jwt>", "refresh": "<jwt>" }` |

> **Critical Auth Rules:**
> - **Do NOT overwrite existing profile fields** when `display_name`, `county`, or `farm_name` arrive as empty strings `""` (sent by `LOGIN_OTP` for returning farmers).
> - **Local Quick-Unlock PIN is never sent to Django:** After setting up an account, Android hashes the user's 4–6 digit PIN locally (salted SHA-256) strictly for fast device unlock while the 30-day WhatsApp token remains valid.
> - **Passkeys and `phone-login` are hidden/deprecated** in the Android UI.

**Headers sent by Android:**
- `Accept: application/json`
- `X-Client-Platform: android`
- `Authorization: Bearer <accessToken>` (attached automatically while session is valid and not expired)
*(Note: `node_id` is sent in the JSON body of `POST /api/v1/sync/push/`, not as a header.)*

**Admin RBAC (`IsVoltGoAdmin` permission class):**
```python
class IsVoltGoAdmin(BasePermission):
    def has_permission(self, request, view):
        user = request.user
        return bool(
            user
            and user.is_authenticated
            and (user.role == "ADMIN" or user.email.lower() in settings.VOLTGO_ADMIN_EMAILS)
        )
```

---

## 3. Core Django Models (`apps/incubator/models.py`)

```python
from django.db import models
from django.contrib.auth.models import AbstractUser

class User(AbstractUser):
    ROLE_CHOICES = [("FARMER", "Farmer"), ("ADMIN", "Admin"), ("TECHNICIAN", "Technician")]
    firebase_uid = models.CharField(max_length=128, unique=True, null=True, blank=True)
    role = models.CharField(max_length=16, choices=ROLE_CHOICES, default="FARMER")
    whatsapp_phone = models.CharField(max_length=24, blank=True)
    farm_name = models.CharField(max_length=80, blank=True)
    county = models.CharField(max_length=60, default="Nairobi")
    kplc_region = models.CharField(max_length=40, default="Nairobi")
    machine_serial = models.CharField(max_length=40, blank=True)  # Verified invoice
    machine_verified = models.BooleanField(default=False)
    plan_type = models.CharField(max_length=20, default="TRIAL")  # FREE_OWNER, MONTHLY_300, TRIAL
    plan_status = models.CharField(max_length=20, default="ACTIVE")
    monthly_fee_ksh = models.PositiveIntegerField(default=300)
    fcm_token = models.CharField(max_length=255, blank=True)
    water_reminder_enabled = models.BooleanField(default=True)
    water_reminder_hour = models.PositiveSmallIntegerField(default=8)
    water_reminder_minute = models.PositiveSmallIntegerField(default=0)
    updated_at = models.DateTimeField(auto_now=True)

class AppConfig(models.Model):
    """Singleton row controlling all commercial rules without app releases."""
    key = models.CharField(max_length=32, unique=True, default="global")
    commission_rate_pct = models.PositiveSmallIntegerField(default=10)
    free_listing_limit = models.PositiveSmallIntegerField(default=2)
    paid_listing_fee_ksh = models.PositiveIntegerField(default=200)
    mpesa_paybill = models.CharField(max_length=32, default="")
    mpesa_account_prefix = models.CharField(max_length=32, default="SV-")
    support_whatsapp = models.CharField(max_length=24, default="")
    support_email = models.EmailField(default="kuirajohnnjenga@gmail.com")
    payment_instructions = models.TextField(blank=True)
    broker_terms = models.TextField(blank=True)
    updated_at = models.DateTimeField(auto_now=True)

class CatalogItem(models.Model):
    CATEGORY_CHOICES = [
        ("INCUBATOR", "Incubator"),
        ("SPARE_PART", "Spare Part"),
        ("DRINKERS_FEEDERS", "Drinkers & Feeders"),
        ("FEEDS", "Feeds"),
        ("POULTRY_EQUIPMENT", "Poultry Gear"),
        ("BACKUP_POWER", "Power & Solar"),
        ("EGGS", "Eggs"),
        ("TECHNICIAN", "Technician"),
    ]
    id = models.CharField(max_length=64, primary_key=True)
    category = models.CharField(max_length=24, choices=CATEGORY_CHOICES)
    name = models.CharField(max_length=100)
    sw_name = models.CharField(max_length=100, blank=True)
    description = models.TextField(blank=True)
    unit_label = models.CharField(max_length=30, default="piece")
    price_ksh = models.PositiveIntegerField(default=0)
    stock_qty = models.IntegerField(default=0)
    is_active = models.BooleanField(default=True)
    is_poultry = models.BooleanField(default=True)
    is_backup_power = models.BooleanField(default=False)
    image_url = models.URLField(blank=True, null=True)
    updated_at = models.DateTimeField(auto_now=True)

class MarketListing(models.Model):
    STATUS_CHOICES = [
        ("PENDING_VERIFICATION", "Pending Verification"),
        ("ACTIVE", "Active"),
        ("REJECTED", "Rejected"),
        ("SOLD", "Sold"),
    ]
    id = models.CharField(max_length=64, primary_key=True)
    seller = models.ForeignKey(User, on_delete=models.CASCADE, related_name="listings")
    title = models.CharField(max_length=100)
    category = models.CharField(max_length=24, db_index=True)  # REQUIRED: INCUBATOR, CHICKS, EGGS, BIRDS, DRINKERS_FEEDERS, FEED, EQUIPMENT, PRODUCE
    is_sv_official = models.BooleanField(default=False)
    price_ksh = models.PositiveIntegerField()
    unit = models.CharField(max_length=30, default="each")
    county = models.CharField(max_length=60)
    description = models.TextField(blank=True)
    photo = models.ImageField(upload_to="market/", null=True, blank=True)
    status = models.CharField(max_length=24, choices=STATUS_CHOICES, default="PENDING_VERIFICATION")
    is_verified_by_sv = models.BooleanField(default=False)
    is_free_quota_slot = models.BooleanField(default=True)
    listing_fee_ref = models.CharField(max_length=60, blank=True)  # M-Pesa ref if past free limit
    view_count = models.PositiveIntegerField(default=0)
    # Private seller contact — NEVER exposed in public serializers!
    private_seller_name = models.CharField(max_length=80, blank=True)
    private_seller_phone = models.CharField(max_length=24, blank=True)
    private_seller_email = models.EmailField(blank=True)
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

class MarketInquiry(models.Model):
    STATUS_CHOICES = [
        ("NEW", "New"),
        ("CONTACTED", "Contacted"),
        ("PAYMENT_PENDING", "Payment Pending"),
        ("PAID", "Paid"),
        ("DELIVERED", "Delivered"),
        ("CANCELLED", "Cancelled"),
    ]
    id = models.CharField(max_length=64, primary_key=True)
    listing = models.ForeignKey(MarketListing, on_delete=models.CASCADE, related_name="inquiries")
    buyer = models.ForeignKey(User, on_delete=models.CASCADE, related_name="buyer_inquiries")
    buyer_name = models.CharField(max_length=80)
    buyer_phone = models.CharField(max_length=24)
    buyer_location = models.CharField(max_length=80)
    quantity = models.PositiveIntegerField(default=1)
    gross_total_ksh = models.PositiveIntegerField()
    commission_rate_pct = models.PositiveSmallIntegerField()
    commission_ksh = models.PositiveIntegerField()
    seller_payout_ksh = models.PositiveIntegerField()
    notes = models.TextField(blank=True)
    status = models.CharField(max_length=24, choices=STATUS_CHOICES, default="NEW")
    mpesa_receipt = models.CharField(max_length=40, blank=True)
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

class KplcNotice(models.Model):
    id = models.CharField(max_length=64, primary_key=True)
    region = models.CharField(max_length=60)
    county = models.CharField(max_length=60, blank=True)
    area = models.CharField(max_length=120)
    disruption_date = models.CharField(max_length=40)  # YYYY-MM-DD or display text
    time_window = models.CharField(max_length=60)      # e.g., "09:00 - 17:00"
    duration_minutes = models.PositiveIntegerField(default=480)
    affected_locations = models.TextField(blank=True)
    advice_note = models.TextField(blank=True)
    source_pdf_name = models.CharField(max_length=160, blank=True)
    push_sent = models.BooleanField(default=False)
    email_sent = models.BooleanField(default=False)
    created_at = models.DateTimeField(auto_now_add=True)

class KplcPdfUpload(models.Model):
    uploaded_by = models.ForeignKey(User, on_delete=models.SET_NULL, null=True)
    pdf_file = models.FileField(upload_to="kplc_pdfs/")
    original_filename = models.CharField(max_length=160)
    parsed_count = models.PositiveIntegerField(default=0)
    push_notifications_sent = models.PositiveIntegerField(default=0)
    emails_sent = models.PositiveIntegerField(default=0)
    status = models.CharField(max_length=24, default="PROCESSING")  # PROCESSING, COMPLETED, FAILED
    error_message = models.TextField(blank=True)
    created_at = models.DateTimeField(auto_now_add=True)

# Additional farmer node entities synced bidirectionally:
# IncubationBatch, PowerLog, MarketingStory, RepairRequest, ServiceOrder
```

---

## 4. App Config & Dynamic Catalog Endpoints

### `GET /api/v1/config/` (Authenticated)
Returns dynamic commercial rules (no hardcoded values in APK).
```json
{
  "commission_rate_pct": 10,
  "free_listing_limit": 2,
  "paid_listing_fee_ksh": 200,
  "mpesa_paybill": "522533",
  "mpesa_account_prefix": "SV-",
  "support_whatsapp": "+254700000000",
  "support_email": "kuirajohnnjenga@gmail.com",
  "payment_instructions": "Pay to VoltGo M-Pesa Paybill before delivery release. VoltGo holds payment, deducts commission, and releases balance to seller after buyer confirms delivery.",
  "broker_terms": "All market transactions are verified and coordinated by VoltGo Systems. Direct seller contacts remain hidden.",
  "updated_at": "2026-12-27T08:00:00Z"
}
```

### `PUT /api/v1/admin/config/` (Admin Only)
Updates singleton `AppConfig` and mirrors to Firestore `appConfig/global`.

### `GET /api/v1/catalog/?category=SPARE_PART&active_only=true` (Authenticated)
Returns array of `CatalogItem`:
```json
[
  {
    "id": "part_xm18",
    "category": "SPARE_PART",
    "name": "XM-18 Digital Controller",
    "sw_name": "Controller ya Kidijitali (XM-18)",
    "description": "Auto temp & humidity control board with sensors.",
    "unit_label": "unit",
    "price_ksh": 3500,
    "stock_qty": 14,
    "is_active": true,
    "is_poultry": true,
    "is_backup_power": false,
    "image_url": null,
    "updated_at": "2026-12-27T08:00:00Z"
  }
]
```

### `POST /api/v1/admin/catalog/` (Admin Only)
Creates a new spare part, egg breed, or technician service.

### `PUT /api/v1/admin/catalog/{item_id}/` (Admin Only)
Updates price, stock, description, active toggle, etc.

### `DELETE /api/v1/admin/catalog/{item_id}/` (Admin Only)
Deletes (or soft-deactivates) a catalog item.

---

## 5. Brokered Marketplace Endpoints (10% Commission & PII Protection)

### `GET /api/v1/market/listings/` (Authenticated)
**Public serializer MUST omit `seller`, `private_seller_name`, `private_seller_phone`, `private_seller_email`.**
```json
[
  {
    "id": "m_a1b2c3d4e5f6",
    "title": "Kenbro Day-Old Chicks (Vaccinated)",
    "category": "CHICKS",
    "price_ksh": 130,
    "unit": "chick",
    "county": "Nakuru",
    "description": "Strong healthy chicks ready for collection via VoltGo.",
    "photo_url": "https://api.voltgosystems.co.ke/media/market/m_a1b2c3d4.jpg",
    "status": "ACTIVE",
    "is_verified_by_sv": true,
    "sv_display_label": "VoltGo Verified Seller",
    "view_count": 42,
    "is_free_quota_slot": true,
    "seller_has_private_contact": true,
    "is_mine": false,
    "created_at": "2026-12-27T07:15:00Z"
  }
]
```

### `POST /api/v1/market/listings/` (Authenticated)
Checks seller's existing count against `AppConfig.free_listing_limit`:
- If `seller_listing_count < free_listing_limit`: sets `is_free_quota_slot = true`.
- Else: requires `listing_fee_ref` (M-Pesa transaction code for `paid_listing_fee_ksh`) and leaves `status = "PENDING_VERIFICATION"` until Admin confirms payment.

Request JSON:
```json
{
  "id": "m_f9e8d7c6b5a4",
  "title": "Kuroiler Fertile Eggs",
  "category": "EGGS",
  "price_ksh": 40,
  "unit": "egg",
  "county": "Kiambu",
  "description": "Fresh eggs stored under 6 days.",
  "listing_fee_ref": "",
  "private_seller_name": "Mary W.",
  "private_seller_phone": "0712345678",
  "private_seller_email": "mary@example.com"
}
```
Response: `201 Created` (strips private fields for non-admins).

### `POST /api/v1/market/listings/{listing_id}/view/` (Authenticated)
Atomically increments `view_count = F('view_count') + 1`.
```json
{ "id": "m_a1b2c3d4e5f6", "view_count": 43 }
```

### `POST /api/v1/market/inquiries/` (Authenticated — "I'm Interested")
Creates brokered buyer inquiry, calculates commission **server-side** using `AppConfig.commission_rate_pct`, triggers **Admin Push (FCM) + Email alert**.
```json
{
  "id": "inq_1234567890",
  "listing_id": "m_a1b2c3d4e5f6",
  "buyer_name": "Peter K.",
  "buyer_phone": "0722000111",
  "buyer_location": "Thika",
  "quantity": 50,
  "notes": "Need delivery this Friday morning."
}
```
Response (`201 Created`):
```json
{
  "id": "inq_1234567890",
  "listing_id": "m_a1b2c3d4e5f6",
  "listing_title": "Kenbro Day-Old Chicks (Vaccinated)",
  "listing_price_ksh": 130,
  "quantity": 50,
  "gross_total_ksh": 6500,
  "commission_rate_pct": 10,
  "commission_ksh": 650,
  "seller_payout_ksh": 5850,
  "status": "NEW",
  "message": "VoltGo team has been notified and will contact you to arrange payment and delivery."
}
```

### `GET /api/v1/admin/market/inquiries/` (Admin Only)
Returns all inquiries **plus** `buyer_phone` AND `seller_private_contact` (`name`, `phone`, `email`) so Admin can connect both parties, arrange M-Pesa payment, hold commission, and confirm delivery.

### `PATCH /api/v1/admin/market/listings/{listing_id}/verify/` (Admin Only)
```json
{ "status": "ACTIVE", "is_verified_by_sv": true }
```

### `PATCH /api/v1/admin/market/inquiries/{inquiry_id}/` (Admin Only)
```json
{ "status": "PAID", "mpesa_receipt": "SJK72X8P91" }
```

---

## 6. M-Pesa Payment Integration (Optional Daraja STK Push)

| Endpoint | Purpose |
|----------|---------|
| `POST /api/v1/payments/mpesa/stk-push/` | Trigger M-Pesa STK Push for subscriptions (`KSh 300`), paid listing fee (`paid_listing_fee_ksh`), or brokered market order (`gross_total_ksh`). |
| `POST /api/v1/payments/mpesa/callback/` | Public webhook verified by IP/signature that confirms `MpesaReceiptNumber`, marks `MarketInquiry.status = "PAID"`, and updates commission ledger. |

---

## 7. Admin KPLC PDF Upload, Parsing & Regional Push/Email Broadcast

### `POST /api/v1/admin/kplc/upload-pdf/` (Admin Only, `multipart/form-data`)
- Field: `file` (`application/pdf`, max 20 MB)
- Field (optional): `source_note` (text)

**Backend Pipeline (Celery task recommended):**
1. Validate MIME type (`application/pdf`) and magic header (`%PDF-`).
2. Extract tables/text with `pdfplumber` or `pypdf`.
3. Parse regional blocks into `KplcNotice` rows (`region`, `county`, `area`, `disruption_date`, `time_window`, `duration_minutes`, `affected_locations`, `advice_note`).
4. Mirror parsed rows to Firestore `kplcNotices/{noticeId}` so Android devices update live via snapshot listener.
5. Query `User` table where `kplc_region__iexact=notice.region` (or county match):
   - Send **Firebase Cloud Messaging (FCM)** push notification containing area, date, and time window.
   - Send **Email** alert via SMTP / SendGrid / SES to users with verified emails.
6. Return upload summary:
```json
{
  "upload_id": 14,
  "filename": "kplc_interruptions_2026_12_27.pdf",
  "status": "COMPLETED",
  "parsed_count": 12,
  "push_notifications_sent": 184,
  "emails_sent": 42,
  "notices": [
    {
      "id": "kplc_8839201",
      "region": "Nairobi",
      "county": "Kiambu",
      "area": "Ruiru / Juja",
      "disruption_date": "2026-12-28",
      "time_window": "09:00 - 17:00",
      "duration_minutes": 480,
      "affected_locations": "Ruiru Town, Kimbo, Mugutha, Juja Farm",
      "advice_note": "Charge backup battery above 90% and prepare warm water bottles 1 hour early.",
      "source_pdf_name": "kplc_interruptions_2026_12_27.pdf"
    }
  ]
}
```

### `GET /api/v1/kplc/notices/?region=Nairobi` (Authenticated)
Returns scheduled disruptions filtered by user region (or all when `?region=` omitted).

### `POST /api/v1/admin/kplc/notices/` (Admin Only)
Allows creating a manual KPLC notice and immediately triggering regional FCM/Email notifications.

---

## 8. Bidirectional Thin-Node Sync Endpoints

### `GET /api/v1/sync/pull/?since=2026-12-01T00:00:00Z` (Authenticated, trailing slash REQUIRED)
Returns all updated data and saved farmer records for the node in one round-trip:
```json
{
  "server_time": "2026-12-27T10:30:00Z",
  "config": { "...": "AppConfig object" },
  "catalog": [ "...CatalogItem objects..." ],
  "market_listings": [ "...PII-stripped MarketListing objects..." ],
  "kplc_notices": [ "...KplcNotice objects..." ],
  "batches": [ "...saved incubation batches..." ],
  "power_logs": [ "...saved power logs..." ],
  "repair_requests": [ "...saved repair requests..." ],
  "service_orders": [ "...saved service log entries..." ],
  "market_inquiries": [ "...saved market inquiries..." ]
}
```

### `POST /api/v1/sync/push/` (Authenticated, trailing slash REQUIRED)
Accepts offline-queued mutations from the Android thin node (**max 500 items per list**, idempotent upsert by permanent unique `id`):
- **Important:** Real purchases go through `POST /api/v1/orders`, NOT `service_orders`.
- **Important:** Market listings go through `POST /api/v1/market/listings/`, NOT `sync/push/`.
```json
{
  "node_id": "node_a1b2c3d4",
  "batches": [],
  "power_logs": [],
  "repair_requests": [],
  "service_orders": [],
  "market_inquiries": []
}
```
Response (**MUST use `rejected_positions` with 0-based integer indices** — Android marks records synced ONLY if absent from `rejected_positions`):
```json
{
  "accepted": {
    "batches": 2,
    "power_logs": 1,
    "repair_requests": 0,
    "service_orders": 0,
    "market_inquiries": 1
  },
  "rejected_positions": {
    "batches": [],
    "power_logs": [],
    "repair_requests": [],
    "service_orders": [],
    "market_inquiries": []
  },
  "server_time": "2026-12-27T10:30:02Z"
}
```

---

## 9. Security & Deployment Checklist

- **HTTPS Only:** Reject plain HTTP in production (`SECURE_SSL_REDIRECT = True`).
- **CORS:** Allow only official web admin dashboard origins.
- **No Seller PII Leakage:** Write automated DRF tests asserting `private_seller_phone`, `private_seller_name`, `private_seller_email`, and `seller_id` never appear in `/api/v1/market/listings/` responses.
- **Server-Side Commission Math:** Never trust client-submitted `commission_ksh` or `seller_payout_ksh`; always compute from `AppConfig.commission_rate_pct` inside `transaction.atomic()`.
- **PDF Safety:** Enforce max size (20 MB), verify `%PDF-` signature, parse in an isolated worker with timeout.
- **Secrets:** Store `FIREBASE_SERVICE_ACCOUNT_JSON`, `MPESA_CONSUMER_KEY`, `MPESA_CONSUMER_SECRET`, `EMAIL_HOST_PASSWORD`, and `VOLTGO_ADMIN_EMAILS` strictly in server environment variables.
- **Build-Time Server URL (No Runtime Override):** Set `SERVER_BASE_URL` **before** building the APK (via `-PSERVER_BASE_URL=https://...` or `SERVER_BASE_URL` environment variable into `BuildConfig.SERVER_BASE_URL`). Runtime URL editing inside the app has been removed.

---

## 10. Django `hatch` Shop App Integration (`~/kilimo`)

The `hatch` Django app exposes the shop inventory, phone/invoice login, VAT invoicing, and payment receipts under `/api/v1/`:

```bash
cd ~/kilimo
unzip -o /mnt/c/Users/user/Downloads/hatch-app.zip -d ~
grep -q 'INSTALLED_APPS += \["hatch"\]' config/settings.py || printf '\nINSTALLED_APPS += ["hatch"]\n' >> config/settings.py
grep -q 'hatch.urls' config/urls.py || printf '\nfrom django.urls import include, path\nurlpatterns.insert(0, path("api/v1/", include("hatch.urls")))\n' >> config/urls.py
source .venv/bin/activate
python manage.py test shop hatch && ./run.sh
```

### 10.1 Endpoints Wired to Android

| Capability | Endpoint (Exact Trailing Slash!) | Auth | Notes |
|------------|----------------------------------|------|-------|
| Request WhatsApp OTP | `POST /api/v1/auth/whatsapp-otp/request` | Public (rate-limited) | NO trailing slash. Sends `phone`, `device_id` (`deviceIdCamel` alias). Returns `challenge_id`, `expires_in_seconds`. |
| Verify WhatsApp OTP | `POST /api/v1/auth/whatsapp-otp/verify` | Public (rate-limited) | NO trailing slash. Blank `display_name`/`county` on existing-user login MUST NOT overwrite saved profile. Returns 30-day session tokens. |
| Session Renewal | `POST /api/v1/auth/token/refresh` | Public | NO trailing slash. Accepts `{ "refreshToken" }` / `{ "refresh" }`. Blocked after 30-day expiry. |
| Poultry + Backup Catalog | `GET /api/v1/products?include_backups=true&is_poultry=true` | `Bearer <accessToken>` | NO trailing slash. **Bare JSON array `[...]`.** Includes `INCUBATOR`, `SPARE_PART`, `DRINKERS_FEEDERS`, `FEEDS`, `POULTRY_EQUIPMENT`, `BACKUP_POWER`, `EGGS`, `TECHNICIAN`. |
| Create Order / Invoice | `POST /api/v1/orders` | `Bearer <accessToken>` | NO trailing slash. Direct to Django Admin → Invoices (no manual WhatsApp sharing). **Upsert idempotently by `client_order_id`.** |
| List Customer Orders | `GET /api/v1/orders` | `Bearer <accessToken>` | NO trailing slash. **Bare JSON array `[...]`.** Polled for Admin confirmations, VAT amounts, and payment messages. |
| Attach Diagnostic Photos | `POST /api/v1/orders/{invoiceNumber}/media` | `Bearer <accessToken>` | **NO trailing slash.** `multipart/form-data` with `machine_photo`, `old_part_photo`, and optional `caption`. |
| Paid Receipt | `GET /api/v1/receipts/{invoiceNumber}` | `Bearer <accessToken>` | NO trailing slash. Returns M-Pesa code or cash code (e.g. `CASH00009`), subtotal, VAT, grand total, and line items. |
| KPLC Regions | `GET /api/v1/kplc/regions` | Public | NO trailing slash. Snake_case `major_towns`, `official_url`, `tracker_url`. |
| KPLC Interruptions | `GET /api/v1/kplc/interruptions?region=&date=&town=` | Public | NO trailing slash. Returns `notices` (or `interruptions`) array. |
| News Feed | `GET /api/v1/news` | Public | NO trailing slash. **Bare JSON array `[...]`.** Nullable `image_url`/`image`. |

### 10.2 Product Categories (`GET /api/v1/products`)

Android accepts normalized codes **or** flexible keyword tags from Django (`hatch` app):
- `INCUBATOR` — new & refurbished incubators and hatchers (supports upgrade from farmer trade-in).
- `SPARE_PART` — thermostats, controllers (XM-18), heaters, sensors, turner motors, fans, trays.
- `DRINKERS_FEEDERS` — poultry drinkers, nipple lines, feeders, troughs.
- `FEEDS` — chick mash, growers mash, layers mash, pellets, concentrates.
- `POULTRY_EQUIPMENT` — brooder heaters, crates, nest boxes, hygrometers, poultry gear.
- `BACKUP_POWER` — solar panels, batteries, inverters, backup controllers, voltage stabilizers, generators.
- `EGGS` — fertilized hatching eggs (Kenbro, Kuroiler, Kienyeji, etc.).
- `TECHNICIAN` — on-site setup, calibration, repair inspection visits.

### 10.3 Order Extensions to Add in `hatch` (`POST /api/v1/orders`)

1. **Catalog Order + Diagnostic Details**
   - `product_id`, `order_type`, `item_name`, `quantity`, `unit_price_ksh`, `phone`, `location`
   - Optional: `machine_invoice`, `machine_model`, `notes`, `has_machine_photo`, `has_old_part_photo`
   - Immediately upload photos via `POST /api/v1/orders/{invoice_number}/media` when attached.

2. **Non-Existing / Custom Part Request (`is_custom_part: true`)**
   - `is_custom_part: true`
   - `custom_part_name` (exact part farmer needs)
   - `custom_part_description` (dimensions, voltage, socket, symptom, machine age)
   - `machine_model` & `machine_invoice`
   - `machine_photo` + `old_part_photo` uploaded to `/api/v1/orders/{invoice_number}/media`
   - Server sets initial status `AWAITING_QUOTE` (or `PENDING`) until Admin confirms stock, price, and VAT.

3. **Old Incubator Trade-In / Upgrade (`is_trade_in: true`)**
   - `is_trade_in: true`, `order_type: "INCUBATOR"`
   - `trade_in_brand_model` (e.g. `"Local 96-Egg Cabinet"`)
   - `trade_in_capacity_eggs` (integer, e.g. `96`)
   - `trade_in_condition` (`EXCELLENT` | `GOOD` | `NEEDS_REPAIR` | `SCRAP`)
   - `trade_in_expected_value_ksh` (farmer's asking/offset value)
   - `item_name` / `notes` describing the desired upgrade machine
   - `machine_photo` uploaded via `/api/v1/orders/{invoice_number}/media`.

### 10.4 Order Confirmation, VAT & Cash Receipt Flow

1. Farmer submits order in Android → Django returns `invoice_number` (e.g. `KPS-00009`).
2. In Django **Admin → Invoices**, staff chooses **Confirm order and request payment**.
3. Django sets `status = "PAYMENT_REQUESTED"`, calculates `subtotal_ksh`, `vat_amount_ksh`, `grand_total_ksh`, and populates `payment_request_msg` (including VAT).
4. Android polls `GET /api/v1/orders` and displays the confirmation banner and VAT breakdown.
5. When paid, staff records the M-Pesa receipt code **or** a unique cash code (e.g. `CASH00009`) in the payment field.
6. Android calls `GET /api/v1/receipts/KPS-00009` and displays the official paid receipt.

> **Instant Push Note:** Polling works out of the box. For real-time push alerts when an invoice is confirmed or a receipt is issued, add Firebase Cloud Messaging (`firebase-admin`) inside the Django confirmation/payment signals.

### 10.5 Required Security Hardening Before Real Customers

1. **Replace sequential invoice passwords with WhatsApp OTP:** Phone + sequential invoice number is guessable even with rate limiting. Add `POST /api/v1/auth/whatsapp-otp/request` and `POST /api/v1/auth/whatsapp-otp/verify` (see `docs/api-contracts.yaml`).
2. **Allow new customers without an invoice:** Provide a guest/OTP registration path so first-time farmers buying drinkers, eggs, solar backups, or incubators can log in and order immediately.
3. **Upload validation:** Enforce max photo size (10 MB), allowed image MIME types (`image/jpeg`, `image/png`, `image/webp`), and authenticated invoice ownership on `/media` and `/receipts/{invoiceNumber}`.

---

## 11. Customer Market Listings Sync, Required Category Indexing & VoltGo Incubators

Both **customers** (selling chicks, fertile eggs, birds, equipment, feed, produce, or used incubators) and **VoltGo Official** (posting new/refurbished incubators) now share the same category-indexed marketplace contract.

### 11.1 Canonical Market Categories (Required on Every Post)

Android **blocks posting** until the user explicitly taps one of these categories, ensuring clean Django database indexing (`db_index=True`):

| Code | English Label | Swahili Label | Typical Unit |
|------|---------------|---------------|--------------|
| `INCUBATOR` | Incubators | Mashine | `unit` |
| `CHICKS` | Chicks | Vifaranga | `chick` |
| `EGGS` | Fertile Eggs | Mayai ya Kutotolea | `tray` |
| `DRINKERS_FEEDERS` | Drinkers & Feeders | Maji & Chakula | `piece` |
| `FEED` | Feeds | Chakula cha Kuku | `bag` |
| `BIRDS` | Birds | Kuku / Ndege | `bird` |
| `EQUIPMENT` | Poultry Gear | Vifaa vya Ufugaji | `piece` |
| `PRODUCE` | Produce | Mazao | `tray` |

```python
class MarketCategory(models.TextChoices):
    INCUBATOR = "INCUBATOR", "Incubators"
    CHICKS = "CHICKS", "Chicks"
    EGGS = "EGGS", "Fertile Eggs"
    DRINKERS_FEEDERS = "DRINKERS_FEEDERS", "Drinkers & Feeders"
    FEED = "FEED", "Feeds"
    BIRDS = "BIRDS", "Birds"
    EQUIPMENT = "EQUIPMENT", "Poultry Gear"
    PRODUCE = "PRODUCE", "Produce"
```

### 11.2 Exposed Sync Endpoints

| Purpose | Method & Path (Trailing Slash REQUIRED) | Auth | Notes |
|---------|-----------------------------------------|------|-------|
| Pull public market listings (Tab 2) or own posts (Tab 3) | `GET /api/v1/market/listings/` | Bearer JWT | **Bare JSON array `[...]`.** Without `?mine=true`, return `ACTIVE` only (NO PII). **With `?mine=true`, MUST return ALL statuses (`PENDING_VERIFICATION`, `ACTIVE`, `REJECTED`, `SOLD`) for that farmer.** |
| Post / upsert customer or VoltGo official listing | `POST /api/v1/market/listings/` | Bearer JWT | Idempotent by client `id`. Saves farmer submissions into `/admin/market/` **Waiting for approval** (`PENDING_VERIFICATION`). Returns structured `400`/`401` JSON errors on failure. |
| Upload listing photo | `POST /api/v1/market/listings/{listingId}/media/` | Bearer JWT | `multipart/form-data` with field `photo`. Returns `{ "id", "photo_url", "message" }` (`photo_url` valid HTTPS, `/media/...`, or `null`). |
| Submit Farmers Market buyer order/inquiry | `POST /api/v1/market/inquiries/` | Bearer JWT | Computes commission server-side; idempotent by `id`. Powers Tab 2 buying & Tab 4 order history. |
| Pull ALL customer listings with seller contact (Admin) | `GET /api/v1/admin/market/listings/` | Admin JWT | **Bare JSON array `[...]`.** Supports `?category=`, `?status=`, `?since=<ISO-8601>`. Includes `seller_id`, `private_seller_*`. |
| Verify / approve / reject listing | `PATCH /api/v1/admin/market/listings/{listingId}/verify/` | Admin JWT | `{ "status": "ACTIVE", "is_verified_by_sv": true }`. |
| Bulk incremental pull | `GET /api/v1/sync/pull/?since=<ISO-8601>` | Bearer JWT | Returns `server_time`, `config`, `catalog`, `market_listings`, `kplc_notices`, `batches`, `power_logs`, `repair_requests`, `service_orders`, `market_inquiries`. |
| Bulk offline queue push | `POST /api/v1/sync/push/` | Bearer JWT | Max 500 per list (`batches`, `power_logs`, `repair_requests`, `service_orders`, `market_inquiries`). Returns `rejected_positions` (0-based indices). Real orders go via `POST /api/v1/orders`; market listings go via `POST /api/v1/market/listings/`. |

### 11.3 Minimal Django DRF Implementation (`hatch/views_market.py`)

```python
from django.utils.dateparse import parse_datetime
from django.db.models import Q
from rest_framework import permissions, status
from rest_framework.decorators import api_view, permission_classes
from rest_framework.response import Response

@api_view(["GET", "POST"])
@permission_classes([permissions.IsAuthenticated])
def market_listings(request):
    if request.method == "GET":
        qs = MarketListing.objects.all().order_by("-updated_at")
        category = request.query_params.get("category")
        if category:
            qs = qs.filter(category=category.strip().upper())
        status_filter = request.query_params.get("status")
        if status_filter:
            qs = qs.filter(status=status_filter.strip().upper())
        since = request.query_params.get("since")
        if since:
            dt = parse_datetime(since)
            if dt:
                qs = qs.filter(updated_at__gt=dt)
        search = request.query_params.get("search")
        if search:
            qs = qs.filter(Q(title__icontains=search) | Q(county__icontains=search) | Q(description__icontains=search))
        mine = request.query_params.get("mine")
        if mine and mine.lower() == "true":
            qs = qs.filter(seller=request.user)
        elif not getattr(request.user, "is_staff", False):
            qs = qs.filter(Q(status__in=["ACTIVE", "SOLD"]) | Q(seller=request.user))
        # Use PublicMarketListingSerializer (NO seller PII, includes is_mine & is_sv_official)
        return Response(PublicMarketListingSerializer(qs, many=True, context={"request": request}).data)

    # POST: idempotent upsert by client-generated `id`
    cat = (request.data.get("category") or "").strip().upper()
    if cat not in MarketCategory.values:
        return Response({"errorCode": "INVALID_CATEGORY", "message": "Select a valid market category."}, status=400)

    is_admin = bool(getattr(request.user, "is_staff", False) or getattr(request.user, "role", "") == "ADMIN")
    is_sv_official = is_admin and bool(request.data.get("is_sv_official", False))
    defaults = {
        "seller": request.user,
        "title": request.data["title"].strip()[:100],
        "category": cat,
        "price_ksh": int(request.data["price_ksh"]),
        "unit": (request.data.get("unit") or "each").strip()[:30],
        "county": (request.data.get("county") or "Kenya").strip()[:60],
        "description": (request.data.get("description") or "").strip()[:500],
        "status": request.data.get("status", "ACTIVE") if is_admin else "PENDING_VERIFICATION",
        "is_verified_by_sv": is_admin,
        "is_sv_official": is_sv_official,
        "sv_display_label": "VoltGo Official" if is_sv_official else "VoltGo Verified Seller",
        "listing_fee_ref": (request.data.get("listing_fee_ref") or "").strip()[:60],
        "private_seller_name": (request.data.get("private_seller_name") or "").strip()[:80],
        "private_seller_phone": (request.data.get("private_seller_phone") or "").strip()[:24],
        "private_seller_email": (request.data.get("private_seller_email") or "").strip()[:120],
    }
    listing, _ = MarketListing.objects.update_or_create(id=request.data["id"], defaults=defaults)
    return Response(PublicMarketListingSerializer(listing, context={"request": request}).data, status=status.HTTP_201_CREATED)
```

### 11.4 How to Pull Customer-Posted Items from Django

#### Option A: Pull all pending items for Admin review (with private seller phone/email)
```bash
curl -H "Authorization: Bearer <ADMIN_JWT>" \
  "https://<your-tunnel-url>/api/v1/admin/market/listings/?status=PENDING_VERIFICATION"
```

#### Option B: Pull only Incubators (customer trade-ins + VoltGo Official units)
```bash
curl -H "Authorization: Bearer <ACCESS_JWT>" \
  "https://<your-tunnel-url>/api/v1/market/listings/?category=INCUBATOR"
```

#### Option C: Incremental polling using `?since=` cursor (recommended for cron / background sync)
1. Store the `server_time` returned from your last pull (e.g. `2026-12-28T06:00:00Z`).
2. Next run, pass it back as `?since=`:
```bash
curl -H "Authorization: Bearer <ADMIN_JWT>" \
  "https://<your-tunnel-url>/api/v1/admin/market/listings/?since=2026-12-28T06:00:00Z"
```
3. Or use the combined sync endpoint to pull config + catalog + market listings + KPLC notices together:
```bash
curl -H "Authorization: Bearer <ACCESS_JWT>" \
  "https://<your-tunnel-url>/api/v1/sync/pull/?since=2026-12-28T06:00:00Z"
```

#### Option D: Python / Django management command to pull & mirror from Firebase Firestore into Django
If a customer posted while Django was offline (so the listing landed in Firestore `marketListings/{id}` first), run this scheduled management command on Django with `firebase-admin`:
```python
from google.cloud import firestore

db = firestore.Client(database="ai-studio-android-3a953259-96e6-4b29-93cc-9527a6124513")
for doc in db.collection("marketListings").stream():
    data = doc.to_dict()
    priv_doc = db.collection("marketListingPrivate").document(doc.id).get()
    priv = priv_doc.to_dict() if priv_doc.exists else {}
    MarketListing.objects.update_or_create(
        id=doc.id,
        defaults={
            "title": data["title"],
            "category": data["category"],  # Guaranteed canonical: INCUBATOR, CHICKS, EGGS, ...
            "price_ksh": int(data["priceKsh"]),
            "unit": data.get("unit", "each"),
            "county": data.get("county", ""),
            "description": data.get("description", ""),
            "status": data.get("status", "PENDING_VERIFICATION"),
            "is_verified_by_sv": bool(data.get("isVerifiedBySv", False)),
            "is_sv_official": data.get("svDisplayLabel") in ("VoltGo Official", "SynoVolt Official"),
            "sv_display_label": data.get("svDisplayLabel", "VoltGo Verified Seller"),
            "private_seller_name": priv.get("sellerName", ""),
            "private_seller_phone": priv.get("sellerPhone", ""),
            "private_seller_email": priv.get("sellerEmail", ""),
        },
    )
```

> **URL Mounting Reminder:** Add these paths inside `hatch/urls.py` (which is already mounted under `api/v1/`):
> ```python
> path("market/listings/", market_listings),
> path("market/listings/<str:listing_id>/media/", upload_market_listing_media),
> path("market/listings/<str:listing_id>/view/", increment_market_listing_view),
> path("admin/market/listings/", admin_market_listings),
> path("admin/market/listings/<str:listing_id>/verify/", verify_market_listing),
> ```

---

## 12. 4-Tab Market UI Mapping & Live Wiring Smoke Tests

### A. 4-Tab Market UI Mapping

| Market Tab | Data Source | Ordering / Action |
|---|---|---|
| **Tab 1: Incubators & Spares** | `GET /api/v1/products?include_backups=true&is_poultry=true` (local Room cache replaced on open & pull-to-refresh) | In-place **Order** sheet → `POST /api/v1/orders` directly to Django Admin → Invoices (no manual WhatsApp share). Supports `INCUBATOR`, `SPARE_PART`, `DRINKERS_FEEDERS`, `FEEDS`, `POULTRY_EQUIPMENT`, `BACKUP_POWER`, `EGGS`, `TECHNICIAN`. |
| **Tab 2: Farmers Market** | `GET /api/v1/market/listings/` (only `ACTIVE`, PII-stripped) | In-place **Buy / I'm Interested** sheet → `POST /api/v1/market/inquiries/`. |
| **Tab 3: My Postings** | `GET /api/v1/market/listings/?mine=true` (MUST include `PENDING_VERIFICATION`, `ACTIVE`, `REJECTED`, `SOLD`) | Shows live Django verification status; unsent offline posts show `OFFLINE • NOT ON DJANGO` + **Retry Upload**. |
| **Tab 4: My Orders** | `GET /api/v1/orders` + Farmers Market inquiries | Shows Admin status, VAT breakdown, **Receipt** button (`GET /api/v1/receipts/{invoiceNumber}`), and `OFFLINE • NOT ON DJANGO` + **Retry Upload** for unsent orders. |

*Note:* Keep `is_active: true`, valid `price_ksh`, `unit_label`, `stock_qty`, `is_poultry: true` (or `is_backup_power: true`), and a valid HTTPS/relative `/media/...` URL or `null` for `image_url` (never literal `"null"`).

### B. Copy-Paste `curl` Smoke Tests for Django Wiring
Default build-time test URL: `https://keeping-mayor-demanding-malpractice.trycloudflare.com`

```bash
BASE="https://keeping-mayor-demanding-malpractice.trycloudflare.com"

# 1a. Request WhatsApp OTP (NO trailing slash)
curl -sS -X POST "$BASE/api/v1/auth/whatsapp-otp/request" \
  -H "Content-Type: application/json" \
  -d '{"phone":"+254712345678","device_id":"smoke_node_01"}'

# 1b. Verify WhatsApp OTP & capture access token (NO trailing slash)
# Existing user login sends blank display_name/county (server MUST preserve existing values!)
TOKEN=$(curl -sS -X POST "$BASE/api/v1/auth/whatsapp-otp/verify" \
  -H "Content-Type: application/json" \
  -d '{"challenge_id":"<CHALLENGE_ID>","code":"<OTP_CODE>","phone":"+254712345678","device_id":"smoke_node_01","display_name":"","county":""}' \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['accessToken'])")

# 2. Web Store Products — MUST return bare JSON array [...] (NO trailing slash)
curl -sS "$BASE/api/v1/products?include_backups=true&is_poultry=true" -H "Authorization: Bearer $TOKEN" | head -c 500

# 3. Public Market Listings (Tab 2) & Farmer's Own Postings (Tab 3) — trailing slash REQUIRED
curl -sS "$BASE/api/v1/market/listings/" -H "Authorization: Bearer $TOKEN" | head -c 500
curl -sS "$BASE/api/v1/market/listings/?mine=true" -H "Authorization: Bearer $TOKEN" | head -c 500

# 4. Create Market Listing (category REQUIRED; lands in /admin/market/ Waiting for approval)
curl -sS -X POST "$BASE/api/v1/market/listings/" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"id":"m_smoke001","title":"5L Poultry Drinker","category":"DRINKERS_FEEDERS","price_ksh":450,"unit":"piece","county":"Nakuru","description":"New heavy-duty drinker","status":"PENDING_VERIFICATION","is_sv_official":false,"sv_display_label":"Farmer Submission","is_free_quota_slot":true,"listing_fee_ref":"","private_seller_name":"Test Farmer","private_seller_phone":"0712345678","private_seller_email":""}'

# 5. Farmers Market Buyer Inquiry (Tab 2) — trailing slash REQUIRED
curl -sS -X POST "$BASE/api/v1/market/inquiries/" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"id":"inq_smoke001","listing_id":"<ACTIVE_LISTING_ID>","buyer_name":"Peter K.","buyer_phone":"0722000111","buyer_location":"Thika","quantity":2,"notes":"Smoke test inquiry"}'

# 6. Customer Shop Orders — MUST return bare JSON array [...] (NO trailing slash)
curl -sS "$BASE/api/v1/orders" -H "Authorization: Bearer $TOKEN" | head -c 500

# 7. Create Direct Order (idempotent by client_order_id; NO trailing slash)
curl -sS -X POST "$BASE/api/v1/orders" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"client_order_id":"ord_smoke001","order_type":"DRINKERS_FEEDERS","item_name":"5L Poultry Drinker","quantity":2,"unit_price_ksh":450,"phone":"0712345678","location":"Nakuru","has_machine_photo":false,"has_old_part_photo":false}'

# 8. Upload Order Diagnostic Photos (NOTE: NO trailing slash!)
curl -sS -X POST "$BASE/api/v1/orders/KPS-00009/media" \
  -H "Authorization: Bearer $TOKEN" \
  -F "machine_photo=@machine.jpg" \
  -F "old_part_photo=@old_part.jpg"

# 9. Fetch Paid Receipt (NO trailing slash)
curl -sS "$BASE/api/v1/receipts/KPS-00009" -H "Authorization: Bearer $TOKEN"

# 10. KPLC Outages & News Feed (NO trailing slash)
curl -sS "$BASE/api/v1/kplc/regions" | head -c 400
curl -sS "$BASE/api/v1/news" | head -c 400

# 11. Sync Push check (trailing slash REQUIRED; verify rejected_positions key)
curl -sS -X POST "$BASE/api/v1/sync/push/" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"node_id":"smoke_node_01","batches":[],"power_logs":[],"repair_requests":[],"service_orders":[],"market_inquiries":[]}'
```

### C. In-App Live Wiring Status
The server base URL is fixed at build time via `BuildConfig.SERVER_BASE_URL` (no runtime URL editing UI). Open **Service → Orders** or **Market** (pull to refresh on any tab) to verify live responses from `/api/v1/products`, `/api/v1/market/listings/`, `/api/v1/market/listings/?mine=true`, `/api/v1/orders`, `/api/v1/news`, and `/api/v1/kplc/interruptions`.




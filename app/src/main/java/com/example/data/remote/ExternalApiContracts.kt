package com.example.data.remote

/**
 * External Server API Contracts (pure Kotlin DTOs matching `/docs/api-contracts.yaml`
 * and `/DJANGO_BACKEND_API_CONTRACT.md`).
 *
 * Covers:
 * 1) Daily KPLC Planned Power Interruption Polling
 * 2) Customer Authentication (Phone + Invoice, WhatsApp OTP hardening, Passkeys, Token Refresh)
 * 3) Django `hatch` Shop: Products (poultry, incubators, equipment, power/solar backups),
 *    Orders (catalog + diagnostic photos, custom unlisted parts, incubator trade-in/upgrade),
 *    Media Uploads (machine_photo + old_part_photo), and Paid Receipts (M-Pesa / CASH00009).
 */

// --- 1. KPLC Scheduled Interruption Polling Contracts ---

data class KplcRegionsResponse(
    val updatedAtIso: String,
    val regions: List<KplcRegionDto>,
)

data class KplcRegionDto(
    val id: String,              // e.g. "central_rift", "nairobi", "mt_kenya"
    val name: String,            // e.g. "Central Rift"
    val counties: List<String>,  // e.g. ["Nakuru", "Kericho", "Bomet"]
    val majorTowns: List<String>,
)

data class KplcInterruptionsResponse(
    val regionId: String,
    val regionName: String,
    val date: String,            // ISO YYYY-MM-DD
    val sourcePdfUrl: String,    // Official KPLC PDF link parsed by server
    val fetchedAtIso: String,
    val notices: List<KplcInterruptionNoticeDto>,
)

data class KplcInterruptionNoticeDto(
    val noticeId: String,
    val regionId: String,
    val county: String,
    val area: String,
    val affectedLocations: List<String>,
    val startTimeIso: String,    // e.g. "2026-12-27T09:00:00+03:00"
    val endTimeIso: String,      // e.g. "2026-12-27T17:00:00+03:00"
    val durationMinutes: Int,
    val summary: String,
    val adviceNote: String,
)

// --- 2. Alternate Login, WhatsApp OTP & Passkey Contracts ---

data class PhoneInvoiceLoginRequest(
    val whatsappPhone: String,   // E.164 or Kenyan 07XXXXXXXX
    val invoiceOrPasscode: String,
    val deviceId: String,
)

data class PhoneInvoiceLoginResponse(
    val farmerId: String,
    val displayName: String,
    val planType: String,        // "FREE_OWNER" | "MONTHLY_300"
    val planStatus: String,      // "ACTIVE" | "PENDING_PAYMENT" | "EXPIRED"
    val verifiedInvoice: String?,
    val accessToken: String,     // Short-lived JWT (e.g. 1 hour)
    val refreshToken: String,    // Rotated refresh token
    val firebaseCustomToken: String?, // Optional: pass to FirebaseAuth.signInWithCustomToken
    val expiresInSeconds: Long,
)

data class WhatsappOtpRequest(
    val phone: String,
    val deviceId: String,
)

data class WhatsappOtpVerifyRequest(
    val challengeId: String,
    val code: String,
    val displayName: String? = null,
    val deviceId: String,
)

data class PasskeyChallengeRequest(
    val whatsappPhone: String,
    val deviceId: String,
)

data class PasskeyChallengeResponse(
    val challengeId: String,
    val challengeBase64Url: String,
    val rpId: String,
    val timeoutMs: Long,
)

data class PasskeyVerifyRequest(
    val challengeId: String,
    val credentialIdBase64Url: String,
    val authenticatorDataBase64Url: String,
    val clientDataJsonBase64Url: String,
    val signatureBase64Url: String,
)

data class TokenRefreshRequest(
    val refreshToken: String,
    val deviceId: String,
)

// --- 3. Django `hatch` Shop Contracts (Products, Orders, Trade-In, Receipts) ---

data class HatchProductContract(
    val id: String,
    val category: String,        // SPARE_PART, INCUBATOR, POULTRY_EQUIPMENT, BACKUP_POWER, EGGS, TECHNICIAN
    val name: String,
    val swName: String = "",
    val description: String = "",
    val unitLabel: String = "unit",
    val priceKsh: Int = 0,
    val stockQty: Int = 0,
    val isBackupPower: Boolean = false,
    val imageUrl: String = "",
)

data class HatchOrderContract(
    val invoiceNumber: String,   // e.g. KPS-00009
    val orderType: String,       // SPARE_PART, INCUBATOR, POULTRY_EQUIPMENT, BACKUP_POWER, EGGS, TECHNICIAN
    val itemName: String,
    val quantity: Int,
    val subtotalKsh: Int,
    val vatAmountKsh: Int,
    val grandTotalKsh: Int,
    val status: String,          // PENDING, AWAITING_QUOTE, CONFIRMED, PAYMENT_REQUESTED, PAID, DELIVERED
    val paymentRequestMsg: String = "",
    val paymentRef: String = "",
    val isCustomPart: Boolean = false,
    val customPartDescription: String = "",
    val isTradeIn: Boolean = false,
    val tradeInBrandModel: String = "",
    val tradeInCapacityEggs: Int = 0,
    val tradeInCondition: String = "",
    val tradeInExpectedValueKsh: Int = 0,
    val machineModel: String = "",
    val machinePhotoUrl: String = "",
    val oldPartPhotoUrl: String = "",
)

data class HatchReceiptContract(
    val invoiceNumber: String,
    val receiptNumber: String = "",
    val paymentMethod: String = "MPESA",
    val paymentRef: String = "", // M-Pesa code or e.g. CASH00009
    val subtotalKsh: Int = 0,
    val vatAmountKsh: Int = 0,
    val grandTotalKsh: Int = 0,
    val paidAtIso: String = "",
    val status: String = "PAID",
)

// --- 4. Brokered Market Listings Sync Contracts (Customers + VoltGo Official Incubators) ---

data class MarketListingContract(
    val id: String,
    val title: String,
    val category: String,        // Required: INCUBATOR, CHICKS, EGGS, BIRDS, EQUIPMENT, FEED, PRODUCE
    val priceKsh: Int,
    val unit: String = "each",
    val county: String = "",
    val description: String = "",
    val photoUrl: String = "",
    val status: String = "PENDING_VERIFICATION", // PENDING_VERIFICATION, ACTIVE, REJECTED, SOLD
    val isVerifiedBySv: Boolean = false,
    val isSvOfficial: Boolean = false,
    val svDisplayLabel: String = "VoltGo Verified Seller",
    val viewCount: Int = 0,
    val isFreeQuotaSlot: Boolean = true,
    val listingFeeRef: String = "",
    val sellerHasPrivateContact: Boolean = false,
    val isMine: Boolean = false,
    val createdAtIso: String = "",
    val updatedAtIso: String = "",
)

data class AdminMarketListingContract(
    val id: String,
    val sellerId: String = "",
    val title: String,
    val category: String,        // INCUBATOR, CHICKS, EGGS, BIRDS, EQUIPMENT, FEED, PRODUCE
    val priceKsh: Int,
    val unit: String = "each",
    val county: String = "",
    val description: String = "",
    val photoUrl: String = "",
    val status: String = "PENDING_VERIFICATION",
    val isVerifiedBySv: Boolean = false,
    val isSvOfficial: Boolean = false,
    val isFreeQuotaSlot: Boolean = true,
    val listingFeeRef: String = "",
    val viewCount: Int = 0,
    val privateSellerName: String = "",
    val privateSellerPhone: String = "",
    val privateSellerEmail: String = "",
    val createdAtIso: String = "",
    val updatedAtIso: String = "",
)

data class ApiErrorResponse(
    val errorCode: String,       // "INVALID_CREDENTIALS", "INVOICE_NOT_FOUND", "RATE_LIMITED", "REGION_NOT_FOUND"
    val message: String,
    val retryAfterSeconds: Int? = null,
)

/**
 * Pure Kotlin contract matching docs/api-contracts.yaml.
 * Concrete Retrofit implementation for Django lives in `DjangoApiService.kt`.
 */
interface HatchPulseExternalApi {
    /** GET /api/v1/kplc/regions */
    suspend fun getKplcRegions(): KplcRegionsResponse

    /** GET /api/v1/kplc/interruptions?region={regionId}&date={dateIso}&town={townFilter} */
    suspend fun getKplcInterruptions(
        regionId: String,
        dateIso: String,
        townFilter: String? = null,
    ): KplcInterruptionsResponse

    /** POST /api/v1/auth/phone-login */
    suspend fun loginWithPhoneAndInvoice(
        body: PhoneInvoiceLoginRequest,
    ): PhoneInvoiceLoginResponse

    /** POST /api/v1/auth/passkey/challenge */
    suspend fun requestPasskeyChallenge(
        body: PasskeyChallengeRequest,
    ): PasskeyChallengeResponse

    /** POST /api/v1/auth/passkey/verify */
    suspend fun verifyPasskey(
        body: PasskeyVerifyRequest,
    ): PhoneInvoiceLoginResponse

    /** POST /api/v1/auth/token/refresh */
    suspend fun refreshToken(
        body: TokenRefreshRequest,
        deviceId: String,
    ): PhoneInvoiceLoginResponse

    /** GET /api/v1/products */
    suspend fun getProducts(
        category: String? = null,
        search: String? = null,
        includeBackups: Boolean = true,
    ): List<HatchProductContract>

    /** GET /api/v1/orders */
    suspend fun getOrders(): List<HatchOrderContract>

    /** POST /api/v1/orders */
    suspend fun createOrder(body: HatchOrderContract): HatchOrderContract

    /** GET /api/v1/receipts/{invoiceNumber} */
    suspend fun getReceipt(invoiceNumber: String): HatchReceiptContract

    /** GET /api/v1/market/listings/?category=&status=&since=&search=&mine= */
    suspend fun getMarketListings(
        category: String? = null,
        status: String? = null,
        sinceIso: String? = null,
        search: String? = null,
        mineOnly: Boolean? = null,
    ): List<MarketListingContract>

    /** POST /api/v1/market/listings/ */
    suspend fun postMarketListing(body: MarketListingContract): MarketListingContract

    /** GET /api/v1/admin/market/listings/?category=&status=&since= (Admin-only, includes seller PII) */
    suspend fun getAdminMarketListings(
        category: String? = null,
        status: String? = null,
        sinceIso: String? = null,
    ): List<AdminMarketListingContract>
}

object ExternalApiConfig {
    val DEFAULT_BASE_URL: String = com.example.BuildConfig.SERVER_BASE_URL
    const val ENDPOINT_PRODUCTS = "GET /api/v1/products"
    const val ENDPOINT_ORDERS = "GET|POST /api/v1/orders"
    const val ENDPOINT_ORDER_MEDIA = "POST /api/v1/orders/{invoiceNumber}/media"
    const val ENDPOINT_RECEIPT = "GET /api/v1/receipts/{invoiceNumber}"
    const val ENDPOINT_MARKET_LISTINGS = "GET|POST /api/v1/market/listings/"
    const val ENDPOINT_MARKET_LISTING_MEDIA = "POST /api/v1/market/listings/{listingId}/media/"
    const val ENDPOINT_MARKET_LISTING_VIEW = "POST /api/v1/market/listings/{listingId}/view/"
    const val ENDPOINT_ADMIN_MARKET_LISTINGS = "GET /api/v1/admin/market/listings/"
    const val ENDPOINT_SYNC_PULL = "GET /api/v1/sync/pull/?since={iso}"
    const val ENDPOINT_SYNC_PUSH = "POST /api/v1/sync/push/"
    const val ENDPOINT_KPLC_REGIONS = "GET /api/v1/kplc/regions"
    const val ENDPOINT_KPLC_INTERRUPTIONS = "GET /api/v1/kplc/interruptions?region={id}&date={YYYY-MM-DD}"
    const val ENDPOINT_NEWS = "GET /api/v1/news"
    const val ENDPOINT_WHATSAPP_OTP_REQUEST = "POST /api/v1/auth/whatsapp-otp/request"
    const val ENDPOINT_WHATSAPP_OTP_VERIFY = "POST /api/v1/auth/whatsapp-otp/verify"
    const val ENDPOINT_TOKEN_REFRESH = "POST /api/v1/auth/token/refresh"
    const val OPENAPI_SPEC_PATH = "docs/api-contracts.yaml"
    const val DOCS_PATH = "DJANGO_BACKEND_API_CONTRACT.md"
}

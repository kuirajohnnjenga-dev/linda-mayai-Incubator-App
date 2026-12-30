package com.example.data.remote

import com.squareup.moshi.Json
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

// --- DTOs matching DJANGO_BACKEND_API_CONTRACT.md & Django `hatch` app ---

data class DjangoAppConfigDto(
    @Json(name = "commission_rate_pct") val commissionRatePct: Int = 10,
    @Json(name = "free_listing_limit") val freeListingLimit: Int = 2,
    @Json(name = "paid_listing_fee_ksh") val paidListingFeeKsh: Int = 0,
    @Json(name = "mpesa_paybill") val mpesaPaybill: String = "",
    @Json(name = "mpesa_account_prefix") val mpesaAccountPrefix: String = "SV-",
    @Json(name = "support_whatsapp") val supportWhatsapp: String = "",
    @Json(name = "support_email") val supportEmail: String = "",
    @Json(name = "payment_instructions") val paymentInstructions: String = "",
    @Json(name = "broker_terms") val brokerTerms: String = "",
    @Json(name = "updated_at") val updatedAt: String = "",
)

data class DjangoCatalogItemDto(
    val id: String? = null,
    val code: String? = null,
    val category: String? = null,
    val name: String? = null,
    @Json(name = "sw_name") val swName: String? = null,
    val description: String? = null,
    @Json(name = "unit_label") val unitLabel: String? = null,
    @Json(name = "price_ksh") val priceKsh: Int? = null,
    val price: Double? = null,
    @Json(name = "stock_qty") val stockQty: Int? = null,
    @Json(name = "is_active") val isActive: Boolean? = true,
    @Json(name = "is_backup_power") val isBackupPower: Boolean? = false,
    @Json(name = "is_poultry") val isPoultry: Boolean? = null,
    @Json(name = "image_url") val imageUrl: String? = null,
    val image: String? = null,
    @Json(name = "photo_url") val photoUrl: String? = null,
    val photo: String? = null,
    @Json(name = "thumbnail_url") val thumbnailUrl: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
) {
    fun effectiveId(): String = id?.takeIf { it.isNotBlank() } ?: code?.takeIf { it.isNotBlank() } ?: ""
    fun effectiveImageUrl(): String =
        listOf(imageUrl, photoUrl, image, photo, thumbnailUrl)
            .firstOrNull { !it.isNullOrBlank() && !it.equals("null", ignoreCase = true) }
            .orEmpty()
    fun effectivePriceKsh(): Int = priceKsh ?: price?.toInt() ?: 0
}

// --- Django `hatch` Shop DTOs ---

data class DjangoPhoneLoginRequest(
    val phone: String,
    @Json(name = "invoice_number") val invoiceNumber: String,
    val whatsappPhone: String = phone,
    val invoiceOrPasscode: String = invoiceNumber,
    val deviceId: String = "android",
)

data class DjangoPhoneLoginResponse(
    val accessToken: String = "",
    val refreshToken: String = "",
    val access: String = "",
    val refresh: String = "",
    val farmerId: String = "",
    val displayName: String = "",
    @Json(name = "customer_name") val customerName: String = "",
    val phone: String = "",
    val verifiedInvoice: String? = null,
    @Json(name = "expires_in_seconds") val expiresInSeconds: Long = 0L,
    @Json(name = "expires_at") val expiresAt: String = "",
) {
    fun effectiveAccessToken(): String = accessToken.ifBlank { access }
    fun effectiveRefreshToken(): String = refreshToken.ifBlank { refresh }
    fun effectiveDisplayName(): String = customerName.ifBlank { displayName }
    fun effectiveExpiresAtMs(): Long {
        if (expiresAt.isBlank()) return 0L
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss",
        )
        for (p in patterns) {
            runCatching {
                val sdf = java.text.SimpleDateFormat(p, java.util.Locale.US)
                if (p.endsWith("'Z'") || !p.contains('X')) {
                    sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                }
                return sdf.parse(expiresAt)?.time ?: 0L
            }
        }
        return 0L
    }
}

data class DjangoTokenRefreshRequest(
    val refreshToken: String,
    val refresh: String = refreshToken,
    val deviceId: String = "android",
)

data class DjangoWhatsappOtpRequestDto(
    val phone: String,
    @Json(name = "device_id") val deviceId: String = "android",
    val deviceIdCamel: String = deviceId,
)

data class DjangoWhatsappOtpRequestResponseDto(
    @Json(name = "challenge_id") val challengeIdSnake: String = "",
    val challengeId: String = "",
    val message: String = "",
    @Json(name = "expires_in_seconds") val expiresInSecondsSnake: Int = 0,
    val expiresInSeconds: Int = 300,
    val detail: String = "",
) {
    fun effectiveChallengeId(): String = challengeIdSnake.ifBlank { challengeId }
    fun effectiveMessage(): String = message.ifBlank { detail }
    fun effectiveExpiry(): Int = if (expiresInSecondsSnake > 0) expiresInSecondsSnake else expiresInSeconds
}

data class DjangoWhatsappOtpVerifyRequestDto(
    @Json(name = "challenge_id") val challengeId: String,
    val code: String,
    val phone: String = "",
    @Json(name = "device_id") val deviceId: String = "android",
    @Json(name = "display_name") val displayName: String = "",
    val county: String = "",
    @Json(name = "farm_name") val farmName: String = "",
)

data class DjangoKplcRegionItemDto(
    val id: String = "",
    val name: String = "",
    val counties: List<String> = emptyList(),
    @Json(name = "major_towns") val majorTowns: String = "",
    @Json(name = "official_url") val officialUrl: String = "",
    @Json(name = "tracker_url") val trackerUrl: String = "",
)

data class DjangoKplcRegionsResponseDto(
    val regions: List<DjangoKplcRegionItemDto> = emptyList(),
)

data class DjangoKplcInterruptionNoticeDto(
    val id: String = "",
    val region: String = "",
    val county: String = "",
    val area: String = "",
    @Json(name = "disruption_date") val disruptionDate: String = "",
    val date: String = "",
    @Json(name = "time_window") val timeWindow: String = "",
    @Json(name = "start_time") val startTime: String = "",
    @Json(name = "end_time") val endTime: String = "",
    @Json(name = "duration_minutes") val durationMinutes: Int = 480,
    @Json(name = "affected_locations") val affectedLocations: String = "",
    @Json(name = "affected_areas") val affectedAreas: List<String> = emptyList(),
    @Json(name = "advice_note") val adviceNote: String = "",
    @Json(name = "source_pdf_name") val sourcePdfName: String = "",
) {
    fun effectiveDate(): String = disruptionDate.ifBlank { date }
    fun effectiveWindow(): String = timeWindow.ifBlank {
        if (startTime.isNotBlank() || endTime.isNotBlank()) "$startTime - $endTime".trim(' ', '-') else "Scheduled"
    }
    fun effectiveAffected(): String = affectedLocations.ifBlank { affectedAreas.joinToString(", ") }
}

data class DjangoKplcInterruptionsResponseDto(
    val region: String = "",
    val date: String = "",
    val notices: List<DjangoKplcInterruptionNoticeDto> = emptyList(),
    val interruptions: List<DjangoKplcInterruptionNoticeDto> = emptyList(),
    @Json(name = "source_pdf_url") val sourcePdfUrl: String? = null,
) {
    fun effectiveNotices(): List<DjangoKplcInterruptionNoticeDto> = notices.ifEmpty { interruptions }
}

data class DjangoNewsItemDto(
    val id: String? = null,
    val title: String? = null,
    val summary: String? = null,
    val body: String? = null,
    val content: String? = null,
    val category: String? = null,
    @Json(name = "image_url") val imageUrl: String? = null,
    val image: String? = null,
    val url: String? = null,
    @Json(name = "link_url") val linkUrl: String? = null,
    @Json(name = "published_at") val publishedAt: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
) {
    fun effectiveBody(): String = summary.orEmpty().ifBlank { body.orEmpty().ifBlank { content.orEmpty() } }
    fun effectiveDate(): String = publishedAt.orEmpty().ifBlank { createdAt.orEmpty() }
    fun effectiveUrl(): String = url.orEmpty().ifBlank { linkUrl.orEmpty() }
    fun effectiveImageUrl(): String = imageUrl?.takeIf { it.isNotBlank() && !it.equals("null", true) }
        ?: image?.takeIf { it.isNotBlank() && !it.equals("null", true) }.orEmpty()
}

data class DjangoCreateHatchOrderRequest(
    @Json(name = "client_order_id") val clientOrderId: String,
    @Json(name = "product_id") val productId: String? = null,
    @Json(name = "order_type") val orderType: String,
    @Json(name = "item_name") val itemName: String,
    val quantity: Int,
    @Json(name = "unit_price_ksh") val unitPriceKsh: Int,
    val phone: String,
    val location: String,
    @Json(name = "machine_invoice") val machineInvoice: String = "",
    @Json(name = "machine_model") val machineModel: String = "",
    val notes: String = "",
    @Json(name = "is_custom_part") val isCustomPart: Boolean = false,
    @Json(name = "custom_part_name") val customPartName: String = "",
    @Json(name = "custom_part_description") val customPartDescription: String = "",
    @Json(name = "is_trade_in") val isTradeIn: Boolean = false,
    @Json(name = "trade_in_brand_model") val tradeInBrandModel: String = "",
    @Json(name = "trade_in_capacity_eggs") val tradeInCapacityEggs: Int = 0,
    @Json(name = "trade_in_condition") val tradeInCondition: String = "",
    @Json(name = "trade_in_expected_value_ksh") val tradeInExpectedValueKsh: Int = 0,
    @Json(name = "has_machine_photo") val hasMachinePhoto: Boolean = false,
    @Json(name = "has_old_part_photo") val hasOldPartPhoto: Boolean = false,
)

data class DjangoHatchOrderDto(
    val id: String? = null,
    @Json(name = "client_order_id") val clientOrderId: String? = null,
    @Json(name = "invoice_number") val invoiceNumber: String? = null,
    @Json(name = "order_type") val orderType: String? = null,
    @Json(name = "item_name") val itemName: String? = null,
    val quantity: Int? = 1,
    @Json(name = "unit_price_ksh") val unitPriceKsh: Int? = 0,
    @Json(name = "subtotal_ksh") val subtotalKsh: Int? = 0,
    @Json(name = "vat_amount_ksh") val vatAmountKsh: Int? = 0,
    @Json(name = "grand_total_ksh") val grandTotalKsh: Int? = 0,
    val status: String? = "PENDING",
    @Json(name = "payment_request_msg") val paymentRequestMsg: String? = null,
    @Json(name = "payment_ref") val paymentRef: String? = null,
    @Json(name = "machine_model") val machineModel: String? = null,
    @Json(name = "machine_photo_url") val machinePhotoUrl: String? = null,
    @Json(name = "old_part_photo_url") val oldPartPhotoUrl: String? = null,
    @Json(name = "is_custom_part") val isCustomPart: Boolean? = false,
    @Json(name = "custom_part_description") val customPartDescription: String? = null,
    @Json(name = "is_trade_in") val isTradeIn: Boolean? = false,
    @Json(name = "trade_in_brand_model") val tradeInBrandModel: String? = null,
    @Json(name = "trade_in_capacity_eggs") val tradeInCapacityEggs: Int? = 0,
    @Json(name = "trade_in_condition") val tradeInCondition: String? = null,
    @Json(name = "trade_in_expected_value_ksh") val tradeInExpectedValueKsh: Int? = 0,
    val phone: String? = null,
    val location: String? = null,
    val notes: String? = null,
)

data class DjangoOrderMediaResponse(
    @Json(name = "invoice_number") val invoiceNumber: String? = null,
    @Json(name = "machine_photo_url") val machinePhotoUrl: String? = null,
    @Json(name = "old_part_photo_url") val oldPartPhotoUrl: String? = null,
    val message: String? = null,
)

data class DjangoReceiptItemDto(
    val name: String = "",
    val quantity: Int = 1,
    @Json(name = "unit_price_ksh") val unitPriceKsh: Int = 0,
    @Json(name = "line_total_ksh") val lineTotalKsh: Int = 0,
)

data class DjangoReceiptDto(
    @Json(name = "invoice_number") val invoiceNumber: String = "",
    @Json(name = "receipt_number") val receiptNumber: String = "",
    @Json(name = "customer_name") val customerName: String = "",
    @Json(name = "customer_phone") val customerPhone: String = "",
    @Json(name = "payment_method") val paymentMethod: String = "",
    @Json(name = "payment_ref") val paymentRef: String = "",
    @Json(name = "subtotal_ksh") val subtotalKsh: Int = 0,
    @Json(name = "vat_amount_ksh") val vatAmountKsh: Int = 0,
    @Json(name = "grand_total_ksh") val grandTotalKsh: Int = 0,
    @Json(name = "paid_at") val paidAt: String = "",
    val status: String = "PAID",
    val items: List<DjangoReceiptItemDto> = emptyList(),
)

data class DjangoMarketListingDto(
    val id: String? = null,
    val title: String? = null,
    val category: String? = null,
    @Json(name = "price_ksh") val priceKsh: Int? = 0,
    val price: Double? = null,
    val unit: String? = "each",
    val county: String? = null,
    val description: String? = null,
    @Json(name = "photo_url") val photoUrl: String? = null,
    val photo: String? = null,
    @Json(name = "image_url") val imageUrl: String? = null,
    val image: String? = null,
    val status: String? = "PENDING_VERIFICATION",
    @Json(name = "is_verified_by_sv") val isVerifiedBySv: Boolean? = false,
    @Json(name = "is_sv_official") val isSvOfficial: Boolean? = false,
    @Json(name = "sv_display_label") val svDisplayLabel: String? = null,
    @Json(name = "view_count") val viewCount: Int? = 0,
    @Json(name = "is_free_quota_slot") val isFreeQuotaSlot: Boolean? = true,
    @Json(name = "listing_fee_ref") val listingFeeRef: String? = null,
    @Json(name = "seller_has_private_contact") val sellerHasPrivateContact: Boolean? = false,
    @Json(name = "is_mine") val isMine: Boolean? = false,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
) {
    fun effectivePhotoUrl(): String =
        listOf(photoUrl, photo, imageUrl, image)
            .firstOrNull { !it.isNullOrBlank() && !it.equals("null", ignoreCase = true) }
            .orEmpty()
    fun effectivePriceKsh(): Int = priceKsh ?: price?.toInt() ?: 0
}

data class DjangoAdminMarketListingDto(
    val id: String? = null,
    @Json(name = "seller_id") val sellerId: String? = null,
    val title: String? = null,
    val category: String? = null,
    @Json(name = "price_ksh") val priceKsh: Int? = 0,
    val unit: String? = "each",
    val county: String? = null,
    val description: String? = null,
    @Json(name = "photo_url") val photoUrl: String? = null,
    val photo: String? = null,
    val status: String? = "PENDING_VERIFICATION",
    @Json(name = "is_verified_by_sv") val isVerifiedBySv: Boolean? = false,
    @Json(name = "is_sv_official") val isSvOfficial: Boolean? = false,
    @Json(name = "sv_display_label") val svDisplayLabel: String? = null,
    @Json(name = "view_count") val viewCount: Int? = 0,
    @Json(name = "is_free_quota_slot") val isFreeQuotaSlot: Boolean? = true,
    @Json(name = "listing_fee_ref") val listingFeeRef: String? = null,
    @Json(name = "private_seller_name") val privateSellerName: String? = null,
    @Json(name = "private_seller_phone") val privateSellerPhone: String? = null,
    @Json(name = "private_seller_email") val privateSellerEmail: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
)

data class DjangoCreateListingRequest(
    val id: String,
    val title: String,
    val category: String,
    @Json(name = "price_ksh") val priceKsh: Int,
    val unit: String,
    val county: String,
    val description: String,
    val status: String = "PENDING_VERIFICATION",
    @Json(name = "is_sv_official") val isSvOfficial: Boolean = false,
    @Json(name = "sv_display_label") val svDisplayLabel: String = "Farmer Submission",
    @Json(name = "is_free_quota_slot") val isFreeQuotaSlot: Boolean = true,
    @Json(name = "listing_fee_ref") val listingFeeRef: String,
    @Json(name = "private_seller_name") val privateSellerName: String,
    @Json(name = "private_seller_phone") val privateSellerPhone: String,
    @Json(name = "private_seller_email") val privateSellerEmail: String,
)

data class DjangoMarketListingMediaResponse(
    val id: String? = null,
    @Json(name = "photo_url") val photoUrl: String? = null,
    val photo: String? = null,
    val message: String? = null,
) {
    fun effectivePhotoUrl(): String =
        listOf(photoUrl, photo)
            .firstOrNull { !it.isNullOrBlank() && !it.equals("null", ignoreCase = true) }
            .orEmpty()
}

data class DjangoViewCountResponse(
    val id: String,
    @Json(name = "view_count") val viewCount: Int,
)

data class DjangoCreateInquiryRequest(
    val id: String,
    @Json(name = "listing_id") val listingId: String,
    @Json(name = "buyer_name") val buyerName: String,
    @Json(name = "buyer_phone") val buyerPhone: String,
    @Json(name = "buyer_location") val buyerLocation: String,
    val quantity: Int,
    val notes: String,
)

data class DjangoInquiryDto(
    val id: String,
    @Json(name = "listing_id") val listingId: String,
    @Json(name = "listing_title") val listingTitle: String = "",
    @Json(name = "listing_price_ksh") val listingPriceKsh: Int = 0,
    @Json(name = "buyer_name") val buyerName: String = "",
    @Json(name = "buyer_phone") val buyerPhone: String = "",
    @Json(name = "buyer_location") val buyerLocation: String = "",
    val quantity: Int = 1,
    @Json(name = "gross_total_ksh") val grossTotalKsh: Int = 0,
    @Json(name = "commission_rate_pct") val commissionRatePct: Int = 10,
    @Json(name = "commission_ksh") val commissionKsh: Int = 0,
    @Json(name = "seller_payout_ksh") val sellerPayoutKsh: Int = 0,
    val notes: String = "",
    val status: String = "NEW",
    @Json(name = "mpesa_receipt") val mpesaReceipt: String = "",
)

data class DjangoVerifyListingRequest(
    val status: String,
    @Json(name = "is_verified_by_sv") val isVerifiedBySv: Boolean,
)

data class DjangoUpdateInquiryRequest(
    val status: String,
    @Json(name = "mpesa_receipt") val mpesaReceipt: String = "",
)

data class DjangoKplcNoticeDto(
    val id: String,
    val region: String,
    val county: String = "",
    val area: String,
    @Json(name = "disruption_date") val disruptionDate: String,
    @Json(name = "time_window") val timeWindow: String,
    @Json(name = "duration_minutes") val durationMinutes: Int = 480,
    @Json(name = "affected_locations") val affectedLocations: String = "",
    @Json(name = "advice_note") val adviceNote: String = "",
    @Json(name = "source_pdf_name") val sourcePdfName: String = "",
)

data class DjangoKplcUploadResponse(
    @Json(name = "upload_id") val uploadId: Int = 0,
    val filename: String = "",
    val status: String = "COMPLETED",
    @Json(name = "parsed_count") val parsedCount: Int = 0,
    @Json(name = "push_notifications_sent") val pushNotificationsSent: Int = 0,
    @Json(name = "emails_sent") val emailsSent: Int = 0,
    val notices: List<DjangoKplcNoticeDto> = emptyList(),
)

data class DjangoSyncPullResponse(
    @Json(name = "server_time") val serverTime: String = "",
    val config: DjangoAppConfigDto? = null,
    val catalog: List<DjangoCatalogItemDto> = emptyList(),
    @Json(name = "market_listings") val marketListings: List<DjangoMarketListingDto> = emptyList(),
    @Json(name = "kplc_notices") val kplcNotices: List<DjangoKplcNoticeDto> = emptyList(),
    val batches: List<Map<String, Any?>> = emptyList(),
    @Json(name = "power_logs") val powerLogs: List<Map<String, Any?>> = emptyList(),
    @Json(name = "repair_requests") val repairRequests: List<Map<String, Any?>> = emptyList(),
    @Json(name = "service_orders") val serviceOrders: List<Map<String, Any?>> = emptyList(),
    @Json(name = "market_inquiries") val marketInquiries: List<Map<String, Any?>> = emptyList(),
)

data class DjangoSyncPushRequest(
    @Json(name = "node_id") val nodeId: String,
    @Json(name = "batches") val batches: List<Map<String, Any?>> = emptyList(),
    @Json(name = "power_logs") val powerLogs: List<Map<String, Any?>> = emptyList(),
    @Json(name = "repair_requests") val repairRequests: List<Map<String, Any?>> = emptyList(),
    @Json(name = "service_orders") val serviceOrders: List<Map<String, Any?>> = emptyList(),
    @Json(name = "market_inquiries") val marketInquiries: List<Map<String, Any?>> = emptyList(),
)

data class DjangoSyncPushResponse(
    val accepted: Map<String, Int> = emptyMap(),
    @Json(name = "rejected_positions") val rejectedPositions: Map<String, List<Int>> = emptyMap(),
    @Json(name = "server_time") val serverTime: String = "",
)

data class DjangoAuthExchangeRequest(
    @Json(name = "id_token") val idToken: String,
)

data class DjangoAuthExchangeResponse(
    val access: String = "",
    val refresh: String = "",
)

// --- Retrofit Interface ---

interface DjangoApiService {
    // --- Django `hatch` Auth Endpoints (WhatsApp OTP primary + token refresh) ---
    @POST("api/v1/auth/whatsapp-otp/request")
    suspend fun requestWhatsappOtp(@Body body: DjangoWhatsappOtpRequestDto): DjangoWhatsappOtpRequestResponseDto

    @POST("api/v1/auth/whatsapp-otp/verify")
    suspend fun verifyWhatsappOtp(@Body body: DjangoWhatsappOtpVerifyRequestDto): DjangoPhoneLoginResponse

    @POST("api/v1/auth/token/refresh")
    suspend fun refreshShopToken(@Body body: DjangoTokenRefreshRequest): DjangoPhoneLoginResponse

    @GET("api/v1/products")
    suspend fun getHatchProducts(
        @Query("category") category: String? = null,
        @Query("search") search: String? = null,
        @Query("include_backups") includeBackups: Boolean = true,
        @Query("is_poultry") isPoultry: Boolean? = true,
    ): List<DjangoCatalogItemDto>

    @GET("api/v1/orders")
    suspend fun getHatchOrders(): List<DjangoHatchOrderDto>

    @POST("api/v1/orders")
    suspend fun createHatchOrder(@Body body: DjangoCreateHatchOrderRequest): DjangoHatchOrderDto

    @Multipart
    @POST("api/v1/orders/{invoiceNumber}/media")
    suspend fun uploadOrderMedia(
        @Path("invoiceNumber") invoiceNumber: String,
        @Part machinePhoto: MultipartBody.Part? = null,
        @Part oldPartPhoto: MultipartBody.Part? = null,
        @Part("caption") caption: RequestBody? = null,
    ): DjangoOrderMediaResponse

    @GET("api/v1/receipts/{invoiceNumber}")
    suspend fun getHatchReceipt(@Path("invoiceNumber") invoiceNumber: String): DjangoReceiptDto

    // --- Extended VoltGo DRF Admin / Sync / Brokered Market Endpoints ---
    @POST("api/v1/auth/firebase/")
    suspend fun exchangeFirebaseToken(@Body body: DjangoAuthExchangeRequest): DjangoAuthExchangeResponse

    @GET("api/v1/config/")
    suspend fun getAppConfig(): DjangoAppConfigDto

    @PUT("api/v1/admin/config/")
    suspend fun updateAppConfig(@Body body: DjangoAppConfigDto): DjangoAppConfigDto

    @GET("api/v1/catalog/")
    suspend fun getCatalog(@Query("active_only") activeOnly: Boolean = false): List<DjangoCatalogItemDto>

    @POST("api/v1/admin/catalog/")
    suspend fun createCatalogItem(@Body body: DjangoCatalogItemDto): DjangoCatalogItemDto

    @PUT("api/v1/admin/catalog/{itemId}/")
    suspend fun updateCatalogItem(
        @Path("itemId") itemId: String,
        @Body body: DjangoCatalogItemDto,
    ): DjangoCatalogItemDto

    @DELETE("api/v1/admin/catalog/{itemId}/")
    suspend fun deleteCatalogItem(@Path("itemId") itemId: String)

    @GET("api/v1/market/listings/")
    suspend fun getMarketListings(
        @Query("category") category: String? = null,
        @Query("status") status: String? = null,
        @Query("since") sinceIso: String? = null,
        @Query("search") search: String? = null,
        @Query("mine") mineOnly: Boolean? = null,
    ): List<DjangoMarketListingDto>

    @POST("api/v1/market/listings/")
    suspend fun createMarketListing(@Body body: DjangoCreateListingRequest): DjangoMarketListingDto

    @Multipart
    @POST("api/v1/market/listings/{listingId}/media/")
    suspend fun uploadMarketListingMedia(
        @Path("listingId") listingId: String,
        @Part photo: MultipartBody.Part,
    ): DjangoMarketListingMediaResponse

    @POST("api/v1/market/listings/{listingId}/view/")
    suspend fun incrementListingView(@Path("listingId") listingId: String): DjangoViewCountResponse

    @POST("api/v1/market/inquiries/")
    suspend fun createMarketInquiry(@Body body: DjangoCreateInquiryRequest): DjangoInquiryDto

    @GET("api/v1/admin/market/listings/")
    suspend fun getAdminMarketListings(
        @Query("category") category: String? = null,
        @Query("status") status: String? = null,
        @Query("since") sinceIso: String? = null,
    ): List<DjangoAdminMarketListingDto>

    @PATCH("api/v1/admin/market/listings/{listingId}/verify/")
    suspend fun verifyMarketListing(
        @Path("listingId") listingId: String,
        @Body body: DjangoVerifyListingRequest,
    ): DjangoMarketListingDto

    @PATCH("api/v1/admin/market/inquiries/{inquiryId}/")
    suspend fun updateMarketInquiry(
        @Path("inquiryId") inquiryId: String,
        @Body body: DjangoUpdateInquiryRequest,
    ): DjangoInquiryDto

    @GET("api/v1/kplc/regions")
    suspend fun getKplcRegions(): DjangoKplcRegionsResponseDto

    @GET("api/v1/kplc/interruptions")
    suspend fun getKplcInterruptions(
        @Query("region") region: String,
        @Query("date") date: String,
        @Query("town") town: String? = null,
    ): DjangoKplcInterruptionsResponseDto

    @GET("api/v1/news")
    suspend fun getNews(): List<DjangoNewsItemDto>

    @GET("api/v1/kplc/notices/")
    suspend fun getKplcNotices(@Query("region") region: String? = null): List<DjangoKplcNoticeDto>

    @POST("api/v1/admin/kplc/notices/")
    suspend fun createKplcNotice(@Body body: DjangoKplcNoticeDto): DjangoKplcNoticeDto

    @Multipart
    @POST("api/v1/admin/kplc/upload-pdf/")
    suspend fun uploadKplcPdf(
        @Part file: MultipartBody.Part,
        @Part("source_note") sourceNote: RequestBody? = null,
    ): DjangoKplcUploadResponse

    @GET("api/v1/sync/pull/")
    suspend fun syncPull(@Query("since") sinceIso: String? = null): DjangoSyncPullResponse

    @POST("api/v1/sync/push/")
    suspend fun syncPush(@Body body: DjangoSyncPushRequest): DjangoSyncPushResponse
}

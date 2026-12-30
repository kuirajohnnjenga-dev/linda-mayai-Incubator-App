package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FarmerProfileRemote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val farmName: String = "",
    val county: String = "",
    val kplcRegion: String = "Nairobi",
    val planType: String = "TRIAL",
    val planStatus: String = "ACTIVE",
    val monthlyFeeKsh: Long = 0L,
    val machineSerial: String = "",
    val machineVerified: Boolean = false,
    val smsPhone: String = "",
    val focusedBatchId: String = "",
    val waterReminderEnabled: Boolean = true,
    val waterReminderHour: Long = 8L,
    val waterReminderMinute: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class IncubationBatchRemote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val batchName: String = "",
    val speciesId: String = "",
    val speciesName: String = "",
    val eggCount: Long = 0L,
    val startEpochDay: Long = 0L,
    val totalDays: Long = 21L,
    val lockdownDay: Long = 18L,
    val targetTempC: Double = 37.5,
    val targetHumidityPct: Long = 55L,
    val lockdownHumidityPct: Long = 70L,
    val currentStatus: String = "INCUBATING",
    val hatchedCount: Long = 0L,
    val machineLabel: String = "",
    val notes: String = "",
    val completedMilestones: String = "",
    val remindersEnabled: Boolean = true,
    val lockdownConfirmed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PowerLogRemote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val area: String = "",
    val severity: String = "MEDIUM",
    val source: String = "FARMER_REPORT",
    val durationMinutes: Long = 0L,
    val backupUsed: String = "",
    val adviceNote: String = "",
    val resolved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MarketingStoryRemote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val caption: String = "",
    val mediaType: String = "PHOTO",
    val speciesName: String = "",
    val hatchRatePct: Long = 0L,
    val localUri: String = "",
    val shareConsent: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RepairRequestRemote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val invoiceNumber: String = "",
    val issueCategory: String = "",
    val startedDescription: String = "",
    val mediaType: String = "NONE",
    val localUri: String = "",
    val requestStatus: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServiceOrderRemote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderType: String = "SPARE_PART",
    val itemName: String = "",
    val quantity: Long = 1L,
    val unitPriceKsh: Long = 0L,
    val totalKsh: Long = 0L,
    val phone: String = "",
    val location: String = "",
    val invoiceNumber: String = "",
    val notes: String = "",
    val orderStatus: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

/** Public brokered listing — contains ZERO seller contact PII. */
@Keep
@IgnoreExtraProperties
data class MarketListingRemote(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val svDisplayLabel: String = "VoltGo Verified Seller",
    val title: String = "",
    val category: String = "CHICKS",
    val priceKsh: Long = 0L,
    val unit: String = "each",
    val county: String = "",
    val description: String = "",
    val localPhotoUri: String = "",
    val status: String = "PENDING_VERIFICATION",
    val isVerifiedBySv: Boolean = false,
    val isFreeQuotaSlot: Boolean = true,
    val listingFeeRef: String = "",
    val viewCount: Long = 0L,
    val sellerHasPrivateContact: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

/** Private seller contact — readable ONLY by listing owner and VoltGo Admin. */
@Keep
@IgnoreExtraProperties
data class MarketListingPrivateRemote(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val sellerPhone: String = "",
    val sellerEmail: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MarketInquiryRemote(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val listingPriceKsh: Long = 0L,
    val buyerId: String = "",
    val buyerName: String = "",
    val buyerPhone: String = "",
    val buyerLocation: String = "",
    val quantity: Long = 1L,
    val grossTotalKsh: Long = 0L,
    val commissionRatePct: Long = 10L,
    val commissionKsh: Long = 0L,
    val sellerPayoutKsh: Long = 0L,
    val notes: String = "",
    val status: String = "NEW",
    val mpesaReceipt: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppConfigRemote(
    @DocumentId val id: String = "global",
    val commissionRatePct: Long = 10L,
    val freeListingLimit: Long = 2L,
    val paidListingFeeKsh: Long = 0L,
    val mpesaPaybill: String = "",
    val mpesaAccountPrefix: String = "SV-",
    val supportWhatsapp: String = "",
    val supportEmail: String = "",
    val paymentInstructions: String = "",
    val brokerTerms: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CatalogItemRemote(
    @DocumentId val id: String = "",
    val category: String = "SPARE_PART",
    val name: String = "",
    val swName: String = "",
    val description: String = "",
    val unitLabel: String = "unit",
    val priceKsh: Long = 0L,
    val stockQty: Long = 0L,
    val isActive: Boolean = true,
    val imageUrl: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class KplcNoticeRemote(
    @DocumentId val id: String = "",
    val region: String = "",
    val county: String = "",
    val area: String = "",
    val disruptionDate: String = "",
    val timeWindow: String = "",
    val durationMinutes: Long = 0L,
    val affectedLocations: String = "",
    val adviceNote: String = "",
    val sourcePdfName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

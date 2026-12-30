package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "batches")
data class BatchEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val batchName: String,
    val speciesId: String,
    val speciesName: String,
    val eggCount: Int,
    val startEpochDay: Long,
    val totalDays: Int,
    val lockdownDay: Int,
    val targetTempC: Double,
    val targetHumidityPct: Int,
    val lockdownHumidityPct: Int,
    val currentStatus: String, // INCUBATING, LOCKDOWN, HATCHED, CANCELLED
    val hatchedCount: Int,
    val machineLabel: String,
    val notes: String,
    val completedMilestones: String,
    val remindersEnabled: Boolean,
    val lockdownConfirmed: Boolean,
    val synced: Boolean,
    val updatedAtMs: Long,
)

@Entity(tableName = "power_logs")
data class PowerLogEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val area: String,
    val severity: String, // LOW, MEDIUM, HIGH, CRITICAL
    val source: String, // DEVICE_SENSOR, FARMER_REPORT, KPLC_SCHEDULED
    val durationMinutes: Int,
    val backupUsed: String,
    val adviceNote: String,
    val resolved: Boolean,
    val synced: Boolean,
    val createdAtMs: Long,
)

@Entity(tableName = "marketing_stories")
data class MarketingStoryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val caption: String,
    val mediaType: String, // PHOTO, VIDEO
    val speciesName: String,
    val hatchRatePct: Int,
    val localUri: String,
    val shareConsent: Boolean,
    val synced: Boolean,
    val createdAtMs: Long,
)

@Entity(tableName = "repair_requests")
data class RepairRequestEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val invoiceNumber: String,
    val issueCategory: String,
    val startedDescription: String,
    val mediaType: String, // NONE, PHOTO, VIDEO
    val localUri: String,
    val requestStatus: String, // OPEN, IN_PROGRESS, FIXED
    val synced: Boolean,
    val createdAtMs: Long,
)

@Entity(tableName = "service_orders")
data class ServiceOrderEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val orderType: String, // SPARE_PART, INCUBATOR, POULTRY_EQUIPMENT, BACKUP_POWER, EGGS, TECHNICIAN
    val itemName: String,
    val quantity: Int,
    val unitPriceKsh: Int,
    val totalKsh: Int,
    val phone: String,
    val location: String,
    val invoiceNumber: String, // Machine invoice or assigned Django shop invoice (e.g. KPS-00009)
    val notes: String,
    val orderStatus: String, // PENDING, AWAITING_QUOTE, CONFIRMED, PAYMENT_REQUESTED, PAID, DELIVERED, CANCELLED
    val synced: Boolean,
    val createdAtMs: Long,
    val productId: String = "",
    val isCustomPart: Boolean = false,
    val customPartDescription: String = "",
    val machineModel: String = "",
    val machinePhotoUri: String = "",
    val oldPartPhotoUri: String = "",
    val isTradeIn: Boolean = false,
    val tradeInBrandModel: String = "",
    val tradeInCapacityEggs: Int = 0,
    val tradeInCondition: String = "", // EXCELLENT, GOOD, NEEDS_REPAIR, SCRAP
    val tradeInExpectedValueKsh: Int = 0,
    val shopInvoiceNumber: String = "", // Server-issued invoice (e.g. KPS-00009)
    val vatAmountKsh: Int = 0,
    val grandTotalKsh: Int = 0,
    val paymentRequestMsg: String = "",
    val paymentRef: String = "", // M-Pesa code or cash code e.g. CASH00009
    val receiptSummary: String = "",
    val receiptFetchedAtMs: Long = 0L,
)

/**
 * Public brokered marketplace listing.
 * Contains ZERO seller PII (no phone, email, or personal name exposed to buyers).
 */
@Entity(tableName = "market_listings")
data class MarketListingEntity(
    @PrimaryKey val id: String,
    val sellerId: String,
    val svDisplayLabel: String, // Always "VoltGo Verified Seller" / "VoltGo Official"
    val title: String,
    val category: String, // INCUBATOR, CHICKS, EGGS, BIRDS, EQUIPMENT, FEED, PRODUCE
    val priceKsh: Int,
    val unit: String,
    val county: String,
    val description: String,
    val localPhotoUri: String,
    val status: String, // PENDING_VERIFICATION, ACTIVE, REJECTED, SOLD
    val isVerifiedBySv: Boolean,
    val isFreeQuotaSlot: Boolean,
    val listingFeeRef: String,
    val viewCount: Int,
    val sellerHasPrivateContact: Boolean,
    val synced: Boolean,
    val createdAtMs: Long,
)

/**
 * Private seller contact details stored in admin-and-owner-only collection
 * (`marketListingPrivate/{listingId}`). NEVER visible to other farmers/buyers.
 */
@Entity(tableName = "market_listing_private")
data class MarketListingPrivateEntity(
    @PrimaryKey val listingId: String,
    val sellerId: String,
    val sellerName: String,
    val sellerPhone: String,
    val sellerEmail: String,
    val synced: Boolean,
    val updatedAtMs: Long,
)

@Entity(tableName = "market_inquiries")
data class MarketInquiryEntity(
    @PrimaryKey val id: String,
    val listingId: String,
    val listingTitle: String,
    val listingPriceKsh: Int,
    val buyerId: String,
    val buyerName: String,
    val buyerPhone: String,
    val buyerLocation: String,
    val quantity: Int,
    val grossTotalKsh: Int,
    val commissionRatePct: Int,
    val commissionKsh: Int,
    val sellerPayoutKsh: Int,
    val notes: String,
    val status: String, // NEW, CONTACTED, PAYMENT_PENDING, PAID, DELIVERED, CANCELLED
    val mpesaReceipt: String,
    val synced: Boolean,
    val createdAtMs: Long,
)

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey val configKey: String = "global",
    val commissionRatePct: Int,
    val freeListingLimit: Int,
    val paidListingFeeKsh: Int,
    val mpesaPaybill: String,
    val mpesaAccountPrefix: String,
    val supportWhatsapp: String,
    val supportEmail: String,
    val paymentInstructions: String,
    val brokerTerms: String,
    val serverUpdatedAtMs: Long,
)

@Entity(tableName = "catalog_items")
data class CatalogItemEntity(
    @PrimaryKey val id: String,
    val category: String, // SPARE_PART, EGGS, TECHNICIAN
    val name: String,
    val swName: String,
    val description: String,
    val unitLabel: String,
    val priceKsh: Int,
    val stockQty: Int,
    val isActive: Boolean,
    val imageUrl: String,
    val synced: Boolean,
    val updatedAtMs: Long,
)

@Entity(tableName = "kplc_notices")
data class KplcNoticeEntity(
    @PrimaryKey val id: String,
    val region: String,
    val county: String,
    val area: String,
    val disruptionDate: String,
    val timeWindow: String,
    val durationMinutes: Int,
    val affectedLocations: String,
    val adviceNote: String,
    val sourcePdfName: String,
    val createdAtMs: Long,
)

@Entity(tableName = "farmer_profile")
data class FarmerProfileEntity(
    @PrimaryKey val userId: String,
    val displayName: String,
    val farmName: String,
    val county: String,
    val kplcRegion: String,
    val planType: String, // FREE_OWNER, MONTHLY_300, TRIAL
    val planStatus: String, // ACTIVE, PENDING_PAYMENT, EXPIRED
    val monthlyFeeKsh: Int,
    val machineSerial: String, // Stores verified Invoice Number / Serial
    val machineVerified: Boolean,
    val smsPhone: String, // Stores WhatsApp Number
    val focusedBatchId: String,
    val waterReminderEnabled: Boolean,
    val waterReminderHour: Int,
    val waterReminderMinute: Int,
    val lastSyncedAtMs: Long,
)

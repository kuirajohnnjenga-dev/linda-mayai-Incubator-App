package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface BatchDao {
    @Query("SELECT * FROM batches WHERE userId = :userId ORDER BY updatedAtMs DESC")
    fun observeBatches(userId: String): Flow<List<BatchEntity>>

    @Query("SELECT * FROM batches WHERE userId = :userId ORDER BY updatedAtMs DESC")
    suspend fun getBatchesSnapshot(userId: String): List<BatchEntity>

    @Query("SELECT * FROM batches WHERE id = :id LIMIT 1")
    suspend fun getBatchById(id: String): BatchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(batch: BatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(batches: List<BatchEntity>)

    @Query("DELETE FROM batches WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM batches WHERE userId = :userId AND synced = 0")
    fun observeUnsyncedCount(userId: String): Flow<Int>
}

@Dao
interface PowerLogDao {
    @Query("SELECT * FROM power_logs WHERE userId = :userId ORDER BY createdAtMs DESC")
    fun observePowerLogs(userId: String): Flow<List<PowerLogEntity>>

    @Query("SELECT * FROM power_logs WHERE userId = :userId ORDER BY createdAtMs DESC")
    suspend fun getPowerLogsSnapshot(userId: String): List<PowerLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: PowerLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(logs: List<PowerLogEntity>)

    @Query("DELETE FROM power_logs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM power_logs WHERE userId = :userId AND synced = 0")
    fun observeUnsyncedCount(userId: String): Flow<Int>
}

@Dao
interface MarketingStoryDao {
    @Query("SELECT * FROM marketing_stories WHERE userId = :userId ORDER BY createdAtMs DESC")
    fun observeStories(userId: String): Flow<List<MarketingStoryEntity>>

    @Query("SELECT * FROM marketing_stories WHERE userId = :userId ORDER BY createdAtMs DESC")
    suspend fun getStoriesSnapshot(userId: String): List<MarketingStoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(story: MarketingStoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(stories: List<MarketingStoryEntity>)

    @Query("DELETE FROM marketing_stories WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM marketing_stories WHERE userId = :userId AND synced = 0")
    fun observeUnsyncedCount(userId: String): Flow<Int>
}

@Dao
interface RepairRequestDao {
    @Query("SELECT * FROM repair_requests WHERE userId = :userId ORDER BY createdAtMs DESC")
    fun observeRepairs(userId: String): Flow<List<RepairRequestEntity>>

    @Query("SELECT * FROM repair_requests WHERE userId = :userId ORDER BY createdAtMs DESC")
    suspend fun getRepairsSnapshot(userId: String): List<RepairRequestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(repair: RepairRequestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(repairs: List<RepairRequestEntity>)

    @Query("DELETE FROM repair_requests WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM repair_requests WHERE userId = :userId AND synced = 0")
    fun observeUnsyncedCount(userId: String): Flow<Int>
}

@Dao
interface ServiceOrderDao {
    @Query("SELECT * FROM service_orders WHERE userId = :userId ORDER BY createdAtMs DESC")
    fun observeOrders(userId: String): Flow<List<ServiceOrderEntity>>

    @Query("SELECT * FROM service_orders WHERE userId = :userId ORDER BY createdAtMs DESC")
    suspend fun getOrdersSnapshot(userId: String): List<ServiceOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(order: ServiceOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(orders: List<ServiceOrderEntity>)

    @Query("DELETE FROM service_orders WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM service_orders WHERE userId = :userId AND synced = 0")
    fun observeUnsyncedCount(userId: String): Flow<Int>
}

@Dao
interface MarketListingDao {
    @Query("SELECT * FROM market_listings ORDER BY createdAtMs DESC")
    fun observeAllListings(): Flow<List<MarketListingEntity>>

    @Query("SELECT * FROM market_listings WHERE sellerId = :sellerId ORDER BY createdAtMs DESC")
    suspend fun getMyListingsSnapshot(sellerId: String): List<MarketListingEntity>

    @Query("SELECT * FROM market_listings WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MarketListingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(listing: MarketListingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(listings: List<MarketListingEntity>)

    @Query("DELETE FROM market_listings WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM market_listings WHERE synced = 1 AND id IN (:ids)")
    suspend fun deleteSyncedByIds(ids: List<String>)

    @Query("DELETE FROM market_listings WHERE synced = 1 AND id NOT IN (:activeIds)")
    suspend fun deleteSyncedNotIn(activeIds: List<String>)

    @Query("DELETE FROM market_listings WHERE synced = 1")
    suspend fun deleteAllSynced()

    @Query("SELECT COUNT(*) FROM market_listings WHERE sellerId = :sellerId AND synced = 0")
    fun observeUnsyncedCount(sellerId: String): Flow<Int>
}

@Dao
interface MarketListingPrivateDao {
    @Query("SELECT * FROM market_listing_private")
    fun observeAll(): Flow<List<MarketListingPrivateEntity>>

    @Query("SELECT * FROM market_listing_private WHERE listingId = :listingId LIMIT 1")
    suspend fun getByListingId(listingId: String): MarketListingPrivateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: MarketListingPrivateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<MarketListingPrivateEntity>)

    @Query("DELETE FROM market_listing_private WHERE listingId = :listingId")
    suspend fun deleteByListingId(listingId: String)
}

@Dao
interface MarketInquiryDao {
    @Query("SELECT * FROM market_inquiries ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<MarketInquiryEntity>>

    @Query("SELECT * FROM market_inquiries WHERE buyerId = :buyerId ORDER BY createdAtMs DESC")
    fun observeByBuyer(buyerId: String): Flow<List<MarketInquiryEntity>>

    @Query("SELECT * FROM market_inquiries WHERE buyerId = :buyerId AND synced = 0")
    suspend fun getUnsyncedByBuyer(buyerId: String): List<MarketInquiryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(inquiry: MarketInquiryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(inquiries: List<MarketInquiryEntity>)

    @Query("DELETE FROM market_inquiries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM market_inquiries WHERE buyerId = :buyerId AND synced = 0")
    fun observeUnsyncedCount(buyerId: String): Flow<Int>
}

@Dao
interface AppConfigDao {
    @Query("SELECT * FROM app_config WHERE configKey = 'global' LIMIT 1")
    fun observeConfig(): Flow<AppConfigEntity?>

    @Query("SELECT * FROM app_config WHERE configKey = 'global' LIMIT 1")
    suspend fun getConfig(): AppConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: AppConfigEntity)
}

@Dao
interface CatalogItemDao {
    @Query("SELECT * FROM catalog_items ORDER BY category ASC, name ASC")
    fun observeAll(): Flow<List<CatalogItemEntity>>

    @Query("SELECT * FROM catalog_items WHERE isActive = 1 ORDER BY category ASC, name ASC")
    fun observeActive(): Flow<List<CatalogItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CatalogItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CatalogItemEntity>)

    @Query("DELETE FROM catalog_items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM catalog_items")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(items: List<CatalogItemEntity>) {
        deleteAll()
        if (items.isNotEmpty()) upsertAll(items)
    }
}

@Dao
interface KplcNoticeDao {
    @Query("SELECT * FROM kplc_notices ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<KplcNoticeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(notice: KplcNoticeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notices: List<KplcNoticeEntity>)

    @Query("DELETE FROM kplc_notices WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface FarmerProfileDao {
    @Query("SELECT * FROM farmer_profile WHERE userId = :userId LIMIT 1")
    fun observeProfile(userId: String): Flow<FarmerProfileEntity?>

    @Query("SELECT * FROM farmer_profile WHERE userId = :userId LIMIT 1")
    suspend fun getProfile(userId: String): FarmerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: FarmerProfileEntity)
}

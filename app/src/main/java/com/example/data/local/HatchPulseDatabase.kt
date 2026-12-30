package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BatchEntity::class,
        PowerLogEntity::class,
        MarketingStoryEntity::class,
        RepairRequestEntity::class,
        ServiceOrderEntity::class,
        MarketListingEntity::class,
        MarketListingPrivateEntity::class,
        MarketInquiryEntity::class,
        AppConfigEntity::class,
        CatalogItemEntity::class,
        KplcNoticeEntity::class,
        FarmerProfileEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class HatchPulseDatabase : RoomDatabase() {
    abstract fun batchDao(): BatchDao
    abstract fun powerLogDao(): PowerLogDao
    abstract fun marketingStoryDao(): MarketingStoryDao
    abstract fun repairRequestDao(): RepairRequestDao
    abstract fun serviceOrderDao(): ServiceOrderDao
    abstract fun marketListingDao(): MarketListingDao
    abstract fun marketListingPrivateDao(): MarketListingPrivateDao
    abstract fun marketInquiryDao(): MarketInquiryDao
    abstract fun appConfigDao(): AppConfigDao
    abstract fun catalogItemDao(): CatalogItemDao
    abstract fun kplcNoticeDao(): KplcNoticeDao
    abstract fun farmerProfileDao(): FarmerProfileDao

    companion object {
        @Volatile
        private var instance: HatchPulseDatabase? = null

        fun getInstance(context: Context): HatchPulseDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HatchPulseDatabase::class.java,
                    "hatchpulse_offline.db",
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
        }
    }
}

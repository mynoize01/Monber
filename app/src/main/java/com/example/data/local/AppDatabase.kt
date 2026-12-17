package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.CachedSummaryEntity
import com.example.data.model.CustomerEntity
import com.example.data.model.Di319Entity
import com.example.data.model.MonthlyHistoryEntity
import com.example.data.model.SyncMetadataEntity

@Database(
    entities = [
        CustomerEntity::class,
        Di319Entity::class,
        SyncMetadataEntity::class,
        CachedSummaryEntity::class,
        MonthlyHistoryEntity::class
    ],
    version = 13,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun di319Dao(): Di319Dao
    abstract fun syncMetadataDao(): SyncMetadataDao
    abstract fun cachedSummaryDao(): CachedSummaryDao
    abstract fun monthlyHistoryDao(): MonthlyHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `di319_rows` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `cif` TEXT NOT NULL, `noRekening` TEXT NOT NULL, `namaNasabah` TEXT NOT NULL, `saldo` REAL NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `sync_metadata` (`cacheKey` TEXT NOT NULL, `lastSyncedAt` INTEGER NOT NULL, `rowCount` INTEGER NOT NULL, `label` TEXT NOT NULL, PRIMARY KEY(`cacheKey`))"
                )
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_customers_menuType` ON `customers` (`menuType`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_customers_noRekening` ON `customers` (`noRekening`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_customers_cif` ON `customers` (`cif`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_di319_rows_cif` ON `di319_rows` (`cif`)")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `cached_summaries` (`cacheKey` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`cacheKey`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `monthly_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `month` INTEGER NOT NULL, `accountKey` TEXT NOT NULL, `kolek` TEXT NOT NULL, `tunggakan` REAL)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_monthly_history_month_accountKey` ON `monthly_history` (`month`, `accountKey`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_monthly_history_accountKey` ON `monthly_history` (`accountKey`)"
                )
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `monthly_history` ADD COLUMN `osPinjaman` REAL")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "customer_database"
                )
                    .addMigrations(MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

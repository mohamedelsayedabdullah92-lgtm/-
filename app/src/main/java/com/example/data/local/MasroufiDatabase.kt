package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ExpenseEntity::class,
        InstallmentEntity::class,
        InstallmentPaymentEntity::class,
        MonthlyIncomeEntity::class,
        DetectedTransactionEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MasroufiDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun installmentDao(): InstallmentDao
    abstract fun incomeDao(): IncomeDao
    abstract fun detectedTransactionDao(): DetectedTransactionDao

    companion object {
        @Volatile
        private var instance: MasroufiDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `detected_transactions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `signatureHash` TEXT NOT NULL,
                        `sourceName` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `type` TEXT NOT NULL,
                        `suggestedCategory` TEXT NOT NULL,
                        `suggestedPaymentMethod` TEXT NOT NULL,
                        `dateKey` INTEGER NOT NULL,
                        `rawMessage` TEXT NOT NULL,
                        `isHandled` INTEGER NOT NULL,
                        `isAutoAdded` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_detected_transactions_signatureHash` ON `detected_transactions` (`signatureHash`)"
                )
            }
        }

        fun getInstance(context: Context): MasroufiDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MasroufiDatabase::class.java,
                    "masroufi_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

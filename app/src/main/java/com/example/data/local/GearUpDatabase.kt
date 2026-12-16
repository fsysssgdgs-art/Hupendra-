package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WorkshopProfileEntity::class,
        CustomerEntity::class,
        VehicleEntity::class,
        InvoiceEntity::class,
        InvoicePartEntity::class,
        InvoiceLabourEntity::class,
        PaymentEntity::class,
        UdhariRecordEntity::class,
        PaidRecordEntity::class,
        DailySalesRecordEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(GearUpConverters::class)
abstract class GearUpDatabase : RoomDatabase() {
    abstract fun workshopDao(): WorkshopDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `udhari_records` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `invoiceId` INTEGER,
                        `invoiceNumber` TEXT NOT NULL,
                        `customerId` INTEGER,
                        `customerName` TEXT NOT NULL,
                        `customerMobile` TEXT NOT NULL,
                        `vehicleNumberPlate` TEXT NOT NULL,
                        `bikeDetails` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `totalUdhariPaise` INTEGER NOT NULL,
                        `paidAgainstUdhariPaise` INTEGER NOT NULL,
                        `balanceUdhariPaise` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `udhariDate` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_udhari_records_invoiceId` ON `udhari_records` (`invoiceId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_udhari_records_udhariDate` ON `udhari_records` (`udhariDate`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `paid_records` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `invoiceId` INTEGER,
                        `udhariId` INTEGER,
                        `invoiceNumber` TEXT NOT NULL,
                        `customerName` TEXT NOT NULL,
                        `customerMobile` TEXT NOT NULL,
                        `vehicleNumberPlate` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `amountPaidPaise` INTEGER NOT NULL,
                        `paymentMethod` TEXT NOT NULL,
                        `paidDate` INTEGER NOT NULL,
                        `referenceNote` TEXT NOT NULL,
                        `sourceType` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_paid_records_invoiceId` ON `paid_records` (`invoiceId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_paid_records_udhariId` ON `paid_records` (`udhariId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_paid_records_paidDate` ON `paid_records` (`paidDate`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_sales_records` (
                        `dateKey` TEXT NOT NULL PRIMARY KEY,
                        `dateMillis` INTEGER NOT NULL,
                        `billsCount` INTEGER NOT NULL,
                        `totalSalesPaise` INTEGER NOT NULL,
                        `totalReceivedPaise` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_sales_records_dateMillis` ON `daily_sales_records` (`dateMillis`)")
            }
        }

        @Volatile
        private var INSTANCE: GearUpDatabase? = null

        fun getInstance(context: Context): GearUpDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GearUpDatabase::class.java,
                    "gearup_pro_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

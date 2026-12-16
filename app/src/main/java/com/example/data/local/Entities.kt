package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "workshop_profile")
data class WorkshopProfileEntity(
    @PrimaryKey val id: Int = 1,
    val workshopName: String = "",
    val logoPath: String = "",
    val ownerName: String = "",
    val mobileNumber: String = "",
    val whatsappNumber: String = "",
    val address: String = "",
    val city: String = "",
    val state: String = "",
    val gstNumber: String = "",
    val emailAddress: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "customers",
    indices = [
        Index(value = ["customerCode"], unique = true),
        Index(value = ["mobileNumber"])
    ]
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val customerCode: String,
    val fullName: String,
    val mobileNumber: String,
    val whatsappNumber: String = "",
    val address: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "vehicles",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["customerId"]),
        Index(value = ["registrationNumber"])
    ]
)
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val customerId: Long,
    val registrationNumber: String = "",
    val numberPlate: String = "",
    val brand: String,
    val model: String,
    val variant: String = "",
    val lastKmReading: Int = 0,
    val lastServiceDate: Long? = null,
    val nextServiceReminderDate: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "invoices",
    indices = [
        Index(value = ["invoiceNumber"], unique = true),
        Index(value = ["customerId"]),
        Index(value = ["invoiceDate"]),
        Index(value = ["paymentStatus"])
    ]
)
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceNumber: String,
    val invoiceDate: Long,
    val customerId: Long,
    val vehicleId: Long,
    val customerCode: String,
    val customerName: String,
    val customerMobile: String,
    val customerWhatsapp: String = "",
    val customerAddress: String = "",
    val bikeBrand: String,
    val bikeModel: String,
    val bikeVariant: String = "",
    val vehicleRegNumber: String = "",
    val vehicleNumberPlate: String = "",
    val kmReading: Int = 0,
    val serviceDate: Long,
    val nextServiceReminderDate: Long? = null,
    val partsTotalPaise: Long,
    val labourTotalPaise: Long,
    val subtotalPaise: Long,
    val discountPaise: Long,
    val grandTotalPaise: Long,
    val paidAmountPaise: Long,
    val remainingDuePaise: Long,
    val paymentStatus: PaymentStatus,
    val notes: String = "",
    val pdfFilePath: String = "",
    val pdfGeneratedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "invoice_parts",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["invoiceId"])]
)
data class InvoicePartEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceId: Long,
    val partName: String,
    val partDescription: String = "",
    val quantity: Int,
    val purchasePricePaise: Long = 0L,
    val sellingPricePaise: Long,
    val totalPricePaise: Long,
    val isCustomItem: Boolean = false
)

@Entity(
    tableName = "invoice_labours",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["invoiceId"])]
)
data class InvoiceLabourEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceId: Long,
    val category: String,
    val description: String = "",
    val chargePaise: Long
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["invoiceId"])]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceId: Long,
    val amountPaise: Long,
    val paymentDate: Long,
    val paymentMethod: PaymentMethod,
    val referenceNote: String = ""
)

/**
 * Dedicated table storing Udhari (Credit) entries separately in the database.
 */
@Entity(
    tableName = "udhari_records",
    indices = [
        Index(value = ["invoiceId"]),
        Index(value = ["udhariDate"])
    ]
)
data class UdhariRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceId: Long? = null,
    val invoiceNumber: String = "",
    val customerId: Long? = null,
    val customerName: String,
    val customerMobile: String,
    val vehicleNumberPlate: String = "",
    val bikeDetails: String = "",
    val description: String = "",
    val totalUdhariPaise: Long,
    val paidAgainstUdhariPaise: Long = 0L,
    val balanceUdhariPaise: Long,
    val status: String = "PENDING", // PENDING, PARTIAL, SETTLED
    val udhariDate: Long = System.currentTimeMillis(),
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Dedicated table storing all Paid / Received transactions separately in the database.
 */
@Entity(
    tableName = "paid_records",
    indices = [
        Index(value = ["invoiceId"]),
        Index(value = ["udhariId"]),
        Index(value = ["paidDate"])
    ]
)
data class PaidRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceId: Long? = null,
    val udhariId: Long? = null,
    val invoiceNumber: String = "",
    val customerName: String,
    val customerMobile: String,
    val vehicleNumberPlate: String = "",
    val description: String = "",
    val amountPaidPaise: Long,
    val paymentMethod: PaymentMethod,
    val paidDate: Long = System.currentTimeMillis(),
    val referenceNote: String = "",
    val sourceType: String = "INVOICE_FULL" // INVOICE_FULL, INVOICE_PARTIAL, UDHARI_SETTLEMENT
)

/**
 * Persisted daily sales summary saved per calendar date (yyyy-MM-dd).
 * Yesterday's totals stay saved with their date while Today's counters reset to 0 on date change.
 */
@Entity(
    tableName = "daily_sales_records",
    indices = [
        Index(value = ["dateMillis"])
    ]
)
data class DailySalesRecordEntity(
    @PrimaryKey val dateKey: String, // yyyy-MM-dd
    val dateMillis: Long,
    val billsCount: Int,
    val totalSalesPaise: Long,
    val totalReceivedPaise: Long,
    val updatedAt: Long = System.currentTimeMillis()
)

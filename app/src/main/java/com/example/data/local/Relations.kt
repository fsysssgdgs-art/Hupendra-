package com.example.data.local

import androidx.room.Embedded
import androidx.room.Relation

data class CustomerWithVehicles(
    @Embedded val customer: CustomerEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "customerId"
    )
    val vehicles: List<VehicleEntity>
)

data class InvoiceFullRecord(
    @Embedded val invoice: InvoiceEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "invoiceId"
    )
    val parts: List<InvoicePartEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "invoiceId"
    )
    val labours: List<InvoiceLabourEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "invoiceId"
    )
    val payments: List<PaymentEntity>
)

data class DashboardStats(
    val totalInvoices: Int = 0,
    val totalCustomers: Int = 0,
    val todaysSalesPaise: Long = 0L,
    val todaysReceivedPaise: Long = 0L,
    val todaysBillsCount: Int = 0,
    val currentDayMillis: Long = System.currentTimeMillis(),
    val currentDateKey: String = "",
    val totalRevenuePaise: Long = 0L,
    val totalReceivedPaise: Long = 0L,
    val totalOutstandingPaise: Long = 0L,
    val totalUdhariBalancePaise: Long = 0L,
    val paidInvoicesCount: Int = 0,
    val unpaidInvoicesCount: Int = 0,
    val partiallyPaidInvoicesCount: Int = 0
)

data class FullBackupSnapshot(
    val workshopProfile: WorkshopProfileEntity?,
    val customers: List<CustomerEntity>,
    val vehicles: List<VehicleEntity>,
    val invoices: List<InvoiceEntity>,
    val parts: List<InvoicePartEntity>,
    val labours: List<InvoiceLabourEntity>,
    val payments: List<PaymentEntity>,
    val udhariRecords: List<UdhariRecordEntity> = emptyList(),
    val paidRecords: List<PaidRecordEntity> = emptyList(),
    val dailySalesRecords: List<DailySalesRecordEntity> = emptyList()
)

package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkshopDao {

    // Workshop Profile
    @Query("SELECT * FROM workshop_profile WHERE id = 1")
    fun observeWorkshopProfile(): Flow<WorkshopProfileEntity?>

    @Query("SELECT * FROM workshop_profile WHERE id = 1")
    suspend fun getWorkshopProfileOnce(): WorkshopProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkshopProfile(profile: WorkshopProfileEntity)

    // Customers & Vehicles
    @Transaction
    @Query("SELECT * FROM customers ORDER BY updatedAt DESC")
    fun observeCustomersWithVehicles(): Flow<List<CustomerWithVehicles>>

    @Transaction
    @Query("SELECT * FROM customers WHERE id = :customerId")
    fun observeCustomerWithVehicles(customerId: Long): Flow<CustomerWithVehicles?>

    @Query("SELECT * FROM customers WHERE id = :customerId")
    suspend fun getCustomerById(customerId: Long): CustomerEntity?

    @Query("SELECT * FROM customers WHERE mobileNumber = :mobile LIMIT 1")
    suspend fun findCustomerByMobile(mobile: String): CustomerEntity?

    @Query("SELECT MAX(id) FROM customers")
    suspend fun getMaxCustomerId(): Long?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query("DELETE FROM customers WHERE id = :customerId")
    suspend fun deleteCustomerById(customerId: Long)

    @Query("SELECT * FROM vehicles WHERE id = :vehicleId")
    suspend fun getVehicleById(vehicleId: Long): VehicleEntity?

    @Query("SELECT * FROM vehicles WHERE customerId = :customerId AND UPPER(numberPlate) = UPPER(:numberPlate) LIMIT 1")
    suspend fun findVehicleForCustomerByPlate(customerId: Long, numberPlate: String): VehicleEntity?

    @Query("SELECT * FROM vehicles WHERE customerId = :customerId AND UPPER(brand) = UPPER(:brand) AND UPPER(model) = UPPER(:model) LIMIT 1")
    suspend fun findVehicleForCustomerByModel(customerId: Long, brand: String, model: String): VehicleEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertVehicle(vehicle: VehicleEntity): Long

    @Update
    suspend fun updateVehicle(vehicle: VehicleEntity)

    @Query("DELETE FROM vehicles WHERE id = :vehicleId")
    suspend fun deleteVehicleById(vehicleId: Long)

    // Invoices & Children
    @Transaction
    @Query("SELECT * FROM invoices ORDER BY invoiceDate DESC, id DESC")
    fun observeAllInvoicesFull(): Flow<List<InvoiceFullRecord>>

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :invoiceId")
    fun observeInvoiceFull(invoiceId: Long): Flow<InvoiceFullRecord?>

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :invoiceId")
    suspend fun getInvoiceFullOnce(invoiceId: Long): InvoiceFullRecord?

    @Transaction
    @Query("SELECT * FROM invoices WHERE customerId = :customerId ORDER BY invoiceDate DESC, id DESC")
    fun observeInvoicesForCustomer(customerId: Long): Flow<List<InvoiceFullRecord>>

    @Query("SELECT COUNT(*) FROM invoices WHERE invoiceNumber = :invoiceNumber AND id != :excludeId")
    suspend fun countInvoicesWithNumber(invoiceNumber: String, excludeId: Long = 0L): Int

    @Query("SELECT MAX(id) FROM invoices")
    suspend fun getMaxInvoiceId(): Long?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInvoice(invoice: InvoiceEntity): Long

    @Update
    suspend fun updateInvoice(invoice: InvoiceEntity)

    @Query("DELETE FROM invoices WHERE id = :invoiceId")
    suspend fun deleteInvoiceById(invoiceId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParts(parts: List<InvoicePartEntity>)

    @Query("DELETE FROM invoice_parts WHERE invoiceId = :invoiceId")
    suspend fun deletePartsForInvoice(invoiceId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLabours(labours: List<InvoiceLabourEntity>)

    @Query("DELETE FROM invoice_labours WHERE invoiceId = :invoiceId")
    suspend fun deleteLaboursForInvoice(invoiceId: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<PaymentEntity>)

    @Query("UPDATE invoices SET pdfFilePath = :path, pdfGeneratedAt = :generatedAt, updatedAt = :updatedAt WHERE id = :invoiceId")
    suspend fun updateInvoicePdfInfo(invoiceId: Long, path: String, generatedAt: Long, updatedAt: Long)

    // Separate Udhari Records
    @Query("SELECT * FROM udhari_records ORDER BY udhariDate DESC, id DESC")
    fun observeAllUdhariRecords(): Flow<List<UdhariRecordEntity>>

    @Query("SELECT * FROM udhari_records WHERE id = :udhariId")
    suspend fun getUdhariById(udhariId: Long): UdhariRecordEntity?

    @Query("SELECT * FROM udhari_records WHERE invoiceId = :invoiceId LIMIT 1")
    suspend fun getUdhariForInvoice(invoiceId: Long): UdhariRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUdhariRecord(record: UdhariRecordEntity): Long

    @Update
    suspend fun updateUdhariRecord(record: UdhariRecordEntity)

    @Query("DELETE FROM udhari_records WHERE id = :udhariId")
    suspend fun deleteUdhariRecordById(udhariId: Long)

    @Query("DELETE FROM udhari_records WHERE invoiceId = :invoiceId")
    suspend fun deleteUdhariForInvoice(invoiceId: Long)

    // Separate Paid Records
    @Query("SELECT * FROM paid_records ORDER BY paidDate DESC, id DESC")
    fun observeAllPaidRecords(): Flow<List<PaidRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaidRecord(record: PaidRecordEntity): Long

    @Query("DELETE FROM paid_records WHERE id = :paidId")
    suspend fun deletePaidRecordById(paidId: Long)

    @Query("DELETE FROM paid_records WHERE invoiceId = :invoiceId")
    suspend fun deletePaidRecordsForInvoice(invoiceId: Long)

    // Saved Daily Sales History
    @Query("SELECT * FROM daily_sales_records ORDER BY dateKey DESC")
    fun observeAllDailySalesRecords(): Flow<List<DailySalesRecordEntity>>

    @Query("SELECT * FROM daily_sales_records ORDER BY dateKey DESC")
    suspend fun getAllDailySalesRecordsOnce(): List<DailySalesRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailySalesRecordsRaw(records: List<DailySalesRecordEntity>)

    @Query("DELETE FROM daily_sales_records")
    suspend fun clearAllDailySalesRecords()

    @Transaction
    suspend fun replaceDailySalesRecords(records: List<DailySalesRecordEntity>) {
        clearAllDailySalesRecords()
        if (records.isNotEmpty()) {
            insertDailySalesRecordsRaw(records)
        }
    }

    // Snapshot export helpers
    @Query("SELECT * FROM customers")
    suspend fun getAllCustomersOnce(): List<CustomerEntity>

    @Query("SELECT * FROM vehicles")
    suspend fun getAllVehiclesOnce(): List<VehicleEntity>

    @Query("SELECT * FROM invoices")
    suspend fun getAllInvoicesOnce(): List<InvoiceEntity>

    @Query("SELECT * FROM invoice_parts")
    suspend fun getAllPartsOnce(): List<InvoicePartEntity>

    @Query("SELECT * FROM invoice_labours")
    suspend fun getAllLaboursOnce(): List<InvoiceLabourEntity>

    @Query("SELECT * FROM payments")
    suspend fun getAllPaymentsOnce(): List<PaymentEntity>

    @Query("SELECT * FROM udhari_records")
    suspend fun getAllUdhariRecordsOnce(): List<UdhariRecordEntity>

    @Query("SELECT * FROM paid_records")
    suspend fun getAllPaidRecordsOnce(): List<PaidRecordEntity>

    // Clear for atomic restore
    @Query("DELETE FROM paid_records")
    suspend fun clearAllPaidRecords()

    @Query("DELETE FROM udhari_records")
    suspend fun clearAllUdhariRecords()

    @Query("DELETE FROM payments")
    suspend fun clearAllPayments()

    @Query("DELETE FROM invoice_labours")
    suspend fun clearAllLabours()

    @Query("DELETE FROM invoice_parts")
    suspend fun clearAllParts()

    @Query("DELETE FROM invoices")
    suspend fun clearAllInvoices()

    @Query("DELETE FROM vehicles")
    suspend fun clearAllVehicles()

    @Query("DELETE FROM customers")
    suspend fun clearAllCustomers()

    @Query("DELETE FROM workshop_profile")
    suspend fun clearWorkshopProfile()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomersRaw(customers: List<CustomerEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehiclesRaw(vehicles: List<VehicleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoicesRaw(invoices: List<InvoiceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUdhariRaw(records: List<UdhariRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaidRaw(records: List<PaidRecordEntity>)

    @Transaction
    suspend fun createInvoiceWithChildren(
        invoice: InvoiceEntity,
        parts: List<InvoicePartEntity>,
        labours: List<InvoiceLabourEntity>,
        initialPayment: PaymentEntity?,
        udhariRecord: UdhariRecordEntity?,
        paidRecord: PaidRecordEntity?
    ): Long {
        val invoiceId = insertInvoice(invoice)
        if (parts.isNotEmpty()) {
            insertParts(parts.map { it.copy(id = 0L, invoiceId = invoiceId) })
        }
        if (labours.isNotEmpty()) {
            insertLabours(labours.map { it.copy(id = 0L, invoiceId = invoiceId) })
        }
        if (initialPayment != null && initialPayment.amountPaise > 0L) {
            insertPayment(initialPayment.copy(id = 0L, invoiceId = invoiceId))
        }
        if (udhariRecord != null) {
            insertUdhariRecord(udhariRecord.copy(id = 0L, invoiceId = invoiceId))
        }
        if (paidRecord != null) {
            insertPaidRecord(paidRecord.copy(id = 0L, invoiceId = invoiceId))
        }
        return invoiceId
    }

    @Transaction
    suspend fun updateInvoiceWithChildren(
        invoice: InvoiceEntity,
        parts: List<InvoicePartEntity>,
        labours: List<InvoiceLabourEntity>
    ) {
        updateInvoice(invoice)
        deletePartsForInvoice(invoice.id)
        deleteLaboursForInvoice(invoice.id)
        if (parts.isNotEmpty()) {
            insertParts(parts.map { it.copy(id = 0L, invoiceId = invoice.id) })
        }
        if (labours.isNotEmpty()) {
            insertLabours(labours.map { it.copy(id = 0L, invoiceId = invoice.id) })
        }
    }

    @Transaction
    suspend fun restoreSnapshot(snapshot: FullBackupSnapshot) {
        clearAllDailySalesRecords()
        clearAllPaidRecords()
        clearAllUdhariRecords()
        clearAllPayments()
        clearAllLabours()
        clearAllParts()
        clearAllInvoices()
        clearAllVehicles()
        clearAllCustomers()
        clearWorkshopProfile()

        snapshot.workshopProfile?.let { upsertWorkshopProfile(it) }
        if (snapshot.customers.isNotEmpty()) insertCustomersRaw(snapshot.customers)
        if (snapshot.vehicles.isNotEmpty()) insertVehiclesRaw(snapshot.vehicles)
        if (snapshot.invoices.isNotEmpty()) insertInvoicesRaw(snapshot.invoices)
        if (snapshot.parts.isNotEmpty()) insertParts(snapshot.parts)
        if (snapshot.labours.isNotEmpty()) insertLabours(snapshot.labours)
        if (snapshot.payments.isNotEmpty()) insertPayments(snapshot.payments)
        if (snapshot.udhariRecords.isNotEmpty()) insertUdhariRaw(snapshot.udhariRecords)
        if (snapshot.paidRecords.isNotEmpty()) insertPaidRaw(snapshot.paidRecords)
        if (snapshot.dailySalesRecords.isNotEmpty()) insertDailySalesRecordsRaw(snapshot.dailySalesRecords)
    }
}

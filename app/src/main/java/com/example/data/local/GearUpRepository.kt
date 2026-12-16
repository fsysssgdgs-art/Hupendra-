package com.example.data.local

import androidx.room.withTransaction
import com.example.util.DailySalesCalculator
import com.example.util.DateUtils
import com.example.util.MoneyUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import java.io.File

data class BillingCustomerVehicleInput(
    val existingCustomerId: Long? = null,
    val existingVehicleId: Long? = null,
    val fullName: String,
    val mobileNumber: String,
    val whatsappNumber: String,
    val address: String,
    val vehicleNumberPlate: String,
    val bikeBrand: String,
    val bikeModel: String,
    val kmReading: Int,
    val serviceDate: Long,
    val nextServiceReminderDate: Long?
)

data class BillingPartInput(
    val partName: String,
    val partDescription: String,
    val quantity: Int,
    val purchasePricePaise: Long,
    val sellingPricePaise: Long,
    val isCustomItem: Boolean
)

data class BillingServiceInput(
    val serviceName: String,
    val workDescription: String,
    val pricePaise: Long
)

data class StandaloneUdhariInput(
    val customerName: String,
    val customerMobile: String,
    val vehicleNumberPlate: String,
    val bikeDetails: String,
    val description: String,
    val amountPaise: Long,
    val udhariDate: Long,
    val notes: String
)

class GearUpRepository(
    private val database: GearUpDatabase
) {
    private val dao = database.workshopDao()

    val workshopProfile: Flow<WorkshopProfileEntity?> = dao.observeWorkshopProfile()
    val customersWithVehicles: Flow<List<CustomerWithVehicles>> = dao.observeCustomersWithVehicles()
    val allInvoices: Flow<List<InvoiceFullRecord>> = dao.observeAllInvoicesFull()
    val allUdhariRecords: Flow<List<UdhariRecordEntity>> = dao.observeAllUdhariRecords()
    val allPaidRecords: Flow<List<PaidRecordEntity>> = dao.observeAllPaidRecords()
    val allDailySalesRecords: Flow<List<DailySalesRecordEntity>> = dao.observeAllDailySalesRecords()

    private val _currentDayMillis = MutableStateFlow(DateUtils.startOfDayMillis())
    val currentDayMillis: StateFlow<Long> = _currentDayMillis.asStateFlow()

    fun refreshCurrentDate(): Boolean {
        val nowStart = DateUtils.startOfDayMillis()
        val prevKey = DateUtils.formatIsoDate(_currentDayMillis.value)
        val newKey = DateUtils.formatIsoDate(nowStart)
        if (prevKey != newKey) {
            _currentDayMillis.value = nowStart
            return true
        }
        return false
    }

    val dashboardStats: Flow<DashboardStats> = combine(
        allInvoices,
        customersWithVehicles,
        allUdhariRecords,
        allPaidRecords,
        _currentDayMillis
    ) { invoices, customers, udharis, paidRecords, dayMillis ->
        val dateKey = DateUtils.formatIsoDate(dayMillis)
        val invoiceEntities = invoices.map { it.invoice }
        val todaySummary = DailySalesCalculator.computeForDate(
            invoices = invoiceEntities,
            paidRecords = paidRecords,
            targetDateKey = dateKey,
            targetDayMillis = dayMillis
        )
        var totalRevenue = 0L
        var totalReceived = 0L
        var totalOutstanding = 0L
        var paidCount = 0
        var unpaidCount = 0
        var partialCount = 0

        for (record in invoices) {
            val inv = record.invoice
            totalRevenue += inv.grandTotalPaise
            totalReceived += inv.paidAmountPaise
            totalOutstanding += inv.remainingDuePaise
            when (inv.paymentStatus) {
                PaymentStatus.PAID -> paidCount++
                PaymentStatus.UNPAID -> unpaidCount++
                PaymentStatus.PARTIALLY_PAID -> partialCount++
            }
        }

        val paidLedgerSum = paidRecords.sumOf { it.amountPaidPaise }
        val udhariPendingBalance = udharis.sumOf { it.balanceUdhariPaise }

        DashboardStats(
            totalInvoices = invoices.size,
            totalCustomers = customers.size,
            todaysSalesPaise = todaySummary.totalSalesPaise,
            todaysReceivedPaise = todaySummary.totalReceivedPaise,
            todaysBillsCount = todaySummary.billsCount,
            currentDayMillis = dayMillis,
            currentDateKey = dateKey,
            totalRevenuePaise = totalRevenue,
            totalReceivedPaise = maxOf(totalReceived, paidLedgerSum),
            totalOutstandingPaise = totalOutstanding,
            totalUdhariBalancePaise = udhariPendingBalance,
            paidInvoicesCount = paidCount,
            unpaidInvoicesCount = unpaidCount,
            partiallyPaidInvoicesCount = partialCount
        )
    }

    fun observeCustomer(customerId: Long): Flow<CustomerWithVehicles?> =
        dao.observeCustomerWithVehicles(customerId)

    fun observeCustomerInvoices(customerId: Long): Flow<List<InvoiceFullRecord>> =
        dao.observeInvoicesForCustomer(customerId)

    fun observeInvoice(invoiceId: Long): Flow<InvoiceFullRecord?> =
        dao.observeInvoiceFull(invoiceId)

    suspend fun getWorkshopProfileOnce(): WorkshopProfileEntity? = dao.getWorkshopProfileOnce()

    suspend fun getInvoiceOnce(invoiceId: Long): InvoiceFullRecord? = dao.getInvoiceFullOnce(invoiceId)

    suspend fun saveWorkshopProfile(profile: WorkshopProfileEntity) {
        require(profile.workshopName.isNotBlank()) { "Workshop name is required." }
        require(profile.mobileNumber.isNotBlank()) { "Workshop mobile number is required." }
        dao.upsertWorkshopProfile(
            profile.copy(
                id = 1,
                workshopName = profile.workshopName.trim(),
                ownerName = profile.ownerName.trim(),
                mobileNumber = profile.mobileNumber.trim(),
                whatsappNumber = profile.whatsappNumber.trim(),
                address = profile.address.trim(),
                city = profile.city.trim(),
                state = profile.state.trim(),
                gstNumber = profile.gstNumber.trim().uppercase(),
                emailAddress = profile.emailAddress.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun generateNextCustomerCode(): String {
        val nextNum = (dao.getMaxCustomerId() ?: 0L) + 1L
        return "CUST-${nextNum.toString().padStart(4, '0')}"
    }

    suspend fun generateNextInvoiceNumber(dateMillis: Long = System.currentTimeMillis()): String {
        val dateCode = DateUtils.formatInvoiceDateCode(dateMillis)
        var seq = (dao.getMaxInvoiceId() ?: 0L) + 1L
        var candidate = "INV-$dateCode-${seq.toString().padStart(3, '0')}"
        while (dao.countInvoicesWithNumber(candidate) > 0) {
            seq++
            candidate = "INV-$dateCode-${seq.toString().padStart(3, '0')}"
        }
        return candidate
    }

    /**
     * Creates or reuses Customer & Vehicle without creating unnecessary duplicate customer records.
     */
    suspend fun saveCustomerAndVehicle(
        input: BillingCustomerVehicleInput
    ): Pair<CustomerEntity, VehicleEntity> {
        val cleanName = input.fullName.trim()
        val cleanMobile = input.mobileNumber.trim()
        val cleanPlate = input.vehicleNumberPlate.trim().uppercase()
        require(cleanName.isNotBlank()) { "Customer full name is required." }
        require(cleanMobile.length >= 7) { "Valid mobile number is required." }
        require(input.bikeBrand.isNotBlank()) { "Bike company / brand is required." }
        require(input.bikeModel.isNotBlank()) { "Bike model is required." }
        require(input.kmReading >= 0) { "Kilometer reading cannot be negative." }

        return database.withTransaction {
            val now = System.currentTimeMillis()
            val matchedCustomer = when {
                input.existingCustomerId != null -> dao.getCustomerById(input.existingCustomerId)
                else -> dao.findCustomerByMobile(cleanMobile)
            }

            val savedCustomer = if (matchedCustomer != null) {
                val updated = matchedCustomer.copy(
                    fullName = cleanName,
                    mobileNumber = cleanMobile,
                    whatsappNumber = input.whatsappNumber.trim(),
                    address = input.address.trim(),
                    updatedAt = now
                )
                dao.updateCustomer(updated)
                updated
            } else {
                val code = generateNextCustomerCode()
                val created = CustomerEntity(
                    customerCode = code,
                    fullName = cleanName,
                    mobileNumber = cleanMobile,
                    whatsappNumber = input.whatsappNumber.trim(),
                    address = input.address.trim(),
                    createdAt = now,
                    updatedAt = now
                )
                val id = dao.insertCustomer(created)
                created.copy(id = id)
            }

            val matchedVehicle = when {
                input.existingVehicleId != null -> dao.getVehicleById(input.existingVehicleId)
                cleanPlate.isNotBlank() -> dao.findVehicleForCustomerByPlate(savedCustomer.id, cleanPlate)
                else -> dao.findVehicleForCustomerByModel(
                    savedCustomer.id,
                    input.bikeBrand.trim(),
                    input.bikeModel.trim()
                )
            }

            val savedVehicle = if (matchedVehicle != null && matchedVehicle.customerId == savedCustomer.id) {
                val updated = matchedVehicle.copy(
                    registrationNumber = cleanPlate,
                    numberPlate = cleanPlate,
                    brand = input.bikeBrand.trim(),
                    model = input.bikeModel.trim(),
                    variant = "",
                    lastKmReading = input.kmReading,
                    lastServiceDate = input.serviceDate,
                    nextServiceReminderDate = input.nextServiceReminderDate,
                    updatedAt = now
                )
                dao.updateVehicle(updated)
                updated
            } else {
                val created = VehicleEntity(
                    customerId = savedCustomer.id,
                    registrationNumber = cleanPlate,
                    numberPlate = cleanPlate,
                    brand = input.bikeBrand.trim(),
                    model = input.bikeModel.trim(),
                    variant = "",
                    lastKmReading = input.kmReading,
                    lastServiceDate = input.serviceDate,
                    nextServiceReminderDate = input.nextServiceReminderDate,
                    updatedAt = now
                )
                val vid = dao.insertVehicle(created)
                created.copy(id = vid)
            }

            savedCustomer to savedVehicle
        }
    }

    suspend fun deleteCustomer(customerId: Long) {
        dao.deleteCustomerById(customerId)
    }

    suspend fun saveNewInvoice(
        invoiceNumber: String,
        invoiceDate: Long,
        customerVehicle: BillingCustomerVehicleInput,
        parts: List<BillingPartInput>,
        services: List<BillingServiceInput>,
        discountPaise: Long,
        initialPaymentPaise: Long,
        initialPaymentMethod: PaymentMethod,
        initialPaymentNote: String,
        notes: String
    ): Long {
        val cleanInvoiceNo = invoiceNumber.trim().uppercase()
        require(cleanInvoiceNo.isNotBlank()) { "Invoice number cannot be empty." }
        require(parts.isNotEmpty() || services.isNotEmpty()) {
            "Add at least one part or service before saving."
        }
        require(discountPaise >= 0L) { "Discount cannot be negative." }
        require(initialPaymentPaise >= 0L) { "Paid amount cannot be negative." }

        val partEntities = parts.map { p ->
            require(p.partName.isNotBlank()) { "Part name cannot be empty." }
            require(p.quantity > 0) { "Quantity for ${p.partName} must be at least 1." }
            require(p.purchasePricePaise >= 0L) { "Purchase price cannot be negative." }
            require(p.sellingPricePaise >= 0L) { "Selling price cannot be negative." }
            val lineTotal = MoneyUtils.calculatePartTotalPaise(p.quantity, p.sellingPricePaise)
            InvoicePartEntity(
                invoiceId = 0L,
                partName = p.partName.trim(),
                partDescription = p.partDescription.trim(),
                quantity = p.quantity,
                purchasePricePaise = p.purchasePricePaise,
                sellingPricePaise = p.sellingPricePaise,
                totalPricePaise = lineTotal,
                isCustomItem = p.isCustomItem
            )
        }

        val serviceEntities = services.map { s ->
            require(s.serviceName.isNotBlank()) { "Service name cannot be empty." }
            require(s.pricePaise >= 0L) { "Service price cannot be negative." }
            InvoiceLabourEntity(
                invoiceId = 0L,
                category = s.serviceName.trim(),
                description = s.workDescription.trim(),
                chargePaise = s.pricePaise
            )
        }

        val rawSubtotal = partEntities.sumOf { it.totalPricePaise } + serviceEntities.sumOf { it.chargePaise }
        require(discountPaise <= rawSubtotal) { "Discount cannot exceed subtotal." }
        val grandTotal = rawSubtotal - discountPaise
        require(initialPaymentPaise <= grandTotal) {
            "Paid amount cannot exceed Grand Total (${MoneyUtils.formatInr(grandTotal)})."
        }

        val calc = MoneyUtils.calculateBill(
            partTotalsPaise = partEntities.map { it.totalPricePaise },
            labourChargesPaise = serviceEntities.map { it.chargePaise },
            rawDiscountPaise = discountPaise,
            rawPaidPaise = initialPaymentPaise
        )

        return database.withTransaction {
            if (dao.countInvoicesWithNumber(cleanInvoiceNo) > 0) {
                throw IllegalArgumentException("Invoice number $cleanInvoiceNo already exists.")
            }
            val (customer, vehicle) = saveCustomerAndVehicle(customerVehicle)
            val now = System.currentTimeMillis()
            val invoiceEntity = InvoiceEntity(
                invoiceNumber = cleanInvoiceNo,
                invoiceDate = invoiceDate,
                customerId = customer.id,
                vehicleId = vehicle.id,
                customerCode = customer.customerCode,
                customerName = customer.fullName,
                customerMobile = customer.mobileNumber,
                customerWhatsapp = customer.whatsappNumber,
                customerAddress = customer.address,
                bikeBrand = vehicle.brand,
                bikeModel = vehicle.model,
                bikeVariant = "",
                vehicleRegNumber = "",
                vehicleNumberPlate = vehicle.numberPlate,
                kmReading = customerVehicle.kmReading,
                serviceDate = customerVehicle.serviceDate,
                nextServiceReminderDate = customerVehicle.nextServiceReminderDate,
                partsTotalPaise = calc.partsTotalPaise,
                labourTotalPaise = calc.labourTotalPaise,
                subtotalPaise = calc.subtotalPaise,
                discountPaise = calc.discountPaise,
                grandTotalPaise = calc.grandTotalPaise,
                paidAmountPaise = calc.paidAmountPaise,
                remainingDuePaise = calc.remainingDuePaise,
                paymentStatus = calc.paymentStatus,
                notes = notes.trim(),
                createdAt = now,
                updatedAt = now
            )

            val initialPayment = if (calc.paidAmountPaise > 0L) {
                PaymentEntity(
                    invoiceId = 0L,
                    amountPaise = calc.paidAmountPaise,
                    paymentDate = invoiceDate,
                    paymentMethod = initialPaymentMethod,
                    referenceNote = initialPaymentNote.trim().ifBlank { "Payment at billing" }
                )
            } else {
                null
            }

            // Save Udhari entry separately in udhari_records if any remaining balance exists
            val udhariRecord = if (calc.remainingDuePaise > 0L) {
                UdhariRecordEntity(
                    invoiceId = 0L,
                    invoiceNumber = cleanInvoiceNo,
                    customerId = customer.id,
                    customerName = customer.fullName,
                    customerMobile = customer.mobileNumber,
                    vehicleNumberPlate = vehicle.numberPlate,
                    bikeDetails = "${vehicle.brand} ${vehicle.model}".trim(),
                    description = buildInvoiceItemsSummary(partEntities, serviceEntities),
                    totalUdhariPaise = calc.grandTotalPaise,
                    paidAgainstUdhariPaise = calc.paidAmountPaise,
                    balanceUdhariPaise = calc.remainingDuePaise,
                    status = if (calc.paidAmountPaise > 0L) "PARTIAL" else "PENDING",
                    udhariDate = invoiceDate,
                    notes = notes.trim(),
                    updatedAt = now
                )
            } else {
                null
            }

            // Save Paid entry separately in paid_records if any payment was received
            val paidRecord = if (calc.paidAmountPaise > 0L) {
                PaidRecordEntity(
                    invoiceId = 0L,
                    udhariId = null,
                    invoiceNumber = cleanInvoiceNo,
                    customerName = customer.fullName,
                    customerMobile = customer.mobileNumber,
                    vehicleNumberPlate = vehicle.numberPlate,
                    description = buildInvoiceItemsSummary(partEntities, serviceEntities),
                    amountPaidPaise = calc.paidAmountPaise,
                    paymentMethod = initialPaymentMethod,
                    paidDate = invoiceDate,
                    referenceNote = initialPaymentNote.trim().ifBlank { "Payment at billing" },
                    sourceType = if (calc.remainingDuePaise == 0L) "INVOICE_FULL" else "INVOICE_PARTIAL"
                )
            } else {
                null
            }

            val newId = dao.createInvoiceWithChildren(
                invoice = invoiceEntity,
                parts = partEntities,
                labours = serviceEntities,
                initialPayment = initialPayment,
                udhariRecord = udhariRecord,
                paidRecord = paidRecord
            )
            syncDailySalesRecordsLocked()
            newId
        }
    }

    suspend fun updateExistingInvoice(
        invoiceId: Long,
        invoiceNumber: String,
        invoiceDate: Long,
        customerVehicle: BillingCustomerVehicleInput,
        parts: List<BillingPartInput>,
        services: List<BillingServiceInput>,
        discountPaise: Long,
        notes: String
    ) {
        val cleanInvoiceNo = invoiceNumber.trim().uppercase()
        require(cleanInvoiceNo.isNotBlank()) { "Invoice number cannot be empty." }
        require(parts.isNotEmpty() || services.isNotEmpty()) {
            "Add at least one part or service before saving."
        }
        require(discountPaise >= 0L) { "Discount cannot be negative." }

        val partEntities = parts.map { p ->
            require(p.partName.isNotBlank()) { "Part name cannot be empty." }
            require(p.quantity > 0) { "Quantity for ${p.partName} must be at least 1." }
            require(p.purchasePricePaise >= 0L) { "Purchase price cannot be negative." }
            require(p.sellingPricePaise >= 0L) { "Selling price cannot be negative." }
            InvoicePartEntity(
                invoiceId = invoiceId,
                partName = p.partName.trim(),
                partDescription = p.partDescription.trim(),
                quantity = p.quantity,
                purchasePricePaise = p.purchasePricePaise,
                sellingPricePaise = p.sellingPricePaise,
                totalPricePaise = MoneyUtils.calculatePartTotalPaise(p.quantity, p.sellingPricePaise),
                isCustomItem = p.isCustomItem
            )
        }

        val serviceEntities = services.map { s ->
            require(s.serviceName.isNotBlank()) { "Service name cannot be empty." }
            require(s.pricePaise >= 0L) { "Service price cannot be negative." }
            InvoiceLabourEntity(
                invoiceId = invoiceId,
                category = s.serviceName.trim(),
                description = s.workDescription.trim(),
                chargePaise = s.pricePaise
            )
        }

        val rawSubtotal = partEntities.sumOf { it.totalPricePaise } + serviceEntities.sumOf { it.chargePaise }
        require(discountPaise <= rawSubtotal) { "Discount cannot exceed subtotal." }
        val newGrandTotal = rawSubtotal - discountPaise

        database.withTransaction {
            val existing = dao.getInvoiceFullOnce(invoiceId)
                ?: throw IllegalArgumentException("Invoice not found.")
            if (dao.countInvoicesWithNumber(cleanInvoiceNo, excludeId = invoiceId) > 0) {
                throw IllegalArgumentException("Invoice number $cleanInvoiceNo already exists.")
            }

            val existingPaid = existing.payments.sumOf { it.amountPaise }
            require(existingPaid <= newGrandTotal) {
                "Grand Total (${MoneyUtils.formatInr(newGrandTotal)}) cannot be less than already paid amount (${MoneyUtils.formatInr(existingPaid)})."
            }

            val (customer, vehicle) = saveCustomerAndVehicle(customerVehicle)
            val calc = MoneyUtils.calculateBill(
                partTotalsPaise = partEntities.map { it.totalPricePaise },
                labourChargesPaise = serviceEntities.map { it.chargePaise },
                rawDiscountPaise = discountPaise,
                rawPaidPaise = existingPaid
            )

            val now = System.currentTimeMillis()
            val updatedInvoice = existing.invoice.copy(
                invoiceNumber = cleanInvoiceNo,
                invoiceDate = invoiceDate,
                customerId = customer.id,
                vehicleId = vehicle.id,
                customerCode = customer.customerCode,
                customerName = customer.fullName,
                customerMobile = customer.mobileNumber,
                customerWhatsapp = customer.whatsappNumber,
                customerAddress = customer.address,
                bikeBrand = vehicle.brand,
                bikeModel = vehicle.model,
                bikeVariant = "",
                vehicleRegNumber = "",
                vehicleNumberPlate = vehicle.numberPlate,
                kmReading = customerVehicle.kmReading,
                serviceDate = customerVehicle.serviceDate,
                nextServiceReminderDate = customerVehicle.nextServiceReminderDate,
                partsTotalPaise = calc.partsTotalPaise,
                labourTotalPaise = calc.labourTotalPaise,
                subtotalPaise = calc.subtotalPaise,
                discountPaise = calc.discountPaise,
                grandTotalPaise = calc.grandTotalPaise,
                paidAmountPaise = calc.paidAmountPaise,
                remainingDuePaise = calc.remainingDuePaise,
                paymentStatus = calc.paymentStatus,
                notes = notes.trim(),
                updatedAt = now
            )
            dao.updateInvoiceWithChildren(updatedInvoice, partEntities, serviceEntities)

            // Sync separate Udhari record if linked or due exists
            val existingUdhari = dao.getUdhariForInvoice(invoiceId)
            if (existingUdhari != null) {
                dao.updateUdhariRecord(
                    existingUdhari.copy(
                        invoiceNumber = cleanInvoiceNo,
                        customerName = customer.fullName,
                        customerMobile = customer.mobileNumber,
                        vehicleNumberPlate = vehicle.numberPlate,
                        bikeDetails = "${vehicle.brand} ${vehicle.model}".trim(),
                        totalUdhariPaise = calc.grandTotalPaise,
                        paidAgainstUdhariPaise = calc.paidAmountPaise,
                        balanceUdhariPaise = calc.remainingDuePaise,
                        status = when {
                            calc.remainingDuePaise <= 0L -> "SETTLED"
                            calc.paidAmountPaise > 0L -> "PARTIAL"
                            else -> "PENDING"
                        },
                        updatedAt = now
                    )
                )
            } else if (calc.remainingDuePaise > 0L) {
                dao.insertUdhariRecord(
                    UdhariRecordEntity(
                        invoiceId = invoiceId,
                        invoiceNumber = cleanInvoiceNo,
                        customerId = customer.id,
                        customerName = customer.fullName,
                        customerMobile = customer.mobileNumber,
                        vehicleNumberPlate = vehicle.numberPlate,
                        bikeDetails = "${vehicle.brand} ${vehicle.model}".trim(),
                        description = buildInvoiceItemsSummary(partEntities, serviceEntities),
                        totalUdhariPaise = calc.grandTotalPaise,
                        paidAgainstUdhariPaise = calc.paidAmountPaise,
                        balanceUdhariPaise = calc.remainingDuePaise,
                        status = if (calc.paidAmountPaise > 0L) "PARTIAL" else "PENDING",
                        udhariDate = invoiceDate,
                        notes = notes.trim(),
                        updatedAt = now
                    )
                )
            }
            syncDailySalesRecordsLocked()
        }
    }

    /**
     * Appends a new payment record to the invoice, records it in paid_records, and updates udhari_records.
     */
    suspend fun recordPayment(
        invoiceId: Long,
        amountPaise: Long,
        paymentMethod: PaymentMethod,
        paymentDate: Long = System.currentTimeMillis(),
        referenceNote: String = ""
    ) {
        require(amountPaise > 0L) { "Payment amount must be greater than zero." }
        database.withTransaction {
            val full = dao.getInvoiceFullOnce(invoiceId)
                ?: throw IllegalArgumentException("Invoice not found.")
            val invoice = full.invoice
            val currentPaid = full.payments.sumOf { it.amountPaise }
            val currentDue = (invoice.grandTotalPaise - currentPaid).coerceAtLeast(0L)
            require(currentDue > 0L) { "This invoice is already fully paid." }
            require(amountPaise <= currentDue) {
                "Payment (${MoneyUtils.formatInr(amountPaise)}) exceeds remaining due (${MoneyUtils.formatInr(currentDue)})."
            }

            dao.insertPayment(
                PaymentEntity(
                    invoiceId = invoiceId,
                    amountPaise = amountPaise,
                    paymentDate = paymentDate,
                    paymentMethod = paymentMethod,
                    referenceNote = referenceNote.trim()
                )
            )

            val newPaid = currentPaid + amountPaise
            val newDue = (invoice.grandTotalPaise - newPaid).coerceAtLeast(0L)
            val newStatus = MoneyUtils.determinePaymentStatus(invoice.grandTotalPaise, newPaid)
            val now = System.currentTimeMillis()

            dao.updateInvoice(
                invoice.copy(
                    paidAmountPaise = newPaid,
                    remainingDuePaise = newDue,
                    paymentStatus = newStatus,
                    updatedAt = now
                )
            )

            // Save in dedicated paid_records table
            dao.insertPaidRecord(
                PaidRecordEntity(
                    invoiceId = invoiceId,
                    udhariId = null,
                    invoiceNumber = invoice.invoiceNumber,
                    customerName = invoice.customerName,
                    customerMobile = invoice.customerMobile,
                    vehicleNumberPlate = invoice.vehicleNumberPlate,
                    description = "Invoice payment (${invoice.bikeBrand} ${invoice.bikeModel})".trim(),
                    amountPaidPaise = amountPaise,
                    paymentMethod = paymentMethod,
                    paidDate = paymentDate,
                    referenceNote = referenceNote.trim(),
                    sourceType = if (newDue == 0L) "INVOICE_FULL" else "INVOICE_PARTIAL"
                )
            )

            // Update linked udhari_records row if present
            dao.getUdhariForInvoice(invoiceId)?.let { udhari ->
                dao.updateUdhariRecord(
                    udhari.copy(
                        paidAgainstUdhariPaise = newPaid,
                        balanceUdhariPaise = newDue,
                        status = when {
                            newDue <= 0L -> "SETTLED"
                            newPaid > 0L -> "PARTIAL"
                            else -> "PENDING"
                        },
                        updatedAt = now
                    )
                )
            }
            syncDailySalesRecordsLocked()
        }
    }

    /**
     * Adds a standalone Udhari (Credit) record directly into udhari_records.
     */
    suspend fun addStandaloneUdhari(input: StandaloneUdhariInput): Long {
        require(input.customerName.isNotBlank()) { "Customer name is required." }
        require(input.customerMobile.filter { it.isDigit() }.length >= 7) { "Valid mobile number is required." }
        require(input.amountPaise > 0L) { "Udhari amount must be greater than zero." }
        val now = System.currentTimeMillis()
        return dao.insertUdhariRecord(
            UdhariRecordEntity(
                invoiceId = null,
                invoiceNumber = "",
                customerId = null,
                customerName = input.customerName.trim(),
                customerMobile = input.customerMobile.trim(),
                vehicleNumberPlate = input.vehicleNumberPlate.trim().uppercase(),
                bikeDetails = input.bikeDetails.trim(),
                description = input.description.trim().ifBlank { "Workshop Udhari" },
                totalUdhariPaise = input.amountPaise,
                paidAgainstUdhariPaise = 0L,
                balanceUdhariPaise = input.amountPaise,
                status = "PENDING",
                udhariDate = input.udhariDate,
                notes = input.notes.trim(),
                updatedAt = now
            )
        )
    }

    /**
     * Records a payment directly against an Udhari record (delegates to invoice payment if linked,
     * otherwise updates the standalone Udhari record and logs in paid_records).
     */
    suspend fun recordUdhariPayment(
        udhariId: Long,
        amountPaise: Long,
        paymentMethod: PaymentMethod,
        paymentDate: Long = System.currentTimeMillis(),
        referenceNote: String = ""
    ) {
        require(amountPaise > 0L) { "Payment amount must be greater than zero." }
        val udhari = dao.getUdhariById(udhariId) ?: throw IllegalArgumentException("Udhari record not found.")
        if (udhari.invoiceId != null) {
            recordPayment(
                invoiceId = udhari.invoiceId,
                amountPaise = amountPaise,
                paymentMethod = paymentMethod,
                paymentDate = paymentDate,
                referenceNote = referenceNote.ifBlank { "Udhari settlement" }
            )
            return
        }

        require(udhari.balanceUdhariPaise > 0L) { "This Udhari is already settled." }
        require(amountPaise <= udhari.balanceUdhariPaise) {
            "Payment exceeds remaining Udhari balance (${MoneyUtils.formatInr(udhari.balanceUdhariPaise)})."
        }

        database.withTransaction {
            val newPaid = udhari.paidAgainstUdhariPaise + amountPaise
            val newBalance = (udhari.totalUdhariPaise - newPaid).coerceAtLeast(0L)
            dao.updateUdhariRecord(
                udhari.copy(
                    paidAgainstUdhariPaise = newPaid,
                    balanceUdhariPaise = newBalance,
                    status = if (newBalance <= 0L) "SETTLED" else "PARTIAL",
                    updatedAt = System.currentTimeMillis()
                )
            )
            dao.insertPaidRecord(
                PaidRecordEntity(
                    invoiceId = null,
                    udhariId = udhariId,
                    invoiceNumber = "",
                    customerName = udhari.customerName,
                    customerMobile = udhari.customerMobile,
                    vehicleNumberPlate = udhari.vehicleNumberPlate,
                    description = "Udhari payment: ${udhari.description}",
                    amountPaidPaise = amountPaise,
                    paymentMethod = paymentMethod,
                    paidDate = paymentDate,
                    referenceNote = referenceNote.trim(),
                    sourceType = "UDHARI_SETTLEMENT"
                )
            )
            syncDailySalesRecordsLocked()
        }
    }

    suspend fun deleteUdhariRecord(udhariId: Long) {
        dao.deleteUdhariRecordById(udhariId)
    }

    suspend fun deletePaidRecord(paidId: Long) {
        database.withTransaction {
            dao.deletePaidRecordById(paidId)
            syncDailySalesRecordsLocked()
        }
    }

    suspend fun deleteInvoice(invoiceId: Long) {
        val existing = dao.getInvoiceFullOnce(invoiceId)
        database.withTransaction {
            dao.deleteUdhariForInvoice(invoiceId)
            dao.deletePaidRecordsForInvoice(invoiceId)
            dao.deleteInvoiceById(invoiceId)
            syncDailySalesRecordsLocked()
        }
        existing?.invoice?.pdfFilePath?.takeIf { it.isNotBlank() }?.let { path ->
            runCatching { File(path).delete() }
        }
    }

    suspend fun ensureDailySalesSynced() {
        database.withTransaction {
            syncDailySalesRecordsLocked()
        }
    }

    private suspend fun syncDailySalesRecordsLocked() {
        val invoices = dao.getAllInvoicesOnce()
        val paidRecords = dao.getAllPaidRecordsOnce()
        val summaries = DailySalesCalculator.buildDailyRecords(
            invoices = invoices,
            paidRecords = paidRecords
        )
        dao.replaceDailySalesRecords(summaries)
    }

    suspend fun updateInvoicePdfMetadata(invoiceId: Long, pdfPath: String, generatedAt: Long) {
        dao.updateInvoicePdfInfo(invoiceId, pdfPath, generatedAt, System.currentTimeMillis())
    }

    suspend fun exportFullSnapshot(): FullBackupSnapshot {
        return FullBackupSnapshot(
            workshopProfile = dao.getWorkshopProfileOnce(),
            customers = dao.getAllCustomersOnce(),
            vehicles = dao.getAllVehiclesOnce(),
            invoices = dao.getAllInvoicesOnce(),
            parts = dao.getAllPartsOnce(),
            labours = dao.getAllLaboursOnce(),
            payments = dao.getAllPaymentsOnce(),
            udhariRecords = dao.getAllUdhariRecordsOnce(),
            paidRecords = dao.getAllPaidRecordsOnce(),
            dailySalesRecords = dao.getAllDailySalesRecordsOnce()
        )
    }

    suspend fun restoreFullSnapshot(snapshot: FullBackupSnapshot) {
        database.withTransaction {
            dao.restoreSnapshot(snapshot)
            syncDailySalesRecordsLocked()
        }
    }

    private fun buildInvoiceItemsSummary(
        parts: List<InvoicePartEntity>,
        services: List<InvoiceLabourEntity>
    ): String {
        val partsStr = parts.joinToString(", ") { "${it.partName}×${it.quantity}" }
        val srvStr = services.joinToString(", ") { it.category }
        return listOf(srvStr, partsStr).filter { it.isNotBlank() }.joinToString(" | ")
            .ifBlank { "Bike Workshop Service" }
    }
}

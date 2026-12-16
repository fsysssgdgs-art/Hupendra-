package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.backup.BackupManager
import com.example.data.local.BillingCustomerVehicleInput
import com.example.data.local.BillingPartInput
import com.example.data.local.BillingServiceInput
import com.example.data.local.CustomerWithVehicles
import com.example.data.local.DailySalesRecordEntity
import com.example.data.local.DashboardStats
import com.example.data.local.FullBackupSnapshot
import com.example.data.local.GearUpDatabase
import com.example.data.local.GearUpRepository
import com.example.data.local.InvoiceFullRecord
import com.example.data.local.PaidRecordEntity
import com.example.data.local.PaymentMethod
import com.example.data.local.StandaloneUdhariInput
import com.example.data.local.UdhariRecordEntity
import com.example.data.local.VehicleEntity
import com.example.data.local.WorkshopProfileEntity
import com.example.pdf.InvoicePdfGenerator
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LanguagePreferences
import com.example.ui.i18n.stringsFor
import com.example.util.BillCalculationResult
import com.example.util.DateUtils
import com.example.util.MoneyUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class BillingPartDraft(
    val localId: String = UUID.randomUUID().toString(),
    val partName: String = "",
    val quantityText: String = "1",
    val sellingPriceText: String = ""
) {
    val quantity: Int get() = quantityText.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
    val sellingPricePaise: Long get() = MoneyUtils.parseRupeesToPaise(sellingPriceText) ?: 0L
    val totalPricePaise: Long get() = MoneyUtils.calculatePartTotalPaise(quantity, sellingPricePaise)
}

data class BillingServiceDraft(
    val localId: String = UUID.randomUUID().toString(),
    val serviceName: String = "",
    val workDescription: String = "",
    val priceText: String = ""
) {
    val pricePaise: Long get() = MoneyUtils.parseRupeesToPaise(priceText) ?: 0L
}

data class BillingFormState(
    val editingInvoiceId: Long? = null,
    val invoiceNumber: String = "",
    val invoiceDate: Long = System.currentTimeMillis(),
    val selectedCustomerId: Long? = null,
    val selectedCustomerCode: String = "",
    val selectedVehicleId: Long? = null,
    val customerName: String = "",
    val mobileNumber: String = "",
    val whatsappNumber: String = "",
    val address: String = "",
    val vehicleNumberPlate: String = "",
    val bikeBrand: String = "",
    val bikeModel: String = "",
    val kmReadingText: String = "",
    val serviceDate: Long = System.currentTimeMillis(),
    val nextServiceReminderDate: Long? = null,
    val parts: List<BillingPartDraft> = emptyList(),
    val services: List<BillingServiceDraft> = listOf(BillingServiceDraft()),
    val discountText: String = "",
    val initialPaymentText: String = "",
    val initialPaymentMethod: PaymentMethod = PaymentMethod.CASH,
    val initialPaymentNote: String = "",
    val existingPaidPaiseForEdit: Long = 0L,
    val notes: String = "",
    val isSaving: Boolean = false,
    val validationError: String? = null
) {
    val calculation: BillCalculationResult
        get() {
            val partTotals = parts.map { it.totalPricePaise }
            val serviceCharges = services.map { it.pricePaise }
            val discountPaise = MoneyUtils.parseRupeesToPaise(discountText) ?: 0L
            val paidPaise = if (editingInvoiceId != null) {
                existingPaidPaiseForEdit
            } else {
                MoneyUtils.parseRupeesToPaise(initialPaymentText) ?: 0L
            }
            return MoneyUtils.calculateBill(
                partTotalsPaise = partTotals,
                labourChargesPaise = serviceCharges,
                rawDiscountPaise = discountPaise,
                rawPaidPaise = paidPaise
            )
        }
}

sealed interface UiEvent {
    data class ShowMessage(val message: String, val isError: Boolean = false) : UiEvent
}

class GearUpViewModel(
    application: Application,
    private val repository: GearUpRepository
) : AndroidViewModel(application) {

    val workshopProfile: StateFlow<WorkshopProfileEntity?> = repository.workshopProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val dashboardStats: StateFlow<DashboardStats> = repository.dashboardStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    val allInvoices: StateFlow<List<InvoiceFullRecord>> = repository.allInvoices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customersWithVehicles: StateFlow<List<CustomerWithVehicles>> = repository.customersWithVehicles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUdhariRecords: StateFlow<List<UdhariRecordEntity>> = repository.allUdhariRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPaidRecords: StateFlow<List<PaidRecordEntity>> = repository.allPaidRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDailySalesRecords: StateFlow<List<DailySalesRecordEntity>> = repository.allDailySalesRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _language = MutableStateFlow(LanguagePreferences.getLanguage(application))
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val currentStrings: AppStrings
        get() = stringsFor(_language.value)

    private val _billingState = MutableStateFlow(BillingFormState())
    val billingState: StateFlow<BillingFormState> = _billingState.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureDailySalesSynced()
            if (_billingState.value.invoiceNumber.isBlank()) {
                val invNo = repository.generateNextInvoiceNumber()
                _billingState.update { it.copy(invoiceNumber = invNo) }
            }
        }
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                val millisUntilMidnight = (DateUtils.endOfDayMillis(now) - now + 100L).coerceIn(1_000L, 30_000L)
                delay(millisUntilMidnight)
                refreshCurrentDate()
            }
        }
    }

    fun refreshCurrentDate() {
        val changed = repository.refreshCurrentDate()
        if (changed) {
            viewModelScope.launch {
                repository.ensureDailySalesSynced()
            }
        }
    }

    fun setLanguage(lang: AppLanguage) {
        LanguagePreferences.setLanguage(getApplication(), lang)
        _language.value = lang
    }

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.ENGLISH) AppLanguage.HINDI else AppLanguage.ENGLISH
        setLanguage(next)
    }

    fun observeCustomer(customerId: Long): Flow<CustomerWithVehicles?> =
        repository.observeCustomer(customerId)

    fun observeCustomerInvoices(customerId: Long): Flow<List<InvoiceFullRecord>> =
        repository.observeCustomerInvoices(customerId)

    fun observeInvoice(invoiceId: Long): Flow<InvoiceFullRecord?> =
        repository.observeInvoice(invoiceId)

    fun emitMessage(message: String, isError: Boolean = false) {
        viewModelScope.launch {
            _events.emit(UiEvent.ShowMessage(message, isError))
        }
    }

    // Workshop Settings
    fun saveWorkshopProfile(profile: WorkshopProfileEntity) {
        viewModelScope.launch {
            try {
                repository.saveWorkshopProfile(profile)
                _events.emit(UiEvent.ShowMessage(currentStrings.msgProfileSaved))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Failed to save workshop profile.", isError = true))
            }
        }
    }

    suspend fun copyLogoToInternalStorage(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val context = getApplication<Application>()
            val logosDir = File(context.filesDir, "logos").apply { mkdirs() }
            val dest = File(logosDir, "workshop_logo_${System.currentTimeMillis()}.png")
            logosDir.listFiles()?.forEach { old ->
                if (old.name != dest.name) old.delete()
            }
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            dest.absolutePath
        }.getOrNull()
    }

    // Billing Form Management
    fun startNewBilling(
        preselectedCustomer: CustomerWithVehicles? = null,
        preselectedVehicle: VehicleEntity? = null
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val invNo = repository.generateNextInvoiceNumber(now)
            val cust = preselectedCustomer?.customer
            val veh = preselectedVehicle ?: preselectedCustomer?.vehicles?.firstOrNull()
            _billingState.value = BillingFormState(
                editingInvoiceId = null,
                invoiceNumber = invNo,
                invoiceDate = now,
                selectedCustomerId = cust?.id,
                selectedCustomerCode = cust?.customerCode ?: "",
                selectedVehicleId = veh?.id,
                customerName = cust?.fullName ?: "",
                mobileNumber = cust?.mobileNumber ?: "",
                whatsappNumber = cust?.whatsappNumber ?: "",
                address = cust?.address ?: "",
                vehicleNumberPlate = veh?.numberPlate ?: "",
                bikeBrand = veh?.brand ?: "",
                bikeModel = veh?.model ?: "",
                kmReadingText = veh?.lastKmReading?.takeIf { it > 0 }?.toString() ?: "",
                serviceDate = now,
                nextServiceReminderDate = null,
                parts = emptyList(),
                services = listOf(BillingServiceDraft())
            )
        }
    }

    fun loadInvoiceForEditing(invoiceId: Long) {
        viewModelScope.launch {
            val record = repository.getInvoiceOnce(invoiceId)
            if (record == null) {
                _events.emit(UiEvent.ShowMessage("Invoice not found.", isError = true))
                return@launch
            }
            val inv = record.invoice
            _billingState.value = BillingFormState(
                editingInvoiceId = inv.id,
                invoiceNumber = inv.invoiceNumber,
                invoiceDate = inv.invoiceDate,
                selectedCustomerId = inv.customerId,
                selectedCustomerCode = inv.customerCode,
                selectedVehicleId = inv.vehicleId,
                customerName = inv.customerName,
                mobileNumber = inv.customerMobile,
                whatsappNumber = inv.customerWhatsapp,
                address = inv.customerAddress,
                vehicleNumberPlate = inv.vehicleNumberPlate.ifBlank { inv.vehicleRegNumber },
                bikeBrand = inv.bikeBrand,
                bikeModel = inv.bikeModel,
                kmReadingText = inv.kmReading.toString(),
                serviceDate = inv.serviceDate,
                nextServiceReminderDate = inv.nextServiceReminderDate,
                parts = record.parts.map { p ->
                    BillingPartDraft(
                        partName = p.partName,
                        quantityText = p.quantity.toString(),
                        sellingPriceText = MoneyUtils.paiseToEditableString(p.sellingPricePaise)
                    )
                },
                services = record.labours.map { s ->
                    BillingServiceDraft(
                        serviceName = s.category,
                        workDescription = s.description,
                        priceText = MoneyUtils.paiseToEditableString(s.chargePaise)
                    )
                },
                discountText = MoneyUtils.paiseToEditableString(inv.discountPaise),
                existingPaidPaiseForEdit = inv.paidAmountPaise,
                notes = inv.notes
            )
        }
    }

    fun applyCustomerAndVehicleSelection(
        customerWithVehicles: CustomerWithVehicles,
        vehicle: VehicleEntity?
    ) {
        val cust = customerWithVehicles.customer
        val veh = vehicle ?: customerWithVehicles.vehicles.firstOrNull()
        _billingState.update { state ->
            state.copy(
                selectedCustomerId = cust.id,
                selectedCustomerCode = cust.customerCode,
                selectedVehicleId = veh?.id,
                customerName = cust.fullName,
                mobileNumber = cust.mobileNumber,
                whatsappNumber = cust.whatsappNumber,
                address = cust.address,
                vehicleNumberPlate = veh?.numberPlate ?: "",
                bikeBrand = veh?.brand ?: "",
                bikeModel = veh?.model ?: "",
                kmReadingText = veh?.lastKmReading?.takeIf { it > 0 }?.toString() ?: "",
                validationError = null
            )
        }
    }

    fun clearSelectedCustomer() {
        _billingState.update {
            it.copy(
                selectedCustomerId = null,
                selectedCustomerCode = "",
                selectedVehicleId = null
            )
        }
    }

    fun updateBillingField(transform: (BillingFormState) -> BillingFormState) {
        _billingState.update { transform(it).copy(validationError = null) }
    }

    fun addPartRow() {
        _billingState.update { state ->
            state.copy(
                parts = state.parts + BillingPartDraft(),
                validationError = null
            )
        }
    }

    fun updatePartRow(localId: String, transform: (BillingPartDraft) -> BillingPartDraft) {
        _billingState.update { state ->
            state.copy(
                parts = state.parts.map { if (it.localId == localId) transform(it) else it },
                validationError = null
            )
        }
    }

    fun removePartRow(localId: String) {
        _billingState.update { state ->
            state.copy(
                parts = state.parts.filterNot { it.localId == localId },
                validationError = null
            )
        }
    }

    fun addServiceRow() {
        _billingState.update { state ->
            state.copy(
                services = state.services + BillingServiceDraft(),
                validationError = null
            )
        }
    }

    fun updateServiceRow(localId: String, transform: (BillingServiceDraft) -> BillingServiceDraft) {
        _billingState.update { state ->
            state.copy(
                services = state.services.map { if (it.localId == localId) transform(it) else it },
                validationError = null
            )
        }
    }

    fun removeServiceRow(localId: String) {
        _billingState.update { state ->
            state.copy(
                services = state.services.filterNot { it.localId == localId },
                validationError = null
            )
        }
    }

    fun saveBillingInvoice(generatePdfAfterSave: Boolean, onSuccess: (Long, File?) -> Unit) {
        val state = _billingState.value
        if (state.isSaving) return

        val error = validateBillingForm(state)
        if (error != null) {
            _billingState.update { it.copy(validationError = error) }
            emitMessage(error, isError = true)
            return
        }

        val kmReading = state.kmReadingText.trim().toIntOrNull() ?: 0
        val customerVehicle = BillingCustomerVehicleInput(
            existingCustomerId = state.selectedCustomerId,
            existingVehicleId = state.selectedVehicleId,
            fullName = state.customerName,
            mobileNumber = state.mobileNumber,
            whatsappNumber = state.whatsappNumber,
            address = state.address,
            vehicleNumberPlate = state.vehicleNumberPlate,
            bikeBrand = state.bikeBrand,
            bikeModel = state.bikeModel,
            kmReading = kmReading,
            serviceDate = state.serviceDate,
            nextServiceReminderDate = state.nextServiceReminderDate
        )

        val partsInput = state.parts
            .filter { it.partName.isNotBlank() || it.sellingPricePaise > 0L }
            .map {
                BillingPartInput(
                    partName = it.partName,
                    partDescription = "",
                    quantity = it.quantity,
                    purchasePricePaise = 0L,
                    sellingPricePaise = it.sellingPricePaise,
                    isCustomItem = false
                )
            }

        val servicesInput = state.services
            .filter { it.serviceName.isNotBlank() || it.pricePaise > 0L || it.workDescription.isNotBlank() }
            .map {
                BillingServiceInput(
                    serviceName = it.serviceName,
                    workDescription = it.workDescription,
                    pricePaise = it.pricePaise
                )
            }

        val discountPaise = MoneyUtils.parseRupeesToPaise(state.discountText) ?: 0L
        val initialPayPaise = MoneyUtils.parseRupeesToPaise(state.initialPaymentText) ?: 0L

        viewModelScope.launch {
            _billingState.update { it.copy(isSaving = true, validationError = null) }
            try {
                val savedId = if (state.editingInvoiceId != null) {
                    repository.updateExistingInvoice(
                        invoiceId = state.editingInvoiceId,
                        invoiceNumber = state.invoiceNumber,
                        invoiceDate = state.invoiceDate,
                        customerVehicle = customerVehicle,
                        parts = partsInput,
                        services = servicesInput,
                        discountPaise = discountPaise,
                        notes = state.notes
                    )
                    state.editingInvoiceId
                } else {
                    repository.saveNewInvoice(
                        invoiceNumber = state.invoiceNumber,
                        invoiceDate = state.invoiceDate,
                        customerVehicle = customerVehicle,
                        parts = partsInput,
                        services = servicesInput,
                        discountPaise = discountPaise,
                        initialPaymentPaise = initialPayPaise,
                        initialPaymentMethod = state.initialPaymentMethod,
                        initialPaymentNote = state.initialPaymentNote,
                        notes = state.notes
                    )
                }

                val full = repository.getInvoiceOnce(savedId)
                var generatedPdf: File? = null
                if (generatePdfAfterSave && full != null) {
                    val workshop = repository.getWorkshopProfileOnce()
                    generatedPdf = withContext(Dispatchers.IO) {
                        InvoicePdfGenerator.generateAndSavePdf(getApplication(), full, workshop)
                    }
                    repository.updateInvoicePdfMetadata(
                        savedId,
                        generatedPdf.absolutePath,
                        System.currentTimeMillis()
                    )
                }

                _billingState.update { it.copy(isSaving = false) }
                _events.emit(
                    UiEvent.ShowMessage(
                        if (state.editingInvoiceId != null) currentStrings.msgInvoiceUpdated
                        else currentStrings.msgInvoiceSaved
                    )
                )
                startNewBilling()
                onSuccess(savedId, generatedPdf)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.message ?: "Failed to save invoice."
                _billingState.update { it.copy(isSaving = false, validationError = msg) }
                _events.emit(UiEvent.ShowMessage(msg, isError = true))
            }
        }
    }

    private fun validateBillingForm(state: BillingFormState): String? {
        val s = currentStrings
        if (state.invoiceNumber.isBlank()) return s.errInvoiceNumberReq
        if (state.customerName.isBlank()) return s.errCustomerNameReq
        if (state.mobileNumber.filter { it.isDigit() }.length < 7) {
            return s.errValidMobileReq
        }
        if (state.bikeBrand.isBlank()) return s.errBikeBrandReq
        if (state.bikeModel.isBlank()) return s.errBikeModelReq
        val km = state.kmReadingText.trim()
        if (km.isNotEmpty() && (km.toIntOrNull() == null || km.toInt() < 0)) {
            return "Kilometer reading must be zero or positive."
        }

        val activeParts = state.parts.filter { it.partName.isNotBlank() || it.sellingPricePaise > 0L || it.quantityText != "1" }
        for (p in activeParts) {
            if (p.partName.isBlank()) return s.errPartNameReq
            if (p.quantity <= 0) return s.errPartQtyMin
            if (MoneyUtils.parseRupeesToPaise(p.sellingPriceText) == null) {
                return s.errInvalidPrice
            }
        }

        val activeServices = state.services.filter {
            it.serviceName.isNotBlank() || it.pricePaise > 0L || it.workDescription.isNotBlank()
        }
        for (srv in activeServices) {
            if (srv.serviceName.isBlank()) return s.errServiceNameReq
            if (MoneyUtils.parseRupeesToPaise(srv.priceText) == null) {
                return s.errInvalidPrice
            }
        }

        if (activeParts.isEmpty() && activeServices.isEmpty()) {
            return s.errAddPartOrService
        }

        val parsedDiscount = MoneyUtils.parseRupeesToPaise(state.discountText)
            ?: return s.errInvalidDiscount
        val subtotal = activeParts.sumOf { it.totalPricePaise } + activeServices.sumOf { it.pricePaise }
        if (parsedDiscount > subtotal) {
            return s.errDiscountExceedsSubtotal
        }

        val grandTotal = subtotal - parsedDiscount
        if (state.editingInvoiceId == null) {
            val parsedPaid = MoneyUtils.parseRupeesToPaise(state.initialPaymentText)
                ?: return s.errInvalidPaidAmount
            if (parsedPaid > grandTotal) {
                return s.errPaidExceedsTotal(MoneyUtils.formatInr(grandTotal))
            }
        } else if (state.existingPaidPaiseForEdit > grandTotal) {
            return "Grand Total cannot be less than already paid amount (${MoneyUtils.formatInr(state.existingPaidPaiseForEdit)})."
        }

        return null
    }

    // Invoice Payments
    fun recordAdditionalPayment(
        invoiceId: Long,
        amountText: String,
        method: PaymentMethod,
        note: String,
        paymentDate: Long = System.currentTimeMillis(),
        onDone: () -> Unit = {}
    ) {
        val amountPaise = MoneyUtils.parseRupeesToPaise(amountText)
        if (amountPaise == null || amountPaise <= 0L) {
            emitMessage(currentStrings.errPositiveAmount, isError = true)
            return
        }
        viewModelScope.launch {
            try {
                repository.recordPayment(
                    invoiceId = invoiceId,
                    amountPaise = amountPaise,
                    paymentMethod = method,
                    paymentDate = paymentDate,
                    referenceNote = note
                )
                _events.emit(UiEvent.ShowMessage(currentStrings.msgPaymentRecorded(MoneyUtils.formatInr(amountPaise))))
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Failed to record payment.", isError = true))
            }
        }
    }

    // Standalone Udhari & Settlements
    fun addStandaloneUdhari(
        customerName: String,
        customerMobile: String,
        numberPlate: String,
        bikeDetails: String,
        description: String,
        amountText: String,
        udhariDate: Long = System.currentTimeMillis(),
        notes: String = "",
        onDone: () -> Unit = {}
    ) {
        val amountPaise = MoneyUtils.parseRupeesToPaise(amountText)
        if (amountPaise == null || amountPaise <= 0L) {
            emitMessage(currentStrings.errPositiveAmount, isError = true)
            return
        }
        viewModelScope.launch {
            try {
                repository.addStandaloneUdhari(
                    StandaloneUdhariInput(
                        customerName = customerName,
                        customerMobile = customerMobile,
                        vehicleNumberPlate = numberPlate,
                        bikeDetails = bikeDetails,
                        description = description,
                        amountPaise = amountPaise,
                        udhariDate = udhariDate,
                        notes = notes
                    )
                )
                _events.emit(UiEvent.ShowMessage(currentStrings.msgUdhariSaved(MoneyUtils.formatInr(amountPaise))))
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Failed to add Udhari.", isError = true))
            }
        }
    }

    fun recordUdhariPayment(
        udhariId: Long,
        amountText: String,
        method: PaymentMethod,
        note: String,
        onDone: () -> Unit = {}
    ) {
        val amountPaise = MoneyUtils.parseRupeesToPaise(amountText)
        if (amountPaise == null || amountPaise <= 0L) {
            emitMessage(currentStrings.errPositiveAmount, isError = true)
            return
        }
        viewModelScope.launch {
            try {
                repository.recordUdhariPayment(
                    udhariId = udhariId,
                    amountPaise = amountPaise,
                    paymentMethod = method,
                    referenceNote = note
                )
                _events.emit(UiEvent.ShowMessage(currentStrings.msgUdhariPaid(MoneyUtils.formatInr(amountPaise))))
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Failed to settle Udhari.", isError = true))
            }
        }
    }

    fun deleteUdhariRecord(udhariId: Long) {
        viewModelScope.launch {
            repository.deleteUdhariRecord(udhariId)
            _events.emit(UiEvent.ShowMessage(currentStrings.msgInvoiceDeleted))
        }
    }

    fun deletePaidRecord(paidId: Long) {
        viewModelScope.launch {
            repository.deletePaidRecord(paidId)
            _events.emit(UiEvent.ShowMessage(currentStrings.msgInvoiceDeleted))
        }
    }

    // Customers & Vehicles
    fun saveCustomerAndVehicle(
        input: BillingCustomerVehicleInput,
        onSaved: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val (customer, _) = repository.saveCustomerAndVehicle(input)
                _events.emit(UiEvent.ShowMessage(currentStrings.msgCustomerSaved(customer.fullName)))
                onSaved(customer.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Failed to save customer.", isError = true))
            }
        }
    }

    fun deleteCustomer(customerId: Long) {
        viewModelScope.launch {
            try {
                repository.deleteCustomer(customerId)
                _events.emit(UiEvent.ShowMessage(currentStrings.msgCustomerDeleted))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Failed to delete customer.", isError = true))
            }
        }
    }

    fun deleteInvoice(invoiceId: Long) {
        viewModelScope.launch {
            try {
                repository.deleteInvoice(invoiceId)
                _events.emit(UiEvent.ShowMessage(currentStrings.msgInvoiceDeleted))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Failed to delete invoice.", isError = true))
            }
        }
    }

    // PDF Actions
    fun generateAndSaveInvoicePdf(invoiceId: Long, onReady: (File) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val full = repository.getInvoiceOnce(invoiceId)
                    ?: throw IllegalArgumentException("Invoice not found.")
                val workshop = repository.getWorkshopProfileOnce()
                val file = withContext(Dispatchers.IO) {
                    InvoicePdfGenerator.generateAndSavePdf(getApplication(), full, workshop)
                }
                repository.updateInvoicePdfMetadata(invoiceId, file.absolutePath, System.currentTimeMillis())
                _events.emit(UiEvent.ShowMessage(currentStrings.msgPdfSavedDb))
                onReady(file)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "PDF generation failed.", isError = true))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportPdfToUserUri(invoiceId: Long, targetUri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val full = repository.getInvoiceOnce(invoiceId)
                    ?: throw IllegalArgumentException("Invoice not found.")
                val workshop = repository.getWorkshopProfileOnce()
                val ok = withContext(Dispatchers.IO) {
                    val file = InvoicePdfGenerator.generateAndSavePdf(getApplication(), full, workshop)
                    repository.updateInvoicePdfMetadata(invoiceId, file.absolutePath, System.currentTimeMillis())
                    InvoicePdfGenerator.copyPdfToUri(getApplication(), file, targetUri)
                }
                if (ok) {
                    _events.emit(UiEvent.ShowMessage(currentStrings.msgPdfDownloaded))
                } else {
                    _events.emit(UiEvent.ShowMessage("Could not write PDF to selected location.", isError = true))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "PDF download failed.", isError = true))
            } finally {
                _isBusy.value = false
            }
        }
    }

    // Backup & Restore & CSV Export
    fun exportJsonBackupToUri(targetUri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val snapshot = repository.exportFullSnapshot()
                val json = withContext(Dispatchers.Default) {
                    BackupManager.serializeSnapshotToJson(snapshot)
                }
                val ok = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(targetUri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        true
                    } ?: false
                }
                if (ok) {
                    _events.emit(UiEvent.ShowMessage(currentStrings.msgBackupExported))
                } else {
                    _events.emit(UiEvent.ShowMessage("Could not write backup file.", isError = true))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Backup export failed.", isError = true))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun restoreJsonBackupFromUri(sourceUri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val json = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(sourceUri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: throw IllegalStateException("Unable to open selected backup file.")
                }
                val snapshot: FullBackupSnapshot = withContext(Dispatchers.Default) {
                    BackupManager.deserializeSnapshotFromJson(json)
                }
                repository.restoreFullSnapshot(snapshot)
                startNewBilling()
                _events.emit(
                    UiEvent.ShowMessage(
                        "Restored ${snapshot.customers.size} customers, ${snapshot.invoices.size} invoices, ${snapshot.udhariRecords.size} udhari & ${snapshot.paidRecords.size} paid records."
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "Backup restore failed.", isError = true))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportInvoicesCsvToUri(targetUri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val records = allInvoices.value
                val csv = withContext(Dispatchers.Default) {
                    BackupManager.exportInvoicesCsv(records)
                }
                val ok = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(targetUri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                        true
                    } ?: false
                }
                if (ok) {
                    _events.emit(UiEvent.ShowMessage(currentStrings.msgCsvExported(records.size)))
                } else {
                    _events.emit(UiEvent.ShowMessage("Could not export CSV file.", isError = true))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.message ?: "CSV export failed.", isError = true))
            } finally {
                _isBusy.value = false
            }
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = GearUpDatabase.getInstance(application)
            return GearUpViewModel(application, GearUpRepository(db)) as T
        }
    }
}

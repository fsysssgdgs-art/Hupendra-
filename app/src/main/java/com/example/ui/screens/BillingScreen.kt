package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomerWithVehicles
import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.data.local.VehicleEntity
import com.example.ui.BillingFormState
import com.example.ui.BillingPartDraft
import com.example.ui.BillingServiceDraft
import com.example.ui.components.DateSelectorField
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.WorkshopCard
import com.example.ui.components.sanitizeDecimalInput
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.UnpaidRed
import com.example.util.MoneyUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BillingScreen(
    state: BillingFormState,
    existingCustomers: List<CustomerWithVehicles>,
    onUpdateField: ((BillingFormState) -> BillingFormState) -> Unit,
    onSelectExistingCustomer: (CustomerWithVehicles, VehicleEntity?) -> Unit,
    onClearSelectedCustomer: () -> Unit,
    onAddPart: () -> Unit,
    onUpdatePart: (String, (BillingPartDraft) -> BillingPartDraft) -> Unit,
    onRemovePart: (String) -> Unit,
    onAddService: () -> Unit,
    onUpdateService: (String, (BillingServiceDraft) -> BillingServiceDraft) -> Unit,
    onRemoveService: (String) -> Unit,
    onResetNewBill: () -> Unit,
    onSaveInvoice: (generatePdf: Boolean) -> Unit
) {
    val s = LocalAppStrings.current
    var showCustomerPicker by remember { mutableStateOf(false) }
    val calc = state.calculation
    val liveStatus = if (calc.subtotalPaise == 0L && calc.paidAmountPaise == 0L) {
        PaymentStatus.UNPAID
    } else {
        calc.paymentStatus
    }
    val rawPaidPaise = MoneyUtils.parseRupeesToPaise(state.initialPaymentText) ?: 0L
    val exceedsTotal = state.editingInvoiceId == null && calc.grandTotalPaise > 0L && rawPaidPaise > calc.grandTotalPaise

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Bill Number & Date
        item {
            WorkshopCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (state.editingInvoiceId != null) s.editInvoiceTitle else s.newServiceInvoice,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (state.editingInvoiceId != null) {
                            TextButton(onClick = onResetNewBill) {
                                Text(s.cancelEdit)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = state.invoiceNumber,
                        onValueChange = { v -> onUpdateField { it.copy(invoiceNumber = v.uppercase()) } },
                        label = { Text(s.invoiceNumberLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("billing_invoice_number_input")
                    )

                    DateSelectorField(
                        label = s.invoiceDateLabel,
                        dateMillis = state.invoiceDate,
                        onDateSelected = { d -> if (d != null) onUpdateField { it.copy(invoiceDate = d) } }
                    )
                }
            }
        }

        // 1. Customer & 2. Bike (Streamlined for daily speed)
        item {
            WorkshopCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.customerSection,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedButton(
                            onClick = { showCustomerPicker = true },
                            modifier = Modifier.testTag("billing_select_customer_button")
                        ) {
                            Icon(Icons.Default.PersonSearch, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.selectExisting)
                        }
                    }

                    if (state.selectedCustomerId != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${s.linkedCustomerPrefix}: ${state.selectedCustomerCode}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                IconButton(
                                    onClick = onClearSelectedCustomer,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Clear,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = state.customerName,
                        onValueChange = { v -> onUpdateField { it.copy(customerName = v) } },
                        label = { Text(s.customerFullNameLabel) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("billing_customer_name_input")
                    )

                    OutlinedTextField(
                        value = state.mobileNumber,
                        onValueChange = { v -> onUpdateField { it.copy(mobileNumber = v) } },
                        label = { Text(s.mobileNumberLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("billing_customer_mobile_input")
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                    Text(
                        text = s.bikeSection,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = state.bikeBrand,
                            onValueChange = { v -> onUpdateField { it.copy(bikeBrand = v) } },
                            label = { Text(s.bikeBrandLabel) },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("billing_bike_brand_input")
                        )
                        OutlinedTextField(
                            value = state.bikeModel,
                            onValueChange = { v -> onUpdateField { it.copy(bikeModel = v) } },
                            label = { Text(s.bikeModelLabel) },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("billing_bike_model_input")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = state.vehicleNumberPlate,
                            onValueChange = { v -> onUpdateField { it.copy(vehicleNumberPlate = v.uppercase()) } },
                            label = { Text(s.numberPlateLabel) },
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("billing_number_plate_input")
                        )
                        OutlinedTextField(
                            value = state.kmReadingText,
                            onValueChange = { v ->
                                if (v.all { it.isDigit() }) onUpdateField { it.copy(kmReadingText = v) }
                            },
                            label = { Text(s.kmReadingLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("billing_km_input")
                        )
                    }
                }
            }
        }

        // 3. Parts & Accessories (Clean: Part Name, Qty, Price — NO Part Description, NO Buy Internal)
        item {
            WorkshopCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = s.partsSection,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (state.parts.isEmpty()) {
                        Text(
                            text = s.noPartsYet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    state.parts.forEachIndexed { index, part ->
                        PartDraftCard(
                            index = index,
                            part = part,
                            onUpdate = { transform -> onUpdatePart(part.localId, transform) },
                            onRemove = { onRemovePart(part.localId) }
                        )
                    }

                    OutlinedButton(
                        onClick = onAddPart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("billing_add_part_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.addPartBtn)
                    }
                }
            }
        }

        // 4. Services (Service Name, Work Description, Price)
        item {
            WorkshopCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = s.servicesSection,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    state.services.forEachIndexed { index, service ->
                        ServiceDraftCard(
                            index = index,
                            service = service,
                            onUpdate = { transform -> onUpdateService(service.localId, transform) },
                            onRemove = { onRemoveService(service.localId) }
                        )
                    }

                    OutlinedButton(
                        onClick = onAddService,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("billing_add_service_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.addServiceBtn)
                    }
                }
            }
        }

        // 5. Payment & Live Auto Status (PAID / PARTIAL / UNPAID on typing Paid Amount)
        item {
            WorkshopCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.billPaymentSection,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        PaymentStatusBadge(status = liveStatus)
                    }

                    OutlinedTextField(
                        value = state.discountText,
                        onValueChange = { v ->
                            val clean = sanitizeDecimalInput(v)
                            onUpdateField { it.copy(discountText = clean) }
                        },
                        label = { Text(s.discountLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("billing_discount_input")
                    )

                    if (state.editingInvoiceId == null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = state.initialPaymentText,
                                onValueChange = { v ->
                                    val clean = sanitizeDecimalInput(v)
                                    onUpdateField { it.copy(initialPaymentText = clean) }
                                },
                                label = { Text(s.paidAmountNowLabel) },
                                placeholder = { Text("0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("billing_paid_amount_input")
                            )
                            PaymentStatusBadge(
                                status = liveStatus,
                                modifier = Modifier.testTag("billing_live_paid_status_badge")
                            )
                        }

                        when {
                            exceedsTotal -> {
                                Text(
                                    text = s.exceedsGrandTotalWarn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = UnpaidRed
                                )
                            }
                            calc.remainingDuePaise > 0L -> {
                                Text(
                                    text = s.udhariAutoNote(MoneyUtils.formatInr(calc.remainingDuePaise)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = UnpaidRed
                                )
                            }
                            calc.grandTotalPaise == 0L -> {
                                Text(
                                    text = s.paidHintEmptyUdhari,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = s.paymentMethodLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PaymentMethod.entries.forEach { method ->
                                FilterChip(
                                    selected = state.initialPaymentMethod == method,
                                    onClick = { onUpdateField { it.copy(initialPaymentMethod = method) } },
                                    label = { Text(s.paymentMethodLabel(method)) }
                                )
                            }
                        }
                    } else {
                        Text(
                            text = s.existingPaidPreserved(MoneyUtils.formatInr(state.existingPaidPaiseForEdit)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = state.notes,
                        onValueChange = { v -> onUpdateField { it.copy(notes = v) } },
                        label = { Text(s.notesLabel) },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider()

                    SummaryLine(s.partsTotal, MoneyUtils.formatInr(calc.partsTotalPaise))
                    SummaryLine(s.servicesTotal, MoneyUtils.formatInr(calc.labourTotalPaise))
                    SummaryLine(s.subtotal, MoneyUtils.formatInr(calc.subtotalPaise))
                    SummaryLine(s.discount, "- ${MoneyUtils.formatInr(calc.discountPaise)}")
                    HorizontalDivider()
                    SummaryLine(
                        s.grandTotal,
                        MoneyUtils.formatInr(calc.grandTotalPaise),
                        bold = true,
                        valueColor = MaterialTheme.colorScheme.primary
                    )
                    SummaryLine(
                        s.paidAmount,
                        MoneyUtils.formatInr(calc.paidAmountPaise),
                        bold = true,
                        valueColor = PaidGreen
                    )
                    SummaryLine(
                        s.remainingDueUdhari,
                        MoneyUtils.formatInr(calc.remainingDuePaise),
                        bold = true,
                        valueColor = if (calc.remainingDuePaise > 0L) UnpaidRed else PaidGreen
                    )

                    if (state.validationError != null) {
                        Text(
                            text = state.validationError,
                            color = UnpaidRed,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { onSaveInvoice(false) },
                            enabled = !state.isSaving,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("billing_save_only_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.editingInvoiceId != null) s.updateBtn else s.saveBtn)
                        }
                        Button(
                            onClick = { onSaveInvoice(true) },
                            enabled = !state.isSaving,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("billing_save_pdf_button")
                        ) {
                            if (state.isSaving) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.savePdfBtn)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomerPicker) {
        ExistingCustomerPickerDialog(
            customers = existingCustomers,
            onDismiss = { showCustomerPicker = false },
            onSelect = { cust, veh ->
                onSelectExistingCustomer(cust, veh)
                showCustomerPicker = false
            }
        )
    }
}

@Composable
private fun PartDraftCard(
    index: Int,
    part: BillingPartDraft,
    onUpdate: ((BillingPartDraft) -> BillingPartDraft) -> Unit,
    onRemove: () -> Unit
) {
    val s = LocalAppStrings.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${s.partItemPrefix} #${index + 1}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = MoneyUtils.formatInr(part.totalPricePaise),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.testTag("remove_part_$index")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = s.deleteCommon, tint = UnpaidRed)
                    }
                }
            }

            OutlinedTextField(
                value = part.partName,
                onValueChange = { v -> onUpdate { it.copy(partName = v) } },
                label = { Text(s.partNameLabel) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("part_name_input_$index")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = part.quantityText,
                    onValueChange = { v ->
                        if (v.all { it.isDigit() }) onUpdate { it.copy(quantityText = v) }
                    },
                    label = { Text(s.qtyLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.7f)
                        .testTag("part_qty_input_$index")
                )
                OutlinedTextField(
                    value = part.sellingPriceText,
                    onValueChange = { v ->
                        val clean = sanitizeDecimalInput(v)
                        onUpdate { it.copy(sellingPriceText = clean) }
                    },
                    label = { Text(s.priceLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("part_sell_input_$index")
                )
            }
        }
    }
}

@Composable
private fun ServiceDraftCard(
    index: Int,
    service: BillingServiceDraft,
    onUpdate: ((BillingServiceDraft) -> BillingServiceDraft) -> Unit,
    onRemove: () -> Unit
) {
    val s = LocalAppStrings.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${s.serviceItemPrefix} #${index + 1}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("remove_service_$index")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = s.deleteCommon, tint = UnpaidRed)
                }
            }

            OutlinedTextField(
                value = service.serviceName,
                onValueChange = { v -> onUpdate { it.copy(serviceName = v) } },
                label = { Text(s.serviceNameLabel) },
                placeholder = { Text(s.serviceNamePlaceholder) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("service_name_input_$index")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = service.workDescription,
                    onValueChange = { v -> onUpdate { it.copy(workDescription = v) } },
                    label = { Text(s.workDescLabel) },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = service.priceText,
                    onValueChange = { v ->
                        val clean = sanitizeDecimalInput(v)
                        onUpdate { it.copy(priceText = clean) }
                    },
                    label = { Text(s.priceLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("service_price_input_$index")
                )
            }
        }
    }
}

@Composable
private fun SummaryLine(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = (if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium)
                .copy(fontFamily = JetBrainsMonoFamily),
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = valueColor
        )
    }
}

@Composable
private fun ExistingCustomerPickerDialog(
    customers: List<CustomerWithVehicles>,
    onDismiss: () -> Unit,
    onSelect: (CustomerWithVehicles, VehicleEntity?) -> Unit
) {
    val s = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(customers, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) customers
        else customers.filter { cw ->
            cw.customer.fullName.lowercase().contains(q) ||
                cw.customer.mobileNumber.lowercase().contains(q) ||
                cw.customer.customerCode.lowercase().contains(q) ||
                cw.vehicles.any { v ->
                    v.numberPlate.lowercase().contains(q) ||
                        v.model.lowercase().contains(q)
                }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.selectCustomerTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(s.searchCustomersHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (filtered.isEmpty()) {
                    Text(
                        text = s.noMatchingCustomers,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered.size) { idx ->
                            val cw = filtered[idx]
                            WorkshopCard {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "${cw.customer.fullName} (${cw.customer.customerCode})",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = cw.customer.mobileNumber,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (cw.vehicles.isEmpty()) {
                                        TextButton(onClick = { onSelect(cw, null) }) {
                                            Text(s.selectExisting)
                                        }
                                    } else {
                                        Spacer(Modifier.height(6.dp))
                                        cw.vehicles.forEach { veh ->
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                shape = MaterialTheme.shapes.small,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 2.dp)
                                                    .clickable { onSelect(cw, veh) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        Icons.Default.DirectionsBike,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    val plate = veh.numberPlate.takeIf { it.isNotBlank() }?.let { "$it • " } ?: ""
                                                    Text(
                                                        text = "$plate${veh.brand} ${veh.model}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(s.closeCommon) }
        }
    )
}

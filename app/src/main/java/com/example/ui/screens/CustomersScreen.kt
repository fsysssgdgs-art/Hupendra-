package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.BillingCustomerVehicleInput
import com.example.data.local.CustomerWithVehicles
import com.example.data.local.InvoiceFullRecord
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.WorkshopCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.UnpaidRed
import com.example.util.MoneyUtils

@Composable
fun CustomersScreen(
    customers: List<CustomerWithVehicles>,
    allInvoices: List<InvoiceFullRecord>,
    onOpenCustomerHistory: (Long) -> Unit,
    onCreateBillForCustomer: (CustomerWithVehicles) -> Unit,
    onSaveCustomer: (BillingCustomerVehicleInput) -> Unit
) {
    val s = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var showAddCustomerDialog by remember { mutableStateOf(false) }

    val invoiceStatsByCustomer = remember(allInvoices) {
        allInvoices.groupBy { it.invoice.customerId }.mapValues { (_, list) ->
            Triple(
                list.size,
                list.sumOf { it.invoice.grandTotalPaise },
                list.sumOf { it.invoice.remainingDuePaise }
            )
        }
    }

    val filtered = remember(customers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) customers
        else customers.filter { cw ->
            cw.customer.fullName.lowercase().contains(q) ||
                cw.customer.mobileNumber.lowercase().contains(q) ||
                cw.customer.customerCode.lowercase().contains(q) ||
                cw.vehicles.any { v ->
                    v.numberPlate.lowercase().contains(q) ||
                        v.brand.lowercase().contains(q) ||
                        v.model.lowercase().contains(q)
                }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(s.searchCustomersHint) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("customers_search_input")
                )
                Button(
                    onClick = { showAddCustomerDialog = true },
                    modifier = Modifier.testTag("customers_add_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.addBtn)
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.People,
                    title = if (customers.isEmpty()) s.noCustomersTitle else s.noMatchingCustomers,
                    message = s.noCustomersMsg,
                    actionLabel = s.addCustomerBtn,
                    onAction = { showAddCustomerDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.customer.id }) { cw ->
                val cust = cw.customer
                val (invCount, totalBilled, totalDue) = invoiceStatsByCustomer[cust.id] ?: Triple(0, 0L, 0L)

                WorkshopCard(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onOpenCustomerHistory(cust.id) }
                        .testTag("customer_card_${cust.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cust.fullName,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${cust.customerCode} • ${cust.mobileNumber}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (totalDue > 0L) {
                                Surface(
                                    color = UnpaidRed.copy(alpha = 0.12f),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = "${s.duePrefix} ${MoneyUtils.formatInr(totalDue)}",
                                        color = UnpaidRed,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            } else if (invCount > 0) {
                                Surface(
                                    color = PaidGreen.copy(alpha = 0.12f),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = s.settledLabel,
                                        color = PaidGreen,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (cw.vehicles.isNotEmpty()) {
                            cw.vehicles.forEach { v ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.DirectionsBike,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    val plate = v.numberPlate.takeIf { it.isNotBlank() }?.let { "$it • " } ?: ""
                                    Text(
                                        text = "$plate${v.brand} ${v.model} (${v.lastKmReading} km)",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$invCount ${s.tabBills} • ${MoneyUtils.formatInr(totalBilled)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onCreateBillForCustomer(cw) }) {
                                    Text(s.billBtn)
                                }
                                TextButton(onClick = { onOpenCustomerHistory(cust.id) }) {
                                    Text(s.historyBtn)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCustomerDialog) {
        AddOrEditCustomerDialog(
            initialCustomer = null,
            onDismiss = { showAddCustomerDialog = false },
            onSave = { input ->
                onSaveCustomer(input)
                showAddCustomerDialog = false
            }
        )
    }
}

@Composable
fun AddOrEditCustomerDialog(
    initialCustomer: CustomerWithVehicles?,
    onDismiss: () -> Unit,
    onSave: (BillingCustomerVehicleInput) -> Unit
) {
    val s = LocalAppStrings.current
    val cust = initialCustomer?.customer
    val veh = initialCustomer?.vehicles?.firstOrNull()
    var fullName by remember { mutableStateOf(cust?.fullName ?: "") }
    var mobile by remember { mutableStateOf(cust?.mobileNumber ?: "") }
    var whatsapp by remember { mutableStateOf(cust?.whatsappNumber ?: "") }
    var address by remember { mutableStateOf(cust?.address ?: "") }
    var numberPlate by remember { mutableStateOf(veh?.numberPlate ?: "") }
    var brand by remember { mutableStateOf(veh?.brand ?: "") }
    var model by remember { mutableStateOf(veh?.model ?: "") }
    var kmReading by remember { mutableStateOf(veh?.lastKmReading?.takeIf { it > 0 }?.toString() ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (cust == null) s.addCustomerTitle else s.editCustomerTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; errorMsg = null },
                    label = { Text(s.customerFullNameLabel) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_customer_name_input")
                )
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it; errorMsg = null },
                    label = { Text(s.mobileNumberLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_customer_mobile_input")
                )
                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it },
                    label = { Text(s.whatsappOptLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(s.addressLabel) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it; errorMsg = null },
                    label = { Text(s.bikeBrandLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_vehicle_brand_input")
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it; errorMsg = null },
                    label = { Text(s.bikeModelLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_vehicle_model_input")
                )
                OutlinedTextField(
                    value = numberPlate,
                    onValueChange = { numberPlate = it.uppercase() },
                    label = { Text(s.numberPlateLabel) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_vehicle_plate_input")
                )
                OutlinedTextField(
                    value = kmReading,
                    onValueChange = { if (it.all { c -> c.isDigit() }) kmReading = it },
                    label = { Text(s.kmReadingLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = UnpaidRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        fullName.isBlank() -> errorMsg = s.errCustomerNameReq
                        mobile.filter { it.isDigit() }.length < 7 -> errorMsg = s.errValidMobileReq
                        brand.isBlank() -> errorMsg = s.errBikeBrandReq
                        model.isBlank() -> errorMsg = s.errBikeModelReq
                        else -> onSave(
                            BillingCustomerVehicleInput(
                                existingCustomerId = cust?.id,
                                existingVehicleId = veh?.id,
                                fullName = fullName,
                                mobileNumber = mobile,
                                whatsappNumber = whatsapp,
                                address = address,
                                vehicleNumberPlate = numberPlate,
                                bikeBrand = brand,
                                bikeModel = model,
                                kmReading = kmReading.toIntOrNull() ?: 0,
                                serviceDate = System.currentTimeMillis(),
                                nextServiceReminderDate = null
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("dialog_save_customer_button")
            ) {
                Text(s.saveCommon)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancelCommon) }
        }
    )
}

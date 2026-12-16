package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BillingCustomerVehicleInput
import com.example.data.local.CustomerWithVehicles
import com.example.data.local.InvoiceFullRecord
import com.example.data.local.VehicleEntity
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.WorkshopCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.UnpaidRed
import com.example.util.DateUtils
import com.example.util.MoneyUtils

@Composable
fun CustomerHistoryScreen(
    customerWithVehicles: CustomerWithVehicles?,
    customerInvoices: List<InvoiceFullRecord>,
    onBack: () -> Unit,
    onCreateBillForVehicle: (CustomerWithVehicles, VehicleEntity?) -> Unit,
    onOpenInvoiceDetail: (Long) -> Unit,
    onSaveCustomerUpdate: (BillingCustomerVehicleInput) -> Unit,
    onDeleteCustomer: (Long) -> Unit
) {
    BackHandler { onBack() }

    val s = LocalAppStrings.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (customerWithVehicles == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(s.noMatchingCustomers)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBack) { Text(s.backCommon) }
        }
        return
    }

    val cust = customerWithVehicles.customer
    val totalBilled = customerInvoices.sumOf { it.invoice.grandTotalPaise }
    val totalPaid = customerInvoices.sumOf { it.invoice.paidAmountPaise }
    val totalDue = customerInvoices.sumOf { it.invoice.remainingDuePaise }
    val allPartsPurchased = customerInvoices.flatMap { rec ->
        rec.parts.map { p -> Triple(rec.invoice.invoiceDate, rec.invoice.invoiceNumber, p) }
    }
    val allRepairs = customerInvoices.flatMap { rec ->
        rec.labours.map { l -> Triple(rec.invoice.invoiceDate, rec.invoice.invoiceNumber, l) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Customer Biodata Card
        item {
            WorkshopCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.backCommon)
                            }
                            Column {
                                Text(cust.fullName, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    cust.customerCode,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = { showEditDialog = true }) {
                                Icon(Icons.Default.Edit, contentDescription = s.editBtn)
                            }
                            IconButton(onClick = { showDeleteDialog = true }) {
                                Icon(Icons.Default.Delete, contentDescription = s.deleteCommon, tint = UnpaidRed)
                            }
                        }
                    }

                    Text(cust.mobileNumber, style = MaterialTheme.typography.bodyMedium)
                    if (cust.whatsappNumber.isNotBlank()) {
                        Text("WA: ${cust.whatsappNumber}", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (cust.address.isNotBlank()) {
                        Text(cust.address, style = MaterialTheme.typography.bodySmall)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(s.grandTotal, style = MaterialTheme.typography.labelSmall)
                            Text(
                                MoneyUtils.formatInr(totalBilled),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column {
                            Text(s.paidAmount, style = MaterialTheme.typography.labelSmall)
                            Text(
                                MoneyUtils.formatInr(totalPaid),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = PaidGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(s.remainingDueUdhari, style = MaterialTheme.typography.labelSmall)
                            Text(
                                MoneyUtils.formatInr(totalDue),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = if (totalDue > 0L) UnpaidRed else PaidGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { onCreateBillForVehicle(customerWithVehicles, customerWithVehicles.vehicles.firstOrNull()) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${s.billBtn} • ${cust.fullName}")
                    }
                }
            }
        }

        // Registered Vehicles
        item {
            WorkshopCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${s.registeredVehicles} (${customerWithVehicles.vehicles.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (customerWithVehicles.vehicles.isEmpty()) {
                        Text(s.noVehiclesLinked, style = MaterialTheme.typography.bodySmall)
                    } else {
                        customerWithVehicles.vehicles.forEach { veh ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.DirectionsBike, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text("${veh.brand} ${veh.model}".trim(), fontWeight = FontWeight.SemiBold)
                                        val plate = veh.numberPlate.takeIf { it.isNotBlank() }?.let { "$it • " } ?: ""
                                        Text(
                                            text = "$plate${veh.lastKmReading} km",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        veh.lastServiceDate?.let {
                                            Text(
                                                DateUtils.formatDate(it),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(onClick = { onCreateBillForVehicle(customerWithVehicles, veh) }) {
                                    Text(s.billBtn)
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }

        // Previous Invoices
        item {
            Text(
                text = "${s.previousInvoices} (${customerInvoices.size})",
                style = MaterialTheme.typography.titleMedium
            )
        }
        if (customerInvoices.isEmpty()) {
            item {
                WorkshopCard {
                    Text(
                        text = s.noBillsMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(customerInvoices, key = { it.invoice.id }) { rec ->
                val inv = rec.invoice
                WorkshopCard(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onOpenInvoiceDetail(inv.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                inv.invoiceNumber,
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                            val plate = inv.vehicleNumberPlate.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                            Text(
                                "${inv.bikeBrand} ${inv.bikeModel}$plate • ${inv.kmReading} km",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                DateUtils.formatDate(inv.invoiceDate),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                MoneyUtils.formatInr(inv.grandTotalPaise),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            PaymentStatusBadge(inv.paymentStatus)
                        }
                    }
                }
            }
        }

        // Previous Services
        if (allRepairs.isNotEmpty()) {
            item {
                WorkshopCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "${s.previousServices} (${allRepairs.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        allRepairs.forEach { (date, invNo, service) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(service.category, fontWeight = FontWeight.Medium)
                                    Text(
                                        "$invNo • ${DateUtils.formatDate(date)}" +
                                            if (service.description.isNotBlank()) " — ${service.description}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    MoneyUtils.formatInr(service.chargePaise),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }

        // Previous Parts Purchased
        if (allPartsPurchased.isNotEmpty()) {
            item {
                WorkshopCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${s.previousParts} (${allPartsPurchased.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        allPartsPurchased.forEach { (date, invNo, part) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${part.partName} (×${part.quantity})", fontWeight = FontWeight.Medium)
                                    Text(
                                        "$invNo • ${DateUtils.formatDate(date)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    MoneyUtils.formatInr(part.totalPricePaise),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        AddOrEditCustomerDialog(
            initialCustomer = customerWithVehicles,
            onDismiss = { showEditDialog = false },
            onSave = { input ->
                onSaveCustomerUpdate(input)
                showEditDialog = false
            }
        )
    }

    if (showDeleteDialog) {
        ConfirmDestructiveDialog(
            title = "${s.deleteCommon} ${cust.fullName}?",
            message = s.confirmDeleteInvoiceMsg,
            onConfirm = {
                showDeleteDialog = false
                onDeleteCustomer(cust.id)
                onBack()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}

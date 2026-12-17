package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.InvoiceFullRecord
import com.example.data.local.PaymentMethod
import com.example.data.local.WorkshopProfileEntity
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.RecordPaymentDialog
import com.example.ui.components.WorkshopCard
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.UnpaidRed
import com.example.util.DateUtils
import com.example.util.MoneyUtils
import com.example.util.WhatsAppUtils
import java.io.File

@Composable
fun InvoiceDetailScreen(
    record: InvoiceFullRecord?,
    workshop: WorkshopProfileEntity?,
    onBack: () -> Unit,
    onEditInvoice: (Long) -> Unit,
    onDeleteInvoice: (Long) -> Unit,
    onRecordPayment: (Long, String, PaymentMethod, String) -> Unit,
    onSavePdfInDb: (Long, (File) -> Unit) -> Unit,
    onExportPdfToUri: (Long, android.net.Uri) -> Unit,
    onOpenCustomerHistory: (Long) -> Unit
) {
    BackHandler { onBack() }

    val s = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val context = LocalContext.current
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val downloadPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null && record != null) {
            onExportPdfToUri(record.invoice.id, uri)
        }
    }

    if (record == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(s.noBillsTitle)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBack) { Text(s.backCommon) }
        }
        return
    }

    val inv = record.invoice

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Header Card
        item {
            WorkshopCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.backCommon)
                            }
                            Column {
                                Text(
                                    text = inv.invoiceNumber,
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = DateUtils.formatDate(inv.invoiceDate),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        PaymentStatusBadge(status = inv.paymentStatus)
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { downloadPdfLauncher.launch("${inv.invoiceNumber}.pdf") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_download_pdf_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.downloadPdfBtn, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                onSavePdfInDb(inv.id) { file ->
                                    val msg = WhatsAppUtils.buildInvoiceShareMessage(record, workshop, language)
                                    val shared = WhatsAppUtils.sharePdfFile(
                                        context,
                                        file,
                                        "${s.tabBills} ${inv.invoiceNumber}",
                                        msg
                                    )
                                    if (!shared) {
                                        Toast.makeText(context, s.noShareTargetMsg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_share_pdf_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.sharePdfBtn, maxLines = 1)
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSavePdfInDb(inv.id) { file ->
                                    if (!WhatsAppUtils.openPdfFile(context, file)) {
                                        Toast.makeText(context, s.noPdfViewerMsg, Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_save_open_pdf_button")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.saveViewPdfBtn, maxLines = 1)
                        }
                        if (inv.customerWhatsapp.isNotBlank() || inv.customerMobile.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val phone = inv.customerWhatsapp.ifBlank { inv.customerMobile }
                                    val msg = WhatsAppUtils.buildInvoiceShareMessage(record, workshop, language)
                                    if (!WhatsAppUtils.openWhatsAppMessage(context, phone, msg)) {
                                        Toast.makeText(context, s.whatsappNotInstalled, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.whatsappTextBtn, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Customer & Vehicle Card
        item {
            WorkshopCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.customerAndVehicle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedButton(onClick = { onOpenCustomerHistory(inv.customerId) }) {
                            Text(s.customerHistoryBtn)
                        }
                    }
                    Text("${inv.customerName} (${inv.customerCode})", fontWeight = FontWeight.SemiBold)
                    Text(inv.customerMobile, style = MaterialTheme.typography.bodyMedium)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("${inv.bikeBrand} ${inv.bikeModel}", fontWeight = FontWeight.SemiBold)
                    val plateText = inv.vehicleNumberPlate.takeIf { it.isNotBlank() }?.let { "$it • " } ?: ""
                    Text(
                        text = "$plateText${inv.kmReading} km",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Parts Card (Clean: Name, Qty x Price, Total — no Part Description, no Internal Buy)
        if (record.parts.isNotEmpty()) {
            item {
                WorkshopCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${s.partItemPrefix} (${record.parts.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        record.parts.forEach { part ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(part.partName, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = "${part.quantity} × ${MoneyUtils.formatInr(part.sellingPricePaise)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = MoneyUtils.formatInr(part.totalPricePaise),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }

        // Services Card
        if (record.labours.isNotEmpty()) {
            item {
                WorkshopCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${s.serviceItemPrefix} (${record.labours.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        record.labours.forEach { service ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(service.category, fontWeight = FontWeight.Medium)
                                    if (service.description.isNotBlank()) {
                                        Text(
                                            service.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = MoneyUtils.formatInr(service.chargePaise),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }

        // Totals & Payment History
        item {
            WorkshopCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = s.billSummaryAndPayments,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    DetailMoneyRow(s.partsTotal, MoneyUtils.formatInr(inv.partsTotalPaise))
                    DetailMoneyRow(s.servicesTotal, MoneyUtils.formatInr(inv.labourTotalPaise))
                    DetailMoneyRow(s.subtotal, MoneyUtils.formatInr(inv.subtotalPaise))
                    DetailMoneyRow(s.discount, "- ${MoneyUtils.formatInr(inv.discountPaise)}")
                    HorizontalDivider()
                    DetailMoneyRow(s.grandTotal, MoneyUtils.formatInr(inv.grandTotalPaise), bold = true)
                    DetailMoneyRow(s.paidAmount, MoneyUtils.formatInr(inv.paidAmountPaise), bold = true, color = PaidGreen)
                    DetailMoneyRow(
                        s.remainingDueUdhari,
                        MoneyUtils.formatInr(inv.remainingDuePaise),
                        bold = true,
                        color = if (inv.remainingDuePaise > 0L) UnpaidRed else PaidGreen
                    )

                    Spacer(Modifier.height(8.dp))
                    Text("${s.paymentHistoryTitle} (${record.payments.size})", style = MaterialTheme.typography.titleSmall)
                    if (record.payments.isEmpty()) {
                        Text(
                            s.noPaymentsRecorded,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        record.payments.forEach { payment ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${s.paymentMethodLabel(payment.paymentMethod)} • ${DateUtils.formatDate(payment.paymentDate)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (payment.referenceNote.isNotBlank()) {
                                            Text(
                                                text = payment.referenceNote,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = MoneyUtils.formatInr(payment.amountPaise),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = PaidGreen
                                    )
                                }
                            }
                        }
                    }

                    if (inv.notes.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(inv.notes, style = MaterialTheme.typography.bodySmall)
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (inv.remainingDuePaise > 0L) {
                            Button(
                                onClick = { showPaymentDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = PaidGreen),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("detail_add_payment_button")
                            ) {
                                Icon(Icons.Default.AddCard, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.addPaymentBtn, color = Color.White)
                            }
                        }
                        OutlinedButton(
                            onClick = { onEditInvoice(inv.id) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_edit_invoice_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.editBtn)
                        }
                        OutlinedButton(
                            onClick = { showDeleteDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = UnpaidRed),
                            modifier = Modifier.testTag("detail_delete_invoice_button")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = s.deleteCommon, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showPaymentDialog) {
        RecordPaymentDialog(
            record = record,
            onDismiss = { showPaymentDialog = false },
            onSubmit = { amt, method, note ->
                onRecordPayment(inv.id, amt, method, note)
                showPaymentDialog = false
            }
        )
    }

    if (showDeleteDialog) {
        ConfirmDestructiveDialog(
            title = s.confirmDeleteInvoiceTitle(inv.invoiceNumber),
            message = s.confirmDeleteInvoiceMsg,
            onConfirm = {
                showDeleteDialog = false
                onDeleteInvoice(inv.id)
                onBack()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}

@Composable
private fun DetailMoneyRow(
    label: String,
    value: String,
    bold: Boolean = false,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            style = (if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium)
                .copy(fontFamily = JetBrainsMonoFamily),
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = color
        )
    }
}

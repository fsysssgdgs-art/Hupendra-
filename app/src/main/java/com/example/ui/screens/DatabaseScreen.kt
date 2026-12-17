package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditScore
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DailySalesRecordEntity
import com.example.data.local.DashboardStats
import com.example.data.local.InvoiceFullRecord
import com.example.data.local.PaidRecordEntity
import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.data.local.UdhariRecordEntity
import com.example.data.local.WorkshopProfileEntity
import com.example.ui.components.AddStandaloneUdhariDialog
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.RecordPaymentDialog
import com.example.ui.components.RecordUdhariPaymentDialog
import com.example.ui.components.UdhariStatusBadge
import com.example.ui.components.WorkshopCard
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.UnpaidRed
import com.example.util.DateUtils
import com.example.util.MoneyUtils
import com.example.util.WhatsAppUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DatabaseScreen(
    invoices: List<InvoiceFullRecord>,
    udhariRecords: List<UdhariRecordEntity>,
    paidRecords: List<PaidRecordEntity>,
    dailySalesRecords: List<DailySalesRecordEntity>,
    dashboardStats: DashboardStats,
    workshop: WorkshopProfileEntity?,
    initialTab: Int = 0,
    onViewDetails: (Long) -> Unit,
    onEditInvoice: (Long) -> Unit,
    onDeleteInvoice: (Long) -> Unit,
    onRecordPayment: (Long, String, PaymentMethod, String) -> Unit,
    onAddStandaloneUdhari: (String, String, String, String, String, String, String) -> Unit,
    onRecordUdhariPayment: (Long, String, PaymentMethod, String) -> Unit,
    onDeleteUdhari: (Long) -> Unit,
    onDeletePaid: (Long) -> Unit,
    onExportPdfToUri: (Long, android.net.Uri) -> Unit
) {
    val s = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 3)) }

    LaunchedEffect(initialTab) {
        selectedTab = initialTab.coerceIn(0, 3)
    }

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<PaymentStatus?>(null) }

    var paymentTarget by remember { mutableStateOf<InvoiceFullRecord?>(null) }
    var deleteInvoiceTarget by remember { mutableStateOf<InvoiceFullRecord?>(null) }
    var udhariPayTarget by remember { mutableStateOf<UdhariRecordEntity?>(null) }
    var deleteUdhariTarget by remember { mutableStateOf<UdhariRecordEntity?>(null) }
    var deletePaidTarget by remember { mutableStateOf<PaidRecordEntity?>(null) }
    var showAddUdhariDialog by remember { mutableStateOf(false) }

    var pdfExportInvoiceId by remember { mutableStateOf<Long?>(null) }

    val pdfDownloadLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val id = pdfExportInvoiceId
        if (uri != null && id != null) onExportPdfToUri(id, uri)
        pdfExportInvoiceId = null
    }

    val filteredInvoices = remember(invoices, searchQuery, statusFilter) {
        val q = searchQuery.trim().lowercase()
        invoices.filter { rec ->
            val inv = rec.invoice
            val matchesStatus = statusFilter == null || inv.paymentStatus == statusFilter
            val matchesQuery = q.isEmpty() ||
                inv.customerName.lowercase().contains(q) ||
                inv.customerMobile.lowercase().contains(q) ||
                inv.invoiceNumber.lowercase().contains(q) ||
                inv.vehicleNumberPlate.lowercase().contains(q)
            matchesStatus && matchesQuery
        }
    }

    val filteredUdhari = remember(udhariRecords, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) udhariRecords
        else udhariRecords.filter { u ->
            u.customerName.lowercase().contains(q) ||
                u.customerMobile.lowercase().contains(q) ||
                u.vehicleNumberPlate.lowercase().contains(q) ||
                u.invoiceNumber.lowercase().contains(q) ||
                u.description.lowercase().contains(q)
        }
    }

    val filteredPaid = remember(paidRecords, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) paidRecords
        else paidRecords.filter { p ->
            p.customerName.lowercase().contains(q) ||
                p.customerMobile.lowercase().contains(q) ||
                p.vehicleNumberPlate.lowercase().contains(q) ||
                p.invoiceNumber.lowercase().contains(q) ||
                p.description.lowercase().contains(q)
        }
    }

    val filteredDailySales = remember(dailySalesRecords, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) dailySalesRecords
        else dailySalesRecords.filter { d ->
            d.dateKey.lowercase().contains(q) ||
                DateUtils.formatDate(d.dateMillis).lowercase().contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(s.tabBills, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("db_tab_invoices")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(s.tabUdhari, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("db_tab_udhari")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text(s.tabPaid, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("db_tab_paid")
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text(s.daily.tabDaily, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("db_tab_daily")
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Focused Search & Quick Status Filter
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text(s.searchLedgerHint) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("db_search_input")
                    )

                    if (selectedTab == 0) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = statusFilter == null,
                                onClick = { statusFilter = null },
                                label = { Text("${s.filterAll} (${invoices.size})") }
                            )
                            PaymentStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = statusFilter == st,
                                    onClick = { statusFilter = if (statusFilter == st) null else st },
                                    label = { Text(s.statusLabel(st)) }
                                )
                            }
                        }
                    }
                }
            }

            when (selectedTab) {
                // TAB 0: BILLS / INVOICES
                0 -> {
                    if (filteredInvoices.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Storage,
                                title = s.noBillsTitle,
                                message = s.noBillsMsg
                            )
                        }
                    } else {
                        items(filteredInvoices, key = { "inv_${it.invoice.id}" }) { record ->
                            val inv = record.invoice
                            WorkshopCard {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${inv.invoiceNumber} • ${DateUtils.formatDate(inv.invoiceDate)}",
                                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "${inv.customerName} • ${inv.customerMobile}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium
                                            )
                                            val plate = inv.vehicleNumberPlate.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                                            Text(
                                                text = "${inv.bikeBrand} ${inv.bikeModel}$plate",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        PaymentStatusBadge(inv.paymentStatus)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${s.grandTotal}: ${MoneyUtils.formatInr(inv.grandTotalPaise)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${s.tabPaid}: ${MoneyUtils.formatInr(inv.paidAmountPaise)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = PaidGreen
                                        )
                                        Text(
                                            text = "${s.duePrefix}: ${MoneyUtils.formatInr(inv.remainingDuePaise)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = if (inv.remainingDuePaise > 0L) UnpaidRed else PaidGreen,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    HorizontalDivider()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(onClick = { onViewDetails(inv.id) }) {
                                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(s.viewBtn)
                                        }
                                        TextButton(onClick = {
                                            pdfExportInvoiceId = inv.id
                                            pdfDownloadLauncher.launch("${inv.invoiceNumber}.pdf")
                                        }) {
                                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(s.pdfBtn)
                                        }
                                        if (inv.remainingDuePaise > 0L) {
                                            TextButton(onClick = { paymentTarget = record }) {
                                                Icon(Icons.Default.AddCard, contentDescription = null, tint = PaidGreen, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(s.payBtn, color = PaidGreen)
                                            }
                                        }
                                        IconButton(onClick = { onEditInvoice(inv.id) }) {
                                            Icon(Icons.Default.Edit, contentDescription = s.editBtn)
                                        }
                                        IconButton(onClick = { deleteInvoiceTarget = record }) {
                                            Icon(Icons.Default.Delete, contentDescription = s.deleteCommon, tint = UnpaidRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 1: SEPARATE UDHARI DATABASE
                1 -> {
                    item {
                        val pendingTotal = udhariRecords.sumOf { it.balanceUdhariPaise }
                        WorkshopCard(borderColor = UnpaidRed.copy(alpha = 0.35f)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.udhariLedgerTitle, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${s.totalPendingUdhari}: ${MoneyUtils.formatInr(pendingTotal)}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        color = UnpaidRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Button(
                                    onClick = { showAddUdhariDialog = true },
                                    modifier = Modifier.testTag("db_add_udhari_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.addUdhariBtn)
                                }
                            }
                        }
                    }

                    if (filteredUdhari.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.CreditScore,
                                title = s.noUdhariTitle,
                                message = s.noUdhariMsg,
                                actionLabel = s.addUdhariBtn,
                                onAction = { showAddUdhariDialog = true }
                            )
                        }
                    } else {
                        items(filteredUdhari, key = { "udh_${it.id}" }) { udhari ->
                            WorkshopCard {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(udhari.customerName, style = MaterialTheme.typography.titleMedium)
                                            val plate = udhari.vehicleNumberPlate.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                                            Text(
                                                "${udhari.customerMobile}$plate • ${DateUtils.formatDate(udhari.udhariDate)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (udhari.invoiceNumber.isNotBlank()) {
                                                Text(
                                                    udhari.invoiceNumber,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        UdhariStatusBadge(udhari.status)
                                    }
                                    if (udhari.description.isNotBlank()) {
                                        Text(udhari.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "${s.grandTotal}: ${MoneyUtils.formatInr(udhari.totalUdhariPaise)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                                        )
                                        Text(
                                            "${s.tabPaid}: ${MoneyUtils.formatInr(udhari.paidAgainstUdhariPaise)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = PaidGreen
                                        )
                                        Text(
                                            "${s.duePrefix}: ${MoneyUtils.formatInr(udhari.balanceUdhariPaise)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = if (udhari.balanceUdhariPaise > 0L) UnpaidRed else PaidGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (udhari.balanceUdhariPaise > 0L) {
                                            Button(
                                                onClick = { udhariPayTarget = udhari },
                                                colors = ButtonDefaults.buttonColors(containerColor = PaidGreen)
                                            ) {
                                                Text(s.receivePaymentBtn, color = Color.White)
                                            }
                                            OutlinedButton(onClick = {
                                                val msg = WhatsAppUtils.buildUdhariReminderMessage(udhari, workshop, language)
                                                if (!WhatsAppUtils.openWhatsAppMessage(context, udhari.customerMobile, msg)) {
                                                    Toast.makeText(context, s.whatsappNotInstalled, Toast.LENGTH_SHORT).show()
                                                }
                                            }) {
                                                Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(s.remindBtn)
                                            }
                                        } else {
                                            Text(s.settledLabel, color = PaidGreen, fontWeight = FontWeight.SemiBold)
                                        }
                                        IconButton(onClick = { deleteUdhariTarget = udhari }) {
                                            Icon(Icons.Default.Delete, contentDescription = s.deleteCommon, tint = UnpaidRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 2: SEPARATE PAID DATABASE
                2 -> {
                    item {
                        val totalPaidSum = paidRecords.sumOf { it.amountPaidPaise }
                        WorkshopCard(borderColor = PaidGreen.copy(alpha = 0.35f)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(s.paidLedgerTitle, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${s.totalPaidReceived}: ${MoneyUtils.formatInr(totalPaidSum)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = PaidGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (filteredPaid.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.CheckCircle,
                                title = s.noPaidTitle,
                                message = s.noPaidMsg
                            )
                        }
                    } else {
                        items(filteredPaid, key = { "paid_${it.id}" }) { paid ->
                            WorkshopCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(paid.customerName, style = MaterialTheme.typography.titleSmall)
                                        val plate = paid.vehicleNumberPlate.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                                        Text(
                                            "${paid.customerMobile}$plate • ${DateUtils.formatDate(paid.paidDate)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        val ref = paid.invoiceNumber.takeIf { it.isNotBlank() }?.let { "$it • " } ?: ""
                                        Text(
                                            "$ref${s.paymentMethodLabel(paid.paymentMethod)} • ${paid.description}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            MoneyUtils.formatInr(paid.amountPaidPaise),
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = PaidGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(onClick = { deletePaidTarget = paid }) {
                                            Icon(Icons.Default.Delete, contentDescription = s.deleteCommon, tint = UnpaidRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 3: SAVED DAILY SALES HISTORY (PER CALENDAR DATE)
                3 -> {
                    item {
                        WorkshopCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(s.daily.dailyHistoryTitle, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = s.daily.dailyHistorySubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${s.todaysSales} (${DateUtils.formatDate(dashboardStats.currentDayMillis)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = MoneyUtils.formatInr(dashboardStats.todaysSalesPaise),
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        Text(
                                            text = s.daily.todaysReceived,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = MoneyUtils.formatInr(dashboardStats.todaysReceivedPaise),
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                            color = PaidGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                HorizontalDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${s.daily.totalSalesAllTime}: ${MoneyUtils.formatInr(dashboardStats.totalRevenuePaise)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                                    )
                                    Text(
                                        text = "${s.daily.totalReceivedAllTime}: ${MoneyUtils.formatInr(dashboardStats.totalReceivedPaise)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = PaidGreen
                                    )
                                }
                            }
                        }
                    }

                    if (filteredDailySales.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.CalendarToday,
                                title = s.daily.noDailyTitle,
                                message = s.daily.noDailyMsg
                            )
                        }
                    } else {
                        items(filteredDailySales, key = { "daily_${it.dateKey}" }) { day ->
                            val isToday = day.dateKey == dashboardStats.currentDateKey
                            WorkshopCard(
                                borderColor = if (isToday) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.CalendarToday,
                                                contentDescription = DateUtils.formatDate(day.dateMillis),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = DateUtils.formatDate(day.dateMillis),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (isToday) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    shape = RoundedCornerShape(6.dp),
                                                    border = BorderStroke(
                                                        0.8.dp,
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                                    )
                                                ) {
                                                    Text(
                                                        text = s.daily.todayBadge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = s.daily.billsCountLabel(day.billsCount),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    HorizontalDivider()

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = s.daily.salesLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = MoneyUtils.formatInr(day.totalSalesPaise),
                                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = s.daily.receivedLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = MoneyUtils.formatInr(day.totalReceivedPaise),
                                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                                color = PaidGreen,
                                                fontWeight = FontWeight.Bold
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

    paymentTarget?.let { target ->
        RecordPaymentDialog(
            record = target,
            onDismiss = { paymentTarget = null },
            onSubmit = { amt, method, note ->
                onRecordPayment(target.invoice.id, amt, method, note)
                paymentTarget = null
            }
        )
    }

    udhariPayTarget?.let { target ->
        RecordUdhariPaymentDialog(
            udhari = target,
            onDismiss = { udhariPayTarget = null },
            onSubmit = { amt, method, note ->
                onRecordUdhariPayment(target.id, amt, method, note)
                udhariPayTarget = null
            }
        )
    }

    if (showAddUdhariDialog) {
        AddStandaloneUdhariDialog(
            onDismiss = { showAddUdhariDialog = false },
            onSave = { name, mobile, plate, bike, desc, amt, notes ->
                onAddStandaloneUdhari(name, mobile, plate, bike, desc, amt, notes)
                showAddUdhariDialog = false
            }
        )
    }

    deleteInvoiceTarget?.let { target ->
        ConfirmDestructiveDialog(
            title = s.confirmDeleteInvoiceTitle(target.invoice.invoiceNumber),
            message = s.confirmDeleteInvoiceMsg,
            onConfirm = {
                onDeleteInvoice(target.invoice.id)
                deleteInvoiceTarget = null
            },
            onDismiss = { deleteInvoiceTarget = null }
        )
    }

    deleteUdhariTarget?.let { target ->
        ConfirmDestructiveDialog(
            title = s.confirmDeleteUdhariTitle(target.customerName),
            message = "${MoneyUtils.formatInr(target.balanceUdhariPaise)}",
            onConfirm = {
                onDeleteUdhari(target.id)
                deleteUdhariTarget = null
            },
            onDismiss = { deleteUdhariTarget = null }
        )
    }

    deletePaidTarget?.let { target ->
        ConfirmDestructiveDialog(
            title = s.confirmDeletePaidTitle,
            message = "${MoneyUtils.formatInr(target.amountPaidPaise)}",
            onConfirm = {
                onDeletePaid(target.id)
                deletePaidTarget = null
            },
            onDismiss = { deletePaidTarget = null }
        )
    }
}

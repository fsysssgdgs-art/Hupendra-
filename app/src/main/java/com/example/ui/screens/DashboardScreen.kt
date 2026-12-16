package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DashboardStats
import com.example.data.local.InvoiceFullRecord
import com.example.data.local.WorkshopProfileEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.components.WorkshopCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BrassHighlight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PartialAmber
import com.example.ui.theme.UnpaidRed
import com.example.util.DateUtils
import com.example.util.MoneyUtils

@Composable
fun DashboardScreen(
    stats: DashboardStats,
    workshop: WorkshopProfileEntity?,
    recentInvoices: List<InvoiceFullRecord>,
    onNewBilling: () -> Unit,
    onOpenDailySales: () -> Unit,
    onOpenOutstanding: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInvoiceDetail: (Long) -> Unit,
    onOpenAllInvoices: () -> Unit
) {
    val s = LocalAppStrings.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Executive Heritage Hero Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = NavyPrimary,
                border = androidx.compose.foundation.BorderStroke(1.dp, BrassHighlight.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_workshop_hero),
                        contentDescription = s.appName,
                        contentScale = ContentScale.Crop,
                        alpha = 0.2f,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        NavyPrimary.copy(alpha = 0.96f),
                                        NavyPrimary.copy(alpha = 0.78f)
                                    )
                                )
                            )
                    )
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = s.executiveTagline.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassHighlight
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = workshop?.workshopName?.takeIf { it.isNotBlank() }
                                ?: s.appName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val subtitleText = if (workshop == null || workshop.workshopName.isBlank()) {
                            s.dashboardSubtitleDefault
                        } else {
                            listOfNotNull(
                                workshop.ownerName.takeIf { it.isNotBlank() }?.let { "${s.proprietorPrefix}: $it" },
                                workshop.city.takeIf { it.isNotBlank() },
                                workshop.mobileNumber.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                        }
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFDCE4EF)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onNewBilling,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFAF9F6),
                                    contentColor = NavyPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_new_billing_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.newInvoiceBtn, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenSettings,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BrassHighlight),
                                border = androidx.compose.foundation.BorderStroke(1.dp, BrassHighlight.copy(alpha = 0.7f)),
                                modifier = Modifier.testTag("dashboard_settings_button")
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = s.profileBtn, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.profileBtn, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // 4 Essential Workshop KPIs (2x2 Grid — Today's Sales & Received auto-reset daily)
        item {
            val todayDateText = DateUtils.formatDate(stats.currentDayMillis)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                KpiMetricCard(
                    title = s.todaysSales,
                    value = MoneyUtils.formatInr(stats.todaysSalesPaise),
                    icon = Icons.Default.Today,
                    accentColor = NavySecondary,
                    subtitle = "$todayDateText • ${s.daily.billsCountLabel(stats.todaysBillsCount)}",
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onOpenDailySales() }
                        .testTag("dashboard_todays_sales_card")
                )
                KpiMetricCard(
                    title = s.daily.todaysReceived,
                    value = MoneyUtils.formatInr(stats.todaysReceivedPaise),
                    icon = Icons.Default.AccountBalanceWallet,
                    accentColor = PaidGreen,
                    subtitle = todayDateText,
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onOpenDailySales() }
                        .testTag("dashboard_todays_received_card")
                )
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                KpiMetricCard(
                    title = s.pendingUdhari,
                    value = MoneyUtils.formatInr(maxOf(stats.totalOutstandingPaise, stats.totalUdhariBalancePaise)),
                    icon = Icons.Default.ErrorOutline,
                    accentColor = UnpaidRed,
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onOpenOutstanding() }
                )
                KpiMetricCard(
                    title = s.totalBills,
                    value = stats.totalInvoices.toString(),
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    accentColor = NavyPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onOpenAllInvoices() }
                )
            }
        }

        // Status Breakdown Bar
        item {
            WorkshopCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = s.statusBreakdown,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StatusCountPill(
                            label = s.statusPaid,
                            count = stats.paidInvoicesCount,
                            color = PaidGreen,
                            icon = Icons.Default.CheckCircle,
                            modifier = Modifier.weight(1f)
                        )
                        StatusCountPill(
                            label = s.statusPartial,
                            count = stats.partiallyPaidInvoicesCount,
                            color = PartialAmber,
                            icon = Icons.Default.HourglassBottom,
                            modifier = Modifier.weight(1f)
                        )
                        StatusCountPill(
                            label = s.statusUnpaid,
                            count = stats.unpaidInvoicesCount,
                            color = UnpaidRed,
                            icon = Icons.Default.ErrorOutline,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Recent Bills Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = s.recentInvoices,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (recentInvoices.isNotEmpty()) {
                    OutlinedButton(onClick = onOpenAllInvoices) {
                        Text(s.viewAll)
                    }
                }
            }
        }

        if (recentInvoices.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Build,
                    title = s.noInvoicesYetTitle,
                    message = s.noInvoicesYetMsg,
                    actionLabel = s.createFirstInvoice,
                    onAction = onNewBilling
                )
            }
        } else {
            items(recentInvoices.take(5), key = { it.invoice.id }) { record ->
                val inv = record.invoice
                WorkshopCard(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onOpenInvoiceDetail(inv.id) }
                        .testTag("dashboard_invoice_${inv.invoiceNumber}")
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
                                text = inv.invoiceNumber,
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${inv.customerName} • ${inv.bikeBrand} ${inv.bikeModel}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val plate = inv.vehicleNumberPlate.takeIf { it.isNotBlank() }?.let { "$it • " } ?: ""
                            Text(
                                text = "$plate${DateUtils.formatDate(inv.invoiceDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = MoneyUtils.formatInr(inv.grandTotalPaise),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            PaymentStatusBadge(status = inv.paymentStatus)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCountPill(
    label: String,
    count: Int,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.08f),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = color,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

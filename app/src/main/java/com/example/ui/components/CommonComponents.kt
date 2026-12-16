package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.InvoiceFullRecord
import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.data.local.UdhariRecordEntity
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PaidGreen
import com.example.ui.theme.PaidGreenBg
import com.example.ui.theme.PartialAmber
import com.example.ui.theme.PartialAmberBg
import com.example.ui.theme.UnpaidRed
import com.example.ui.theme.UnpaidRedBg
import com.example.util.DateUtils
import com.example.util.MoneyUtils

@Composable
fun PaymentStatusBadge(
    status: PaymentStatus,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val (bg, fg) = when (status) {
        PaymentStatus.PAID -> PaidGreenBg to PaidGreen
        PaymentStatus.PARTIALLY_PAID -> PartialAmberBg to PartialAmber
        PaymentStatus.UNPAID -> UnpaidRedBg to UnpaidRed
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.8.dp, fg.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Text(
            text = s.statusLabel(status),
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun UdhariStatusBadge(
    status: String,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val (bg, fg) = when (status.uppercase()) {
        "SETTLED" -> PaidGreenBg to PaidGreen
        "PARTIAL" -> PartialAmberBg to PartialAmber
        else -> UnpaidRedBg to UnpaidRed
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.8.dp, fg.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Text(
            text = s.udhariStatusLabel(status),
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun WorkshopCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        content = content
    )
}

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    WorkshopCard(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(accentColor.copy(alpha = 0.85f))
        )
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(accentColor.copy(alpha = 0.1f), RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    WorkshopCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(
                        MaterialTheme.colorScheme.primaryContainer,
                        RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ConfirmDestructiveDialog(
    title: String,
    message: String,
    confirmLabel: String? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = UnpaidRed
            )
        },
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = UnpaidRed),
                modifier = Modifier.testTag("confirm_destructive_button")
            ) {
                Text(confirmLabel ?: s.deleteCommon, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancelCommon)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordPaymentDialog(
    record: InvoiceFullRecord,
    onDismiss: () -> Unit,
    onSubmit: (amountText: String, method: PaymentMethod, note: String) -> Unit
) {
    val s = LocalAppStrings.current
    val inv = record.invoice
    var amountText by remember(inv.id) {
        mutableStateOf(MoneyUtils.paiseToEditableString(inv.remainingDuePaise))
    }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var note by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("${s.recordPaymentTitle} • ${inv.invoiceNumber}")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val platePart = inv.vehicleNumberPlate.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                Text(
                    text = "${inv.customerName}$platePart\n${s.remainingDueUdhari}: ${MoneyUtils.formatInr(inv.remainingDuePaise)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = sanitizeDecimalInput(it)
                        localError = null
                    },
                    label = { Text(s.amountReceivedLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("record_payment_amount_input")
                )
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
                            selected = selectedMethod == method,
                            onClick = { selectedMethod = method },
                            label = { Text(s.paymentMethodLabel(method)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(s.paymentNoteOptLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (localError != null) {
                    Text(
                        text = localError!!,
                        color = UnpaidRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val paise = MoneyUtils.parseRupeesToPaise(amountText)
                    when {
                        paise == null || paise <= 0L -> localError = s.errPositiveAmount
                        paise > inv.remainingDuePaise -> localError =
                            s.errPaidExceedsTotal(MoneyUtils.formatInr(inv.remainingDuePaise))
                        else -> onSubmit(amountText, selectedMethod, note)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PaidGreen),
                modifier = Modifier.testTag("confirm_record_payment_button")
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.savePaymentBtn, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancelCommon)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordUdhariPaymentDialog(
    udhari: UdhariRecordEntity,
    onDismiss: () -> Unit,
    onSubmit: (amountText: String, method: PaymentMethod, note: String) -> Unit
) {
    val s = LocalAppStrings.current
    var amountText by remember(udhari.id) {
        mutableStateOf(MoneyUtils.paiseToEditableString(udhari.balanceUdhariPaise))
    }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var note by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.receiveUdhariTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${udhari.customerName} (${udhari.customerMobile})\n${s.remainingDueUdhari}: ${MoneyUtils.formatInr(udhari.balanceUdhariPaise)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = sanitizeDecimalInput(it)
                        localError = null
                    },
                    label = { Text(s.amountReceivedLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = selectedMethod == method,
                            onClick = { selectedMethod = method },
                            label = { Text(s.paymentMethodLabel(method)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(s.paymentNoteOptLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (localError != null) {
                    Text(localError!!, color = UnpaidRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val paise = MoneyUtils.parseRupeesToPaise(amountText)
                    when {
                        paise == null || paise <= 0L -> localError = s.errPositiveAmount
                        paise > udhari.balanceUdhariPaise -> localError =
                            s.errPaidExceedsTotal(MoneyUtils.formatInr(udhari.balanceUdhariPaise))
                        else -> onSubmit(amountText, selectedMethod, note)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PaidGreen)
            ) {
                Text(s.saveToPaidBtn, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancelCommon) }
        }
    )
}

@Composable
fun AddStandaloneUdhariDialog(
    onDismiss: () -> Unit,
    onSave: (
        customerName: String,
        mobile: String,
        numberPlate: String,
        bikeDetails: String,
        description: String,
        amountText: String,
        notes: String
    ) -> Unit
) {
    val s = LocalAppStrings.current
    var customerName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var numberPlate by remember { mutableStateOf("") }
    var bikeDetails by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.addUdhariTitle) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it; errorMsg = null },
                    label = { Text(s.customerFullNameLabel) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it; errorMsg = null },
                    label = { Text(s.mobileNumberLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = numberPlate,
                    onValueChange = { numberPlate = it.uppercase() },
                    label = { Text(s.numberPlateLabel) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bikeDetails,
                    onValueChange = { bikeDetails = it },
                    label = { Text("${s.bikeBrandLabel.replace("*", "").trim()} / ${s.bikeModelLabel.replace("*", "").trim()}") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; errorMsg = null },
                    label = { Text(s.udhariDescLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = sanitizeDecimalInput(it); errorMsg = null },
                    label = { Text(s.udhariAmountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(s.paymentNoteOptLabel) },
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
                    val paise = MoneyUtils.parseRupeesToPaise(amountText)
                    when {
                        customerName.isBlank() -> errorMsg = s.errCustomerNameReq
                        mobile.filter { it.isDigit() }.length < 7 -> errorMsg = s.errValidMobileReq
                        description.isBlank() -> errorMsg = s.errUdhariDescReq
                        paise == null || paise <= 0L -> errorMsg = s.errPositiveAmount
                        else -> onSave(customerName, mobile, numberPlate, bikeDetails, description, amountText, notes)
                    }
                }
            ) {
                Text(s.saveUdhariBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancelCommon) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateSelectorField(
    label: String,
    dateMillis: Long?,
    onDateSelected: (Long?) -> Unit,
    allowClear: Boolean = false,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var showPicker by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = { showPicker = true },
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small
    ) {
        Icon(Icons.Default.CalendarToday, contentDescription = label, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (dateMillis != null) "$label: ${DateUtils.formatDate(dateMillis)}" else "$label: ${s.notSetLabel}",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }

    if (showPicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { onDateSelected(it) }
                        showPicker = false
                    }
                ) { Text(s.selectDateBtn) }
            },
            dismissButton = {
                Row {
                    if (allowClear && dateMillis != null) {
                        TextButton(onClick = {
                            onDateSelected(null)
                            showPicker = false
                        }) { Text(s.clearDateBtn) }
                    }
                    TextButton(onClick = { showPicker = false }) { Text(s.cancelCommon) }
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

fun sanitizeDecimalInput(raw: String): String {
    val filtered = StringBuilder()
    var seenDot = false
    for (ch in raw) {
        if (ch.isDigit()) {
            filtered.append(ch)
        } else if (ch == '.' && !seenDot) {
            if (filtered.isEmpty()) filtered.append('0')
            filtered.append('.')
            seenDot = true
        }
    }
    return filtered.toString()
}

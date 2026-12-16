package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.InvoiceFullRecord
import com.example.data.local.UdhariRecordEntity
import com.example.data.local.WorkshopProfileEntity
import java.io.File
import java.net.URLEncoder

object WhatsAppUtils {

    fun normalizePhoneForWhatsApp(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits"
            digits.startsWith("0") && digits.length == 11 -> "91${digits.drop(1)}"
            else -> digits
        }
    }

    fun buildPaymentReminderMessage(
        record: InvoiceFullRecord,
        workshop: WorkshopProfileEntity?
    ): String {
        val inv = record.invoice
        val shopName = workshop?.workshopName?.takeIf { it.isNotBlank() } ?: "GearUp Pro Workshop"
        val shopPhone = workshop?.mobileNumber?.takeIf { it.isNotBlank() } ?: ""
        val platePart = inv.vehicleNumberPlate.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
        return buildString {
            append("Hello ${inv.customerName},\n\n")
            append("Gentle payment reminder from $shopName regarding service for your ")
            append("${inv.bikeBrand} ${inv.bikeModel}$platePart.\n")
            append("Invoice No: ${inv.invoiceNumber}\n")
            append("Date: ${DateUtils.formatDate(inv.invoiceDate)}\n")
            append("Total Bill: ${MoneyUtils.formatInr(inv.grandTotalPaise)}\n")
            append("Paid Amount: ${MoneyUtils.formatInr(inv.paidAmountPaise)}\n")
            append("Remaining Udhari / Due: ${MoneyUtils.formatInr(inv.remainingDuePaise)}\n\n")
            append("Kindly settle the remaining balance at your earliest convenience. ")
            if (shopPhone.isNotBlank()) {
                append("For any queries, call us at $shopPhone. ")
            }
            append("Thank you!")
        }
    }

    fun buildUdhariReminderMessage(
        udhari: UdhariRecordEntity,
        workshop: WorkshopProfileEntity?
    ): String {
        val shopName = workshop?.workshopName?.takeIf { it.isNotBlank() } ?: "GearUp Pro Workshop"
        val shopPhone = workshop?.mobileNumber?.takeIf { it.isNotBlank() } ?: ""
        return buildString {
            append("Hello ${udhari.customerName},\n\n")
            append("Gentle Udhari balance reminder from $shopName.\n")
            if (udhari.invoiceNumber.isNotBlank()) {
                append("Invoice No: ${udhari.invoiceNumber}\n")
            }
            if (udhari.bikeDetails.isNotBlank() || udhari.vehicleNumberPlate.isNotBlank()) {
                append("Vehicle: ${udhari.bikeDetails} ${udhari.vehicleNumberPlate}\n".trim() + "\n")
            }
            append("Work / Item: ${udhari.description}\n")
            append("Date: ${DateUtils.formatDate(udhari.udhariDate)}\n")
            append("Total Udhari: ${MoneyUtils.formatInr(udhari.totalUdhariPaise)}\n")
            append("Paid: ${MoneyUtils.formatInr(udhari.paidAgainstUdhariPaise)}\n")
            append("Remaining Balance: ${MoneyUtils.formatInr(udhari.balanceUdhariPaise)}\n\n")
            append("Kindly settle the balance when convenient. ")
            if (shopPhone.isNotBlank()) append("Contact: $shopPhone. ")
            append("Thank you!")
        }
    }

    fun buildInvoiceShareMessage(
        record: InvoiceFullRecord,
        workshop: WorkshopProfileEntity?
    ): String {
        val inv = record.invoice
        val shopName = workshop?.workshopName?.takeIf { it.isNotBlank() } ?: "GearUp Pro Workshop"
        val platePart = inv.vehicleNumberPlate.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
        return buildString {
            append("Invoice ${inv.invoiceNumber} from $shopName\n")
            append("Customer: ${inv.customerName}\n")
            append("Vehicle: ${inv.bikeBrand} ${inv.bikeModel}$platePart\n")
            append("Total: ${MoneyUtils.formatInr(inv.grandTotalPaise)} | ")
            append("Paid: ${MoneyUtils.formatInr(inv.paidAmountPaise)} | ")
            append("Due: ${MoneyUtils.formatInr(inv.remainingDuePaise)}\n")
            append("Status: ${inv.paymentStatus.displayLabel}\n")
            append("Thank you for visiting $shopName!")
        }
    }

    fun openWhatsAppMessage(context: Context, rawPhone: String, message: String): Boolean {
        val phone = normalizePhoneForWhatsApp(rawPhone)
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = if (phone.isNotBlank()) {
            Uri.parse("https://wa.me/$phone?text=$encoded")
        } else {
            Uri.parse("https://wa.me/?text=$encoded")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun sharePdfFile(
        context: Context,
        pdfFile: File,
        subject: String,
        message: String
    ): Boolean {
        if (!pdfFile.exists()) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Share Invoice PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun openPdfFile(context: Context, pdfFile: File): Boolean {
        if (!pdfFile.exists()) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}

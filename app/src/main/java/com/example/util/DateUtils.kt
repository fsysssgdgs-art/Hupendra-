package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val displayDateFmt = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
    private val displayDateTimeFmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
    private val invoiceCodeDateFmt = SimpleDateFormat("yyyyMMdd", Locale.ENGLISH)
    private val fileTimestampFmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ENGLISH)
    private val isoDateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)

    fun formatDate(epochMillis: Long): String {
        return synchronized(displayDateFmt) { displayDateFmt.format(Date(epochMillis)) }
    }

    fun formatDateTime(epochMillis: Long): String {
        return synchronized(displayDateTimeFmt) { displayDateTimeFmt.format(Date(epochMillis)) }
    }

    fun formatInvoiceDateCode(epochMillis: Long): String {
        return synchronized(invoiceCodeDateFmt) { invoiceCodeDateFmt.format(Date(epochMillis)) }
    }

    fun formatFileTimestamp(epochMillis: Long = System.currentTimeMillis()): String {
        return synchronized(fileTimestampFmt) { fileTimestampFmt.format(Date(epochMillis)) }
    }

    fun formatIsoDate(epochMillis: Long): String {
        return synchronized(isoDateFmt) { isoDateFmt.format(Date(epochMillis)) }
    }

    fun startOfDayMillis(epochMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDayMillis(epochMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }
}

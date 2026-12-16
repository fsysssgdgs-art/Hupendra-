package com.example.util

import com.example.data.local.DailySalesRecordEntity
import com.example.data.local.InvoiceEntity
import com.example.data.local.PaidRecordEntity

data class TodaySalesSummary(
    val dateKey: String,
    val dayStartMillis: Long,
    val billsCount: Int,
    val totalSalesPaise: Long,
    val totalReceivedPaise: Long
)

object DailySalesCalculator {

    /**
     * Calculates sales, received cash, and bill count strictly for [targetDateKey] (yyyy-MM-dd).
     * When the calendar date changes, any new dateKey with no bills/payments yields 0.
     */
    fun computeForDate(
        invoices: List<InvoiceEntity>,
        paidRecords: List<PaidRecordEntity>,
        targetDateKey: String,
        targetDayMillis: Long = System.currentTimeMillis()
    ): TodaySalesSummary {
        var sales = 0L
        var bills = 0
        for (inv in invoices) {
            if (DateUtils.formatIsoDate(inv.invoiceDate) == targetDateKey) {
                sales += inv.grandTotalPaise
                bills++
            }
        }
        var received = 0L
        for (paid in paidRecords) {
            if (DateUtils.formatIsoDate(paid.paidDate) == targetDateKey) {
                received += paid.amountPaidPaise
            }
        }
        return TodaySalesSummary(
            dateKey = targetDateKey,
            dayStartMillis = DateUtils.startOfDayMillis(targetDayMillis),
            billsCount = bills,
            totalSalesPaise = sales,
            totalReceivedPaise = received
        )
    }

    /**
     * Aggregates all invoices and paid records into saved per-date summaries sorted newest first.
     */
    fun buildDailyRecords(
        invoices: List<InvoiceEntity>,
        paidRecords: List<PaidRecordEntity>,
        updatedAt: Long = System.currentTimeMillis()
    ): List<DailySalesRecordEntity> {
        data class MutableDayAgg(
            val dateMillis: Long,
            var billsCount: Int = 0,
            var salesPaise: Long = 0L,
            var receivedPaise: Long = 0L
        )

        val map = linkedMapOf<String, MutableDayAgg>()

        for (inv in invoices) {
            val key = DateUtils.formatIsoDate(inv.invoiceDate)
            val dayStart = DateUtils.startOfDayMillis(inv.invoiceDate)
            val agg = map.getOrPut(key) { MutableDayAgg(dateMillis = dayStart) }
            agg.billsCount += 1
            agg.salesPaise += inv.grandTotalPaise
        }

        for (paid in paidRecords) {
            val key = DateUtils.formatIsoDate(paid.paidDate)
            val dayStart = DateUtils.startOfDayMillis(paid.paidDate)
            val agg = map.getOrPut(key) { MutableDayAgg(dateMillis = dayStart) }
            agg.receivedPaise += paid.amountPaidPaise
        }

        return map.entries
            .sortedByDescending { it.key }
            .map { (key, agg) ->
                DailySalesRecordEntity(
                    dateKey = key,
                    dateMillis = agg.dateMillis,
                    billsCount = agg.billsCount,
                    totalSalesPaise = agg.salesPaise,
                    totalReceivedPaise = agg.receivedPaise,
                    updatedAt = updatedAt
                )
            }
    }
}

package com.example.util

import com.example.data.local.PaymentStatus
import kotlin.math.abs
import kotlin.math.roundToLong

data class BillCalculationResult(
    val partsTotalPaise: Long,
    val labourTotalPaise: Long,
    val subtotalPaise: Long,
    val discountPaise: Long,
    val grandTotalPaise: Long,
    val paidAmountPaise: Long,
    val remainingDuePaise: Long,
    val paymentStatus: PaymentStatus
)

object MoneyUtils {

    /**
     * Parses a decimal rupee input string (e.g. "1250.50" or "500") into exact integer paise.
     * Returns null if invalid or negative.
     */
    fun parseRupeesToPaise(input: String): Long? {
        val cleaned = input.trim().replace(",", "")
        if (cleaned.isEmpty()) return 0L
        val parsed = cleaned.toDoubleOrNull() ?: return null
        if (parsed.isNaN() || parsed.isInfinite() || parsed < 0.0) return null
        return (parsed * 100.0).roundToLong()
    }

    /**
     * Formats integer paise into rupee input string suitable for text fields (e.g. "1250" or "1250.50").
     */
    fun paiseToEditableString(paise: Long): String {
        if (paise <= 0L) return ""
        val rupees = paise / 100L
        val remPaise = paise % 100L
        return if (remPaise == 0L) {
            rupees.toString()
        } else {
            val decimal = remPaise.toString().padStart(2, '0').trimEnd('0')
            "$rupees.$decimal"
        }
    }

    /**
     * Deterministic Indian Rupee currency formatting (e.g. 12345678 paise -> "₹1,23,456.78").
     */
    fun formatInr(paise: Long): String {
        val isNegative = paise < 0L
        val absPaise = abs(paise)
        val wholeRupees = absPaise / 100L
        val cents = absPaise % 100L

        val formattedWhole = formatIndianGrouping(wholeRupees)
        val formattedCents = cents.toString().padStart(2, '0')
        val prefix = if (isNegative) "-₹" else "₹"
        return "$prefix$formattedWhole.$formattedCents"
    }

    private fun formatIndianGrouping(number: Long): String {
        val s = number.toString()
        if (s.length <= 3) return s
        val lastThree = s.takeLast(3)
        val rest = s.dropLast(3)
        val sb = StringBuilder()
        var count = 0
        for (i in rest.length - 1 downTo 0) {
            sb.append(rest[i])
            count++
            if (count == 2 && i != 0) {
                sb.append(',')
                count = 0
            }
        }
        return sb.reverse().toString() + "," + lastThree
    }

    fun calculatePartTotalPaise(quantity: Int, sellingPricePaise: Long): Long {
        val safeQty = quantity.coerceAtLeast(0).toLong()
        val safePrice = sellingPricePaise.coerceAtLeast(0L)
        return safeQty * safePrice
    }

    fun calculateBill(
        partTotalsPaise: List<Long>,
        labourChargesPaise: List<Long>,
        rawDiscountPaise: Long,
        rawPaidPaise: Long
    ): BillCalculationResult {
        val partsTotal = partTotalsPaise.sumOf { it.coerceAtLeast(0L) }
        val labourTotal = labourChargesPaise.sumOf { it.coerceAtLeast(0L) }
        val subtotal = partsTotal + labourTotal
        val discount = rawDiscountPaise.coerceIn(0L, subtotal)
        val grandTotal = (subtotal - discount).coerceAtLeast(0L)
        val paid = rawPaidPaise.coerceIn(0L, grandTotal)
        val remainingDue = (grandTotal - paid).coerceAtLeast(0L)
        val status = determinePaymentStatus(grandTotal, paid)
        return BillCalculationResult(
            partsTotalPaise = partsTotal,
            labourTotalPaise = labourTotal,
            subtotalPaise = subtotal,
            discountPaise = discount,
            grandTotalPaise = grandTotal,
            paidAmountPaise = paid,
            remainingDuePaise = remainingDue,
            paymentStatus = status
        )
    }

    fun determinePaymentStatus(grandTotalPaise: Long, paidAmountPaise: Long): PaymentStatus {
        return when {
            grandTotalPaise == 0L -> PaymentStatus.PAID
            paidAmountPaise <= 0L -> PaymentStatus.UNPAID
            paidAmountPaise >= grandTotalPaise -> PaymentStatus.PAID
            else -> PaymentStatus.PARTIALLY_PAID
        }
    }
}

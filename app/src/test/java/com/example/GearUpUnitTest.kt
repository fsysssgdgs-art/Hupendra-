package com.example

import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.ui.BillingFormState
import com.example.ui.BillingPartDraft
import com.example.ui.BillingServiceDraft
import com.example.ui.components.sanitizeDecimalInput
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
import com.example.util.DateUtils
import com.example.util.MoneyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GearUpUnitTest {

    @Test
    fun moneyUtils_exactPaiseAndIndianFormatting() {
        assertEquals("₹0.00", MoneyUtils.formatInr(0L))
        assertEquals("₹1,250.50", MoneyUtils.formatInr(125050L))
        assertEquals("₹1,23,456.78", MoneyUtils.formatInr(12345678L))
        assertEquals(12550L, MoneyUtils.parseRupeesToPaise("125.50"))
        assertEquals(0L, MoneyUtils.parseRupeesToPaise(""))
        assertNull(MoneyUtils.parseRupeesToPaise("-10"))
        assertNull(MoneyUtils.parseRupeesToPaise("abc"))
    }

    @Test
    fun billingFormState_liveCalculationsAndPaymentStatusTransitions() {
        val state = BillingFormState(
            invoiceNumber = "INV-20261215-001",
            customerName = "Amit Sharma",
            mobileNumber = "9123456789",
            vehicleNumberPlate = "MH12AB1234",
            bikeBrand = "Honda",
            bikeModel = "CB350",
            parts = listOf(
                BillingPartDraft(
                    partName = "Engine Oil 10W30",
                    quantityText = "2",
                    sellingPriceText = "500"
                ),
                BillingPartDraft(
                    partName = "Oil Filter",
                    quantityText = "1",
                    sellingPriceText = "200"
                )
            ),
            services = listOf(
                BillingServiceDraft(serviceName = "Full Servicing", workDescription = "Wash & tune", priceText = "500"),
                BillingServiceDraft(serviceName = "Brake Work", workDescription = "Pad clean", priceText = "250")
            ),
            discountText = "100",
            initialPaymentText = "0",
            initialPaymentMethod = PaymentMethod.UPI
        )

        val unpaidCalc = state.calculation
        assertEquals(120000L, unpaidCalc.partsTotalPaise)
        assertEquals(75000L, unpaidCalc.labourTotalPaise)
        assertEquals(195000L, unpaidCalc.subtotalPaise)
        assertEquals(185000L, unpaidCalc.grandTotalPaise)
        assertEquals(0L, unpaidCalc.paidAmountPaise)
        assertEquals(185000L, unpaidCalc.remainingDuePaise)
        assertEquals(PaymentStatus.UNPAID, unpaidCalc.paymentStatus)

        val partialCalc = state.copy(initialPaymentText = "1000").calculation
        assertEquals(100000L, partialCalc.paidAmountPaise)
        assertEquals(85000L, partialCalc.remainingDuePaise)
        assertEquals(PaymentStatus.PARTIALLY_PAID, partialCalc.paymentStatus)

        val paidCalc = state.copy(initialPaymentText = "1850").calculation
        assertEquals(185000L, paidCalc.paidAmountPaise)
        assertEquals(0L, paidCalc.remainingDuePaise)
        assertEquals(PaymentStatus.PAID, paidCalc.paymentStatus)
    }

    @Test
    fun sanitizeDecimalAndBilingualStrings_workCorrectly() {
        assertEquals("1250.59", sanitizeDecimalInput("12a50.5.9"))
        assertEquals("0.25", sanitizeDecimalInput(".25"))
        assertEquals("पेड (पूर्ण)", stringsFor(AppLanguage.HINDI).statusLabel(PaymentStatus.PAID))
        assertEquals("PAID", stringsFor(AppLanguage.ENGLISH).statusLabel(PaymentStatus.PAID))
    }

    @Test
    fun dateUtils_dayRangeBoundsAreOrdered() {
        val now = System.currentTimeMillis()
        val start = DateUtils.startOfDayMillis(now)
        val end = DateUtils.endOfDayMillis(now)
        assertTrue(start <= now)
        assertTrue(now <= end)
        assertEquals(8, DateUtils.formatInvoiceDateCode(now).length)
    }
}

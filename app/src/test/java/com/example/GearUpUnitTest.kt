package com.example

import com.example.data.local.InvoiceEntity
import com.example.data.local.PaidRecordEntity
import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.data.local.UdhariRecordEntity
import com.example.data.local.WorkshopProfileEntity
import com.example.ui.BillingFormState
import com.example.ui.BillingPartDraft
import com.example.ui.BillingServiceDraft
import com.example.ui.components.sanitizeDecimalInput
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
import com.example.util.DailySalesCalculator
import com.example.util.DateUtils
import com.example.util.MoneyUtils
import com.example.util.WhatsAppUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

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

    @Test
    fun dailySalesCalculator_resetsToZeroOnDateChangeAndPreservesSavedDailyHistory() {
        val day1Millis = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 15, 14, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val day2Millis = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 16, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val day1Key = DateUtils.formatIsoDate(day1Millis)
        val day2Key = DateUtils.formatIsoDate(day2Millis)
        assertEquals("2026-12-15", day1Key)
        assertEquals("2026-12-16", day2Key)

        val invoices = listOf(
            InvoiceEntity(
                id = 1L,
                invoiceNumber = "INV-20261215-001",
                invoiceDate = day1Millis,
                customerId = 1L,
                vehicleId = 1L,
                customerCode = "CUST-0001",
                customerName = "Rahul Verma",
                customerMobile = "9876543210",
                bikeBrand = "Honda",
                bikeModel = "Activa",
                serviceDate = day1Millis,
                partsTotalPaise = 100000L,
                labourTotalPaise = 50000L,
                subtotalPaise = 150000L,
                discountPaise = 0L,
                grandTotalPaise = 150000L,
                paidAmountPaise = 100000L,
                remainingDuePaise = 50000L,
                paymentStatus = PaymentStatus.PARTIALLY_PAID
            )
        )
        val paidRecords = listOf(
            PaidRecordEntity(
                id = 1L,
                invoiceId = 1L,
                invoiceNumber = "INV-20261215-001",
                customerName = "Rahul Verma",
                customerMobile = "9876543210",
                amountPaidPaise = 100000L,
                paymentMethod = PaymentMethod.CASH,
                paidDate = day1Millis
            )
        )

        // Day 1 shows Day 1 totals
        val day1Today = DailySalesCalculator.computeForDate(invoices, paidRecords, day1Key, day1Millis)
        assertEquals(150000L, day1Today.totalSalesPaise)
        assertEquals(100000L, day1Today.totalReceivedPaise)
        assertEquals(1, day1Today.billsCount)

        // When date changes to Day 2, Today's Sales and Received reset to 0
        val day2Today = DailySalesCalculator.computeForDate(invoices, paidRecords, day2Key, day2Millis)
        assertEquals(0L, day2Today.totalSalesPaise)
        assertEquals(0L, day2Today.totalReceivedPaise)
        assertEquals(0, day2Today.billsCount)

        // Day 1 remains saved with its dateKey and totals
        val savedHistory = DailySalesCalculator.buildDailyRecords(invoices, paidRecords)
        assertEquals(1, savedHistory.size)
        assertEquals("2026-12-15", savedHistory.first().dateKey)
        assertEquals(150000L, savedHistory.first().totalSalesPaise)
        assertEquals(100000L, savedHistory.first().totalReceivedPaise)
        assertEquals(1, savedHistory.first().billsCount)
    }

    @Test
    fun udhariReminderMessage_respectsSelectedAppLanguage() {
        val workshop = WorkshopProfileEntity(
            workshopName = "Sharma Bike Care",
            mobileNumber = "9876543210"
        )
        val udhari = UdhariRecordEntity(
            id = 1L,
            invoiceNumber = "INV-20261216-001",
            customerName = "Ramesh Kumar",
            customerMobile = "9123456789",
            vehicleNumberPlate = "MH12AB1234",
            bikeDetails = "Hero Splendor",
            description = "Full Service",
            totalUdhariPaise = 150000L,
            paidAgainstUdhariPaise = 50000L,
            balanceUdhariPaise = 100000L,
            status = "PARTIAL"
        )

        val hindiReminder = WhatsAppUtils.buildUdhariReminderMessage(udhari, workshop, AppLanguage.HINDI)
        assertTrue(hindiReminder.contains("नमस्ते Ramesh Kumar जी"))
        assertTrue(hindiReminder.contains("Sharma Bike Care"))
        assertTrue(hindiReminder.contains("बाकी बकाया: ₹1,000.00"))
        assertTrue(hindiReminder.contains("धन्यवाद!"))

        val englishReminder = WhatsAppUtils.buildUdhariReminderMessage(udhari, workshop, AppLanguage.ENGLISH)
        assertTrue(englishReminder.contains("Hello Ramesh Kumar"))
        assertTrue(englishReminder.contains("Gentle Udhari balance reminder from Sharma Bike Care"))
        assertTrue(englishReminder.contains("Remaining Balance: ₹1,000.00"))
        assertTrue(englishReminder.contains("Thank you!"))
    }
}

package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.local.InvoiceFullRecord
import com.example.data.local.PaymentStatus
import com.example.data.local.WorkshopProfileEntity
import com.example.util.DateUtils
import com.example.util.MoneyUtils
import java.io.File
import java.io.FileOutputStream

object InvoicePdfGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_LEFT = 36f
    private const val MARGIN_RIGHT = 559f
    private const val CONTENT_WIDTH = MARGIN_RIGHT - MARGIN_LEFT
    private const val MARGIN_TOP = 36f
    private const val PAGE_BOTTOM_LIMIT = 786f

    private val NAVY = Color.rgb(15, 41, 74)
    private val NAVY_LIGHT = Color.rgb(241, 245, 249)
    private val BORDER = Color.rgb(203, 213, 225)
    private val TEXT_DARK = Color.rgb(15, 23, 42)
    private val TEXT_MUTED = Color.rgb(71, 85, 105)
    private val GREEN_TEXT = Color.rgb(21, 128, 61)
    private val GREEN_BG = Color.rgb(220, 252, 231)
    private val AMBER_TEXT = Color.rgb(180, 83, 9)
    private val AMBER_BG = Color.rgb(254, 243, 199)
    private val RED_TEXT = Color.rgb(220, 38, 38)
    private val RED_BG = Color.rgb(254, 226, 226)

    fun getInternalPdfFile(context: Context, invoiceNumber: String): File {
        val dir = File(context.filesDir, "invoices").apply { mkdirs() }
        val safeName = invoiceNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return File(dir, "$safeName.pdf")
    }

    fun generateAndSavePdf(
        context: Context,
        record: InvoiceFullRecord,
        workshop: WorkshopProfileEntity?
    ): File {
        val outFile = getInternalPdfFile(context, record.invoice.invoiceNumber)
        val document = buildPdfDocument(record, workshop)
        try {
            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
        } finally {
            document.close()
        }
        return outFile
    }

    fun copyPdfToUri(context: Context, sourcePdf: File, targetUri: Uri): Boolean {
        if (!sourcePdf.exists()) return false
        return runCatching {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                sourcePdf.inputStream().use { input ->
                    input.copyTo(out)
                }
            } ?: return false
            true
        }.getOrDefault(false)
    }

    fun buildPdfDocument(
        record: InvoiceFullRecord,
        workshop: WorkshopProfileEntity?
    ): PdfDocument {
        val doc = PdfDocument()
        val inv = record.invoice
        val shopName = workshop?.workshopName?.takeIf { it.isNotBlank() } ?: "GearUp Pro Workshop"

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val whiteSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(219, 234, 254)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val sectionHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_DARK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val bodyBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_DARK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_MUTED
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val tableHeaderTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            color = BORDER
        }

        var pageNum = 1
        var currentPage = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = currentPage.canvas
        var y = MARGIN_TOP

        fun drawFooter(pageCanvas: Canvas, number: Int) {
            strokePaint.color = BORDER
            pageCanvas.drawLine(MARGIN_LEFT, 804f, MARGIN_RIGHT, 804f, strokePaint)
            val contactLine = buildList {
                add(shopName)
                workshop?.mobileNumber?.takeIf { it.isNotBlank() }?.let { add("Ph: $it") }
                workshop?.whatsappNumber?.takeIf { it.isNotBlank() }?.let { add("WA: $it") }
                workshop?.emailAddress?.takeIf { it.isNotBlank() }?.let { add(it) }
            }.joinToString("  |  ")
            pageCanvas.drawText(contactLine, MARGIN_LEFT, 818f, mutedPaint)
            val pageLabel = "Page $number"
            val pageW = mutedPaint.measureText(pageLabel)
            pageCanvas.drawText(pageLabel, MARGIN_RIGHT - pageW, 818f, mutedPaint)
        }

        fun startNewPage() {
            drawFooter(canvas, pageNum)
            doc.finishPage(currentPage)
            pageNum++
            currentPage = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            canvas = currentPage.canvas
            y = MARGIN_TOP
            fillPaint.color = NAVY
            canvas.drawRoundRect(RectF(MARGIN_LEFT, y, MARGIN_RIGHT, y + 28f), 4f, 4f, fillPaint)
            val contTitle = TextPaint(titlePaint).apply { textSize = 11f }
            canvas.drawText("$shopName — Invoice ${inv.invoiceNumber} (Continued)", MARGIN_LEFT + 10f, y + 18f, contTitle)
            y += 38f
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_BOTTOM_LIMIT) {
                startNewPage()
            }
        }

        // 1. Header Banner
        val logoBitmap = loadSafeLogoBitmap(workshop?.logoPath)
        val headerHeight = 96f
        fillPaint.color = NAVY
        canvas.drawRoundRect(RectF(MARGIN_LEFT, y, MARGIN_RIGHT, y + headerHeight), 8f, 8f, fillPaint)

        var textStartX = MARGIN_LEFT + 14f
        if (logoBitmap != null) {
            val logoBox = RectF(MARGIN_LEFT + 12f, y + 14f, MARGIN_LEFT + 76f, y + 78f)
            fillPaint.color = Color.WHITE
            canvas.drawRoundRect(logoBox, 6f, 6f, fillPaint)
            val dst = Rect(
                (logoBox.left + 4).toInt(),
                (logoBox.top + 4).toInt(),
                (logoBox.right - 4).toInt(),
                (logoBox.bottom - 4).toInt()
            )
            canvas.drawBitmap(logoBitmap, null, dst, null)
            logoBitmap.recycle()
            textStartX = MARGIN_LEFT + 88f
        }

        val maxShopTextWidth = (MARGIN_RIGHT - 150f - textStartX).toInt().coerceAtLeast(140)
        canvas.drawText(shopName, textStartX, y + 26f, titlePaint)
        val shopDetailsLines = buildList {
            workshop?.ownerName?.takeIf { it.isNotBlank() }?.let { add("Owner: $it") }
            val addr = listOfNotNull(
                workshop?.address?.takeIf { it.isNotBlank() },
                workshop?.city?.takeIf { it.isNotBlank() },
                workshop?.state?.takeIf { it.isNotBlank() }
            ).joinToString(", ")
            if (addr.isNotBlank()) add(addr)
            val phones = buildList {
                workshop?.mobileNumber?.takeIf { it.isNotBlank() }?.let { add("Mob: $it") }
                workshop?.whatsappNumber?.takeIf { it.isNotBlank() }?.let { add("WA: $it") }
            }.joinToString(" | ")
            if (phones.isNotBlank()) add(phones)
            workshop?.gstNumber?.takeIf { it.isNotBlank() }?.let { add("GSTIN: $it") }
            workshop?.emailAddress?.takeIf { it.isNotBlank() }?.let { add("Email: $it") }
        }.joinToString("\n")
        if (shopDetailsLines.isNotBlank()) {
            drawMultiline(canvas, shopDetailsLines, whiteSubPaint, textStartX, y + 34f, maxShopTextWidth)
        }

        val rightColX = MARGIN_RIGHT - 140f
        val invTagPaint = TextPaint(titlePaint).apply { textSize = 14f }
        canvas.drawText("TAX / SERVICE INVOICE", rightColX - 24f, y + 24f, invTagPaint)
        canvas.drawText("No: ${inv.invoiceNumber}", rightColX - 24f, y + 42f, whiteSubPaint)
        canvas.drawText("Date: ${DateUtils.formatDate(inv.invoiceDate)}", rightColX - 24f, y + 56f, whiteSubPaint)

        val (statusBg, statusFg) = when (inv.paymentStatus) {
            PaymentStatus.PAID -> GREEN_BG to GREEN_TEXT
            PaymentStatus.PARTIALLY_PAID -> AMBER_BG to AMBER_TEXT
            PaymentStatus.UNPAID -> RED_BG to RED_TEXT
        }
        val statusRect = RectF(rightColX - 24f, y + 64f, MARGIN_RIGHT - 12f, y + 84f)
        fillPaint.color = statusBg
        canvas.drawRoundRect(statusRect, 10f, 10f, fillPaint)
        val statusTextPaint = TextPaint(bodyBoldPaint).apply {
            color = statusFg
            textSize = 9f
        }
        val stLabel = inv.paymentStatus.displayLabel
        val stW = statusTextPaint.measureText(stLabel)
        canvas.drawText(stLabel, statusRect.centerX() - stW / 2f, statusRect.centerY() + 3.5f, statusTextPaint)

        y += headerHeight + 14f

        // 2. Customer & Vehicle Biodata Two-Column Card (No Variant, No Registration No)
        val custText = buildString {
            append("${inv.customerName} (${inv.customerCode})\n")
            append("Mobile: ${inv.customerMobile}")
            if (inv.customerWhatsapp.isNotBlank()) append(" | WA: ${inv.customerWhatsapp}")
            if (inv.customerAddress.isNotBlank()) append("\nAddress: ${inv.customerAddress}")
        }
        val vehText = buildString {
            append("${inv.bikeBrand} ${inv.bikeModel}")
            if (inv.vehicleNumberPlate.isNotBlank()) {
                append("\nNumber Plate: ${inv.vehicleNumberPlate}")
            }
            append("\nKM Reading: ${inv.kmReading} km")
            append("\nService Date: ${DateUtils.formatDate(inv.serviceDate)}")
            inv.nextServiceReminderDate?.let {
                append(" | Next Due: ${DateUtils.formatDate(it)}")
            }
        }
        val colWidth = (CONTENT_WIDTH - 12f) / 2f
        val custLayout = createStaticLayout(custText, bodyPaint, (colWidth - 20f).toInt())
        val vehLayout = createStaticLayout(vehText, bodyPaint, (colWidth - 20f).toInt())
        val boxHeight = maxOf(custLayout.height, vehLayout.height) + 34f

        ensureSpace(boxHeight + 12f)
        fillPaint.color = NAVY_LIGHT
        val leftBox = RectF(MARGIN_LEFT, y, MARGIN_LEFT + colWidth, y + boxHeight)
        val rightBox = RectF(MARGIN_LEFT + colWidth + 12f, y, MARGIN_RIGHT, y + boxHeight)
        canvas.drawRoundRect(leftBox, 6f, 6f, fillPaint)
        canvas.drawRoundRect(rightBox, 6f, 6f, fillPaint)
        strokePaint.color = BORDER
        canvas.drawRoundRect(leftBox, 6f, 6f, strokePaint)
        canvas.drawRoundRect(rightBox, 6f, 6f, strokePaint)

        canvas.drawText("BILL TO (CUSTOMER)", leftBox.left + 10f, y + 16f, sectionHeaderPaint)
        canvas.drawText("VEHICLE DETAILS", rightBox.left + 10f, y + 16f, sectionHeaderPaint)
        drawStaticLayout(canvas, custLayout, leftBox.left + 10f, y + 24f)
        drawStaticLayout(canvas, vehLayout, rightBox.left + 10f, y + 24f)

        y += boxHeight + 14f

        // 3. Parts & Accessories Table (NEVER includes purchasePricePaise)
        if (record.parts.isNotEmpty()) {
            fun drawPartsTableHeader() {
                fillPaint.color = NAVY
                canvas.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 22f, fillPaint)
                canvas.drawText("#", MARGIN_LEFT + 6f, y + 15f, tableHeaderTextPaint)
                canvas.drawText("PART / ACCESSORY", MARGIN_LEFT + 28f, y + 15f, tableHeaderTextPaint)
                canvas.drawText("QTY", MARGIN_LEFT + 315f, y + 15f, tableHeaderTextPaint)
                canvas.drawText("SELLING PRICE", MARGIN_LEFT + 365f, y + 15f, tableHeaderTextPaint)
                canvas.drawText("AMOUNT", MARGIN_LEFT + 462f, y + 15f, tableHeaderTextPaint)
                y += 22f
            }

            ensureSpace(50f)
            canvas.drawText("PARTS & ACCESSORIES", MARGIN_LEFT, y + 10f, sectionHeaderPaint)
            y += 16f
            drawPartsTableHeader()

            record.parts.forEachIndexed { idx, part ->
                val partLayout = createStaticLayout(part.partName, bodyPaint, 275)
                val rowHeight = maxOf(22f, partLayout.height + 10f)
                if (y + rowHeight > PAGE_BOTTOM_LIMIT) {
                    startNewPage()
                    canvas.drawText("PARTS & ACCESSORIES (Continued)", MARGIN_LEFT, y + 10f, sectionHeaderPaint)
                    y += 16f
                    drawPartsTableHeader()
                }
                if (idx % 2 == 1) {
                    fillPaint.color = NAVY_LIGHT
                    canvas.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + rowHeight, fillPaint)
                }
                strokePaint.color = BORDER
                canvas.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + rowHeight, strokePaint)

                canvas.drawText("${idx + 1}", MARGIN_LEFT + 6f, y + 14f, bodyPaint)
                drawStaticLayout(canvas, partLayout, MARGIN_LEFT + 28f, y + 5f)
                canvas.drawText("${part.quantity}", MARGIN_LEFT + 320f, y + 14f, bodyPaint)
                canvas.drawText(MoneyUtils.formatInr(part.sellingPricePaise), MARGIN_LEFT + 365f, y + 14f, bodyPaint)
                canvas.drawText(MoneyUtils.formatInr(part.totalPricePaise), MARGIN_LEFT + 462f, y + 14f, bodyBoldPaint)
                y += rowHeight
            }
            y += 12f
        }

        // 4. Services Table (Service Name + Work Description + Price)
        if (record.labours.isNotEmpty()) {
            fun drawServiceTableHeader() {
                fillPaint.color = NAVY
                canvas.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + 22f, fillPaint)
                canvas.drawText("#", MARGIN_LEFT + 6f, y + 15f, tableHeaderTextPaint)
                canvas.drawText("SERVICE NAME & WORK DESCRIPTION", MARGIN_LEFT + 28f, y + 15f, tableHeaderTextPaint)
                canvas.drawText("PRICE", MARGIN_LEFT + 462f, y + 15f, tableHeaderTextPaint)
                y += 22f
            }

            ensureSpace(50f)
            canvas.drawText("SERVICES", MARGIN_LEFT, y + 10f, sectionHeaderPaint)
            y += 16f
            drawServiceTableHeader()

            record.labours.forEachIndexed { idx, service ->
                val label = if (service.description.isNotBlank()) {
                    "${service.category}\n${service.description}"
                } else {
                    service.category
                }
                val serviceLayout = createStaticLayout(label, bodyPaint, 420)
                val rowHeight = maxOf(22f, serviceLayout.height + 10f)
                if (y + rowHeight > PAGE_BOTTOM_LIMIT) {
                    startNewPage()
                    canvas.drawText("SERVICES (Continued)", MARGIN_LEFT, y + 10f, sectionHeaderPaint)
                    y += 16f
                    drawServiceTableHeader()
                }
                if (idx % 2 == 1) {
                    fillPaint.color = NAVY_LIGHT
                    canvas.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + rowHeight, fillPaint)
                }
                strokePaint.color = BORDER
                canvas.drawRect(MARGIN_LEFT, y, MARGIN_RIGHT, y + rowHeight, strokePaint)

                canvas.drawText("${idx + 1}", MARGIN_LEFT + 6f, y + 14f, bodyPaint)
                drawStaticLayout(canvas, serviceLayout, MARGIN_LEFT + 28f, y + 5f)
                canvas.drawText(MoneyUtils.formatInr(service.chargePaise), MARGIN_LEFT + 462f, y + 14f, bodyBoldPaint)
                y += rowHeight
            }
            y += 14f
        }

        // 5. Totals Summary + Payment History
        val summaryHeight = 148f
        ensureSpace(summaryHeight)

        val leftSummaryRight = MARGIN_LEFT + 275f
        val rightSummaryLeft = leftSummaryRight + 14f

        val paymentLines = if (record.payments.isEmpty()) {
            "No payments recorded yet (Udhari / Unpaid)."
        } else {
            record.payments.joinToString("\n") { p ->
                val dateStr = DateUtils.formatDate(p.paymentDate)
                val methodStr = p.paymentMethod.displayLabel
                "$dateStr | $methodStr: ${MoneyUtils.formatInr(p.amountPaise)}"
            }
        }
        val paymentLayout = createStaticLayout(paymentLines, bodyPaint, 255)
        val payBoxHeight = maxOf(100f, paymentLayout.height + 32f)
        val totalsBoxHeight = 128f
        val blockHeight = maxOf(payBoxHeight, totalsBoxHeight)

        ensureSpace(blockHeight + 20f)
        fillPaint.color = NAVY_LIGHT
        val payRect = RectF(MARGIN_LEFT, y, leftSummaryRight, y + blockHeight)
        val totRect = RectF(rightSummaryLeft, y, MARGIN_RIGHT, y + blockHeight)
        canvas.drawRoundRect(payRect, 6f, 6f, fillPaint)
        canvas.drawRoundRect(totRect, 6f, 6f, fillPaint)
        strokePaint.color = BORDER
        canvas.drawRoundRect(payRect, 6f, 6f, strokePaint)
        canvas.drawRoundRect(totRect, 6f, 6f, strokePaint)

        canvas.drawText("PAYMENT HISTORY", payRect.left + 10f, y + 16f, sectionHeaderPaint)
        drawStaticLayout(canvas, paymentLayout, payRect.left + 10f, y + 24f)

        var ty = y + 18f
        fun drawTotalRow(label: String, value: String, bold: Boolean = false, colorOverride: Int? = null) {
            val lp = if (bold) bodyBoldPaint else bodyPaint
            val vp = TextPaint(if (bold) bodyBoldPaint else bodyPaint).apply {
                if (colorOverride != null) color = colorOverride
            }
            canvas.drawText(label, totRect.left + 12f, ty, lp)
            val vw = vp.measureText(value)
            canvas.drawText(value, totRect.right - 12f - vw, ty, vp)
            ty += 17f
        }

        drawTotalRow("Parts Total", MoneyUtils.formatInr(inv.partsTotalPaise))
        drawTotalRow("Services Total", MoneyUtils.formatInr(inv.labourTotalPaise))
        drawTotalRow("Subtotal", MoneyUtils.formatInr(inv.subtotalPaise))
        drawTotalRow("Discount", "- ${MoneyUtils.formatInr(inv.discountPaise)}")
        strokePaint.color = BORDER
        canvas.drawLine(totRect.left + 10f, ty - 10f, totRect.right - 10f, ty - 10f, strokePaint)
        drawTotalRow("Grand Total", MoneyUtils.formatInr(inv.grandTotalPaise), bold = true, colorOverride = NAVY)
        drawTotalRow("Paid Amount", MoneyUtils.formatInr(inv.paidAmountPaise), bold = true, colorOverride = GREEN_TEXT)
        drawTotalRow(
            "Remaining Due",
            MoneyUtils.formatInr(inv.remainingDuePaise),
            bold = true,
            colorOverride = if (inv.remainingDuePaise > 0L) RED_TEXT else GREEN_TEXT
        )

        y += blockHeight + 14f

        // 6. Notes & Thank You Message
        val notesText = buildString {
            if (inv.notes.isNotBlank()) {
                append("Customer Notes: ${inv.notes}\n\n")
            }
            append("Thank you for trusting $shopName with your motorcycle! Ride safe.")
        }
        val notesLayout = createStaticLayout(notesText, bodyPaint, (CONTENT_WIDTH - 20f).toInt())
        val notesHeight = notesLayout.height + 20f
        ensureSpace(notesHeight + 10f)
        fillPaint.color = Color.WHITE
        val notesRect = RectF(MARGIN_LEFT, y, MARGIN_RIGHT, y + notesHeight)
        canvas.drawRoundRect(notesRect, 6f, 6f, fillPaint)
        strokePaint.color = BORDER
        canvas.drawRoundRect(notesRect, 6f, 6f, strokePaint)
        drawStaticLayout(canvas, notesLayout, notesRect.left + 10f, y + 10f)

        drawFooter(canvas, pageNum)
        doc.finishPage(currentPage)
        return doc
    }

    private fun loadSafeLogoBitmap(logoPath: String?): Bitmap? {
        if (logoPath.isNullOrBlank()) return null
        val file = File(logoPath)
        if (!file.exists()) return null
        return runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    private fun createStaticLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(20))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1f)
            .setIncludePad(false)
            .build()
    }

    private fun drawStaticLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawMultiline(canvas: Canvas, text: String, paint: TextPaint, x: Float, y: Float, width: Int) {
        val layout = createStaticLayout(text, paint, width)
        drawStaticLayout(canvas, layout, x, y)
    }
}

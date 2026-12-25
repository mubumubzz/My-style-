package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.AtelierDatabase
import com.example.data.AtelierLogic
import com.example.data.OrderStatuses
import com.example.data.PaymentModes
import com.example.data.todayDateStr
import java.io.File
import java.io.FileOutputStream

enum class PdfReportType(val fileSlug: String, val title: String, val subtitle: String) {
    EXPENSES("Expenses_Report", "Expense Report", "Detailed atelier expenses, categories & input VAT"),
    VAT("VAT_Report", "UAE 5% VAT Report", "Output VAT (sales), Input VAT (expenses) & net payable"),
    MONTHLY("Monthly_Report", "Monthly Business Report", "Revenue, collections, styles, expenses & net profit"),
    TAILOR("Tailor_Report", "Tailor Wages Report", "Piece counts, style split & payable wages")
}

object PdfReportsEngine {
    private const val W = PdfPrintEngine.A4_WIDTH   // 595
    private const val H = PdfPrintEngine.A4_HEIGHT  // 842
    private const val M = 32f
    private const val CW = W - M * 2

    private val NAVY = Color.parseColor("#0B1426")
    private val GOLD = Color.parseColor("#C5A059")
    private val GOLD_DARK = Color.parseColor("#8A6825")
    private val GOLD_BG = Color.parseColor("#FBF6EA")
    private val SLATE = Color.parseColor("#475569")
    private val MUTED = Color.parseColor("#64748B")
    private val BORDER = Color.parseColor("#CBD5E1")
    private val LIGHT_BG = Color.parseColor("#F8FAFC")
    private val CRIMSON = Color.parseColor("#B91C1C")
    private val CRIMSON_BG = Color.parseColor("#FEF2F2")
    private val EMERALD = Color.parseColor("#047857")
    private val EMERALD_BG = Color.parseColor("#ECFDF5")

    fun availableMonths(db: AtelierDatabase): List<String> {
        val set = sortedSetOf<String>(reverseOrder())
        db.orders.forEach { o -> o.createdAtIso.take(7).takeIf { it.length == 7 }?.let(set::add) }
        db.retailSales.forEach { s -> s.dateIso.take(7).takeIf { it.length == 7 }?.let(set::add) }
        db.expenses.forEach { e -> e.dateIso.take(7).takeIf { it.length == 7 }?.let(set::add) }
        return set.toList()
    }

    fun buildReportPdf(
        context: Context,
        db: AtelierDatabase,
        type: PdfReportType,
        monthKey: String = "ALL"
    ): PdfDocument {
        val doc = PdfDocument()
        val logo = LogoHelper.loadShopLogoBitmap(context, db.settings)
        val periodLabel = if (monthKey == "ALL") "All Time" else monthKey
        when (type) {
            PdfReportType.EXPENSES -> drawExpenseReport(doc, db, monthKey, periodLabel, logo)
            PdfReportType.VAT -> drawVatReport(doc, db, monthKey, periodLabel, logo)
            PdfReportType.MONTHLY -> drawMonthlyReport(doc, db, monthKey, periodLabel, logo)
            PdfReportType.TAILOR -> drawTailorReport(doc, db, monthKey, periodLabel, logo)
        }
        return doc
    }

    fun printReportPdf(
        context: Context,
        db: AtelierDatabase,
        type: PdfReportType,
        monthKey: String = "ALL"
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "MY_STYLE_${type.fileSlug}_${monthKey}_A4"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = buildReportPdf(context, db, type, monthKey)
                try {
                    FileOutputStream(destination.fileDescriptor).use { out -> doc.writeTo(out) }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    doc.close()
                }
            }
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setResolution(PrintAttributes.Resolution("pdf", "PDF", 300, 300))
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    fun shareReportPdf(
        context: Context,
        db: AtelierDatabase,
        type: PdfReportType,
        monthKey: String = "ALL"
    ): Boolean {
        return try {
            val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val safePeriod = monthKey.replace(Regex("[^A-Za-z0-9_-]"), "")
            val file = File(dir, "MY_STYLE_${type.fileSlug}_${safePeriod}.pdf")
            val doc = buildReportPdf(context, db, type, monthKey)
            FileOutputStream(file).use { out -> doc.writeTo(out) }
            doc.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                setType("application/pdf")
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${db.settings.name} · ${type.title} ($monthKey)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Download / Share ${type.title} PDF"))
            true
        } catch (_: Exception) {
            false
        }
    }

    // ------------------------------------------------------------------
    // 1. EXPENSE REPORT (A4 PDF)
    // ------------------------------------------------------------------
    private fun drawExpenseReport(
        doc: PdfDocument,
        db: AtelierDatabase,
        monthKey: String,
        periodLabel: String,
        logo: Bitmap?
    ) {
        val cur = db.settings.currency
        val expenses = db.expenses.filter { monthKey == "ALL" || it.dateIso.startsWith(monthKey) }
            .sortedByDescending { it.dateIso }
        val totalExp = expenses.sumOf { it.amount }
        val totalVat = expenses.sumOf { it.vatAmount }
        val netExp = (totalExp - totalVat).coerceAtLeast(0.0)

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNum).create())
        var c = page.canvas
        var y = drawHeader(c, db, "EXPENSE REPORT (A4)", periodLabel, logo)

        // KPI Row
        val cardW = (CW - 18f) / 3f
        drawKpiBox(c, M, y, cardW, "TOTAL EXPENSES", AtelierLogic.formatMoney(totalExp, cur), "${expenses.size} entries", CRIMSON, CRIMSON_BG)
        drawKpiBox(c, M + cardW + 9f, y, cardW, "INPUT VAT (5%)", AtelierLogic.formatMoney(totalVat, cur), "Claimable VAT", GOLD_DARK, GOLD_BG)
        drawKpiBox(c, M + (cardW + 9f) * 2, y, cardW, "NET EXCL. VAT", AtelierLogic.formatMoney(netExp, cur), "Taxable cost", NAVY, LIGHT_BG)
        y += 74f

        // Category Summary
        val byCat = expenses.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }
        if (byCat.isNotEmpty()) {
            c.drawText("CATEGORY BREAKDOWN", M, y + 12f, p(GOLD_DARK, 9f, bold = true))
            y += 18f
            val maxCat = byCat.maxOf { it.value }.coerceAtLeast(1.0)
            byCat.take(6).forEach { (cat, amt) ->
                val pct = ((amt / totalExp.coerceAtLeast(1.0)) * 100).toInt()
                c.drawText(cat, M, y + 12f, p(NAVY, 9f, bold = true))
                c.drawText("${AtelierLogic.formatMoney(amt, cur)} ($pct%)", W - M, y + 12f, p(NAVY, 9f, mono = true, align = Paint.Align.RIGHT))
                c.drawRoundRect(RectF(M, y + 16f, W - M, y + 22f), 3f, 3f, fill(Color.parseColor("#E2E8F0")))
                val barW = ((amt / maxCat) * CW).toFloat().coerceAtLeast(8f)
                c.drawRoundRect(RectF(M, y + 16f, M + barW, y + 22f), 3f, 3f, fill(GOLD))
                y += 28f
            }
            y += 10f
        }

        // Table Header
        y = drawExpenseTableHeader(c, y)
        if (expenses.isEmpty()) {
            c.drawText("No expenses recorded for $periodLabel.", M + 10f, y + 20f, p(MUTED, 10f))
            y += 32f
        } else {
            expenses.forEachIndexed { idx, e ->
                if (y > H - 72f) {
                    drawFooter(c, db, pageNum)
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNum).create())
                    c = page.canvas
                    y = drawHeader(c, db, "EXPENSE REPORT (CONT.)", periodLabel, logo, compact = true)
                    y = drawExpenseTableHeader(c, y)
                }
                if (idx % 2 == 1) c.drawRect(RectF(M, y, W - M, y + 22f), fill(LIGHT_BG))
                c.drawText(e.dateIso.take(10), M + 6f, y + 14f, p(SLATE, 8f, mono = true))
                c.drawText(e.title.take(28), M + 74f, y + 14f, p(NAVY, 8.5f, bold = true))
                c.drawText(e.category.take(18), M + 236f, y + 14f, p(SLATE, 8f))
                c.drawText(e.paymentMode.take(10), M + 344f, y + 14f, p(SLATE, 8f))
                c.drawText("%.2f".format(e.vatAmount), M + 436f, y + 14f, p(SLATE, 8f, mono = true, align = Paint.Align.RIGHT))
                c.drawText(AtelierLogic.formatMoney(e.amount, cur), W - M - 6f, y + 14f, p(CRIMSON, 8.5f, bold = true, mono = true, align = Paint.Align.RIGHT))
                c.drawLine(M, y + 22f, W - M, y + 22f, stroke(Color.parseColor("#E2E8F0"), 0.6f))
                y += 22f
            }
        }

        // Totals Bar
        c.drawRoundRect(RectF(M, y + 6f, W - M, y + 32f), 6f, 6f, fill(NAVY))
        c.drawText("TOTAL (${expenses.size} Expenses)", M + 10f, y + 22f, p(Color.WHITE, 9.5f, bold = true))
        c.drawText("VAT: ${AtelierLogic.formatMoney(totalVat, cur)}", M + 436f, y + 22f, p(GOLD, 9f, bold = true, mono = true, align = Paint.Align.RIGHT))
        c.drawText(AtelierLogic.formatMoney(totalExp, cur), W - M - 10f, y + 22f, p(Color.WHITE, 10f, bold = true, mono = true, align = Paint.Align.RIGHT))

        drawFooter(c, db, pageNum)
        doc.finishPage(page)
    }

    private fun drawExpenseTableHeader(c: Canvas, y: Float): Float {
        c.drawRoundRect(RectF(M, y, W - M, y + 24f), 5f, 5f, fill(NAVY))
        c.drawText("DATE", M + 6f, y + 15f, p(Color.WHITE, 8f, bold = true))
        c.drawText("TITLE", M + 74f, y + 15f, p(Color.WHITE, 8f, bold = true))
        c.drawText("CATEGORY", M + 236f, y + 15f, p(Color.WHITE, 8f, bold = true))
        c.drawText("MODE", M + 344f, y + 15f, p(Color.WHITE, 8f, bold = true))
        c.drawText("VAT 5%", M + 436f, y + 15f, p(Color.WHITE, 8f, bold = true, align = Paint.Align.RIGHT))
        c.drawText("AMOUNT", W - M - 6f, y + 15f, p(Color.WHITE, 8f, bold = true, align = Paint.Align.RIGHT))
        return y + 26f
    }

    // ------------------------------------------------------------------
    // 2. UAE 5% VAT REPORT (A4 PDF)
    // ------------------------------------------------------------------
    private fun drawVatReport(
        doc: PdfDocument,
        db: AtelierDatabase,
        monthKey: String,
        periodLabel: String,
        logo: Bitmap?
    ) {
        val cur = db.settings.currency
        val validOrders = db.orders.filter {
            it.status != OrderStatuses.REFUNDED && it.status != OrderStatuses.CANCELLED &&
                (monthKey == "ALL" || it.createdAtIso.startsWith(monthKey))
        }
        val retail = db.retailSales.filter {
            it.status != "Refunded" && it.status != "Cancelled" &&
                (monthKey == "ALL" || it.dateIso.startsWith(monthKey))
        }
        val expenses = db.expenses.filter { monthKey == "ALL" || it.dateIso.startsWith(monthKey) }

        val bespokeSales = validOrders.sumOf { it.totalAmount }
        val bespokeVat = validOrders.sumOf { it.vatAmount }
        val retailSales = retail.sumOf { it.totalAmount }
        val retailVat = retail.sumOf { it.vatAmount }
        val outputVat = bespokeVat + retailVat
        val grossSales = bespokeSales + retailSales
        val netTaxableSales = (grossSales - outputVat).coerceAtLeast(0.0)

        val totalExpenses = expenses.sumOf { it.amount }
        val inputVat = expenses.sumOf { it.vatAmount }
        val netPayable = (outputVat - inputVat).coerceAtLeast(0.0)

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNum).create())
        var c = page.canvas
        var y = drawHeader(c, db, "UAE 5% VAT REPORT (A4)", periodLabel, logo)

        // TRN strip
        c.drawRoundRect(RectF(M, y, W - M, y + 32f), 8f, 8f, fill(GOLD_BG))
        c.drawRoundRect(RectF(M, y, W - M, y + 32f), 8f, 8f, stroke(GOLD, 1f))
        c.drawText("UAE TRN: ${db.settings.trn}", M + 12f, y + 20f, p(NAVY, 10f, bold = true, mono = true))
        c.drawText("VAT Rate: ${(db.settings.vatRate * 100).toInt()}% (Inclusive)  ·  Period: $periodLabel", W - M - 12f, y + 20f, p(GOLD_DARK, 9.5f, bold = true, align = Paint.Align.RIGHT))
        y += 44f

        // 3 KPI Cards
        val cardW = (CW - 18f) / 3f
        drawKpiBox(c, M, y, cardW, "OUTPUT VAT (SALES)", AtelierLogic.formatMoney(outputVat, cur), "Bespoke + Retail", NAVY, LIGHT_BG)
        drawKpiBox(c, M + cardW + 9f, y, cardW, "INPUT VAT (EXPENSES)", AtelierLogic.formatMoney(inputVat, cur), "${expenses.size} expense rows", EMERALD, EMERALD_BG)
        drawKpiBox(c, M + (cardW + 9f) * 2, y, cardW, "NET VAT PAYABLE", AtelierLogic.formatMoney(netPayable, cur), "Output - Input", CRIMSON, CRIMSON_BG)
        y += 74f

        // Summary Box (FTA Style)
        c.drawRoundRect(RectF(M, y, W - M, y + 114f), 10f, 10f, fill(LIGHT_BG))
        c.drawRoundRect(RectF(M, y, W - M, y + 114f), 10f, 10f, stroke(BORDER, 1f))
        c.drawText("VAT RETURN SUMMARY", M + 14f, y + 20f, p(GOLD_DARK, 9.5f, bold = true))
        var sy = y + 38f
        drawKv(c, "1. Bespoke Orders (${validOrders.size}) — Gross / VAT", "${AtelierLogic.formatMoney(bespokeSales, cur)}   |   VAT: ${AtelierLogic.formatMoney(bespokeVat, cur)}", M + 14f, W - M - 14f, sy)
        sy += 17f
        drawKv(c, "2. Retail POS Sales (${retail.size}) — Gross / VAT", "${AtelierLogic.formatMoney(retailSales, cur)}   |   VAT: ${AtelierLogic.formatMoney(retailVat, cur)}", M + 14f, W - M - 14f, sy)
        sy += 17f
        drawKv(c, "3. Total Taxable Sales (Excl. VAT)", AtelierLogic.formatMoney(netTaxableSales, cur), M + 14f, W - M - 14f, sy)
        sy += 17f
        drawKv(c, "4. Recoverable Input VAT on Expenses (${AtelierLogic.formatMoney(totalExpenses, cur)})", "-${AtelierLogic.formatMoney(inputVat, cur)}", M + 14f, W - M - 14f, sy, EMERALD)
        sy += 17f
        drawKv(c, "5. NET VAT PAYABLE TO FTA", AtelierLogic.formatMoney(netPayable, cur), M + 14f, W - M - 14f, sy, CRIMSON, bold = true)
        y += 130f

        // Sales VAT Breakdown Table
        c.drawText("OUTPUT VAT — SALES TRANSACTIONS", M, y + 10f, p(GOLD_DARK, 9f, bold = true))
        y += 16f
        y = drawVatTableHeader(c, y)

        data class VatRow(val date: String, val ref: String, val party: String, val net: Double, val vat: Double, val gross: Double)
        val salesRows = validOrders.map {
            VatRow(it.createdAtIso.take(10), it.invoiceNo, it.customerName, it.totalAmount - it.vatAmount, it.vatAmount, it.totalAmount)
        } + retail.map {
            VatRow(it.dateIso.take(10), it.billNo, it.customerName, it.totalAmount - it.vatAmount, it.vatAmount, it.totalAmount)
        }
        salesRows.sortedByDescending { it.date }.forEachIndexed { idx, row ->
            if (y > H - 72f) {
                drawFooter(c, db, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNum).create())
                c = page.canvas
                y = drawHeader(c, db, "UAE 5% VAT REPORT (CONT.)", periodLabel, logo, compact = true)
                y = drawVatTableHeader(c, y)
            }
            if (idx % 2 == 1) c.drawRect(RectF(M, y, W - M, y + 20f), fill(LIGHT_BG))
            c.drawText(row.date, M + 6f, y + 13f, p(SLATE, 8f, mono = true))
            c.drawText(row.ref, M + 74f, y + 13f, p(NAVY, 8f, bold = true, mono = true))
            c.drawText(row.party.take(24), M + 136f, y + 13f, p(NAVY, 8f))
            c.drawText("%.2f".format(row.net), M + 360f, y + 13f, p(SLATE, 8f, mono = true, align = Paint.Align.RIGHT))
            c.drawText("%.2f".format(row.vat), M + 436f, y + 13f, p(GOLD_DARK, 8f, bold = true, mono = true, align = Paint.Align.RIGHT))
            c.drawText(AtelierLogic.formatMoney(row.gross, cur), W - M - 6f, y + 13f, p(NAVY, 8f, bold = true, mono = true, align = Paint.Align.RIGHT))
            y += 20f
        }

        // Input VAT Expenses Section
        y += 16f
        if (y > H - 120f) {
            drawFooter(c, db, pageNum)
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNum).create())
            c = page.canvas
            y = drawHeader(c, db, "UAE 5% VAT — INPUT EXPENSES", periodLabel, logo, compact = true)
        }
        c.drawText("INPUT VAT — EXPENSES", M, y + 10f, p(EMERALD, 9f, bold = true))
        y += 16f
        y = drawVatTableHeader(c, y)
        expenses.forEachIndexed { idx, e ->
            if (y > H - 68f) {
                drawFooter(c, db, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNum).create())
                c = page.canvas
                y = drawHeader(c, db, "UAE 5% VAT — INPUT EXPENSES", periodLabel, logo, compact = true)
                y = drawVatTableHeader(c, y)
            }
            if (idx % 2 == 1) c.drawRect(RectF(M, y, W - M, y + 20f), fill(LIGHT_BG))
            c.drawText(e.dateIso.take(10), M + 6f, y + 13f, p(SLATE, 8f, mono = true))
            c.drawText(e.category.take(10), M + 74f, y + 13f, p(SLATE, 7.5f))
            c.drawText(e.title.take(24), M + 136f, y + 13f, p(NAVY, 8f))
            c.drawText("%.2f".format(e.amount - e.vatAmount), M + 360f, y + 13f, p(SLATE, 8f, mono = true, align = Paint.Align.RIGHT))
            c.drawText("%.2f".format(e.vatAmount), M + 436f, y + 13f, p(EMERALD, 8f, bold = true, mono = true, align = Paint.Align.RIGHT))
            c.drawText(AtelierLogic.formatMoney(e.amount, cur), W - M - 6f, y + 13f, p(CRIMSON, 8f, bold = true, mono = true, align = Paint.Align.RIGHT))
            y += 20f
        }

        drawFooter(c, db, pageNum)
        doc.finishPage(page)
    }

    private fun drawVatTableHeader(c: Canvas, y: Float): Float {
        c.drawRoundRect(RectF(M, y, W - M, y + 22f), 5f, 5f, fill(NAVY))
        c.drawText("DATE", M + 6f, y + 14f, p(Color.WHITE, 8f, bold = true))
        c.drawText("REF", M + 74f, y + 14f, p(Color.WHITE, 8f, bold = true))
        c.drawText("CUSTOMER / ITEM", M + 136f, y + 14f, p(Color.WHITE, 8f, bold = true))
        c.drawText("NET", M + 360f, y + 14f, p(Color.WHITE, 8f, bold = true, align = Paint.Align.RIGHT))
        c.drawText("VAT 5%", M + 436f, y + 14f, p(Color.WHITE, 8f, bold = true, align = Paint.Align.RIGHT))
        c.drawText("TOTAL", W - M - 6f, y + 14f, p(Color.WHITE, 8f, bold = true, align = Paint.Align.RIGHT))
        return y + 24f
    }

    // ------------------------------------------------------------------
    // 3. MONTHLY BUSINESS REPORT (A4 PDF)
    // ------------------------------------------------------------------
    private fun drawMonthlyReport(
        doc: PdfDocument,
        db: AtelierDatabase,
        monthKey: String,
        periodLabel: String,
        logo: Bitmap?
    ) {
        val cur = db.settings.currency
        val validOrders = db.orders.filter {
            it.status != OrderStatuses.REFUNDED && it.status != OrderStatuses.CANCELLED &&
                (monthKey == "ALL" || it.createdAtIso.startsWith(monthKey))
        }
        val retail = db.retailSales.filter {
            it.status != "Refunded" && it.status != "Cancelled" &&
                (monthKey == "ALL" || it.dateIso.startsWith(monthKey))
        }
        val expenses = db.expenses.filter { monthKey == "ALL" || it.dateIso.startsWith(monthKey) }

        val bespokeRev = validOrders.sumOf { it.totalAmount }
        val retailRev = retail.sumOf { it.totalAmount }
        val totalRev = bespokeRev + retailRev
        val bespokePcs = validOrders.sumOf { o -> o.items.sumOf { it.spec.quantity } }
        val totalExp = expenses.sumOf { it.amount }
        val netProfit = totalRev - totalExp
        val pendingBal = validOrders.sumOf { AtelierLogic.orderBalanceDue(it) }

        val cashCol = validOrders.sumOf {
            (if (it.advancePaymentMode == PaymentModes.CASH) it.advancePaid else 0.0) +
                (if (it.balancePaymentMode == PaymentModes.CASH) it.balancePaid else 0.0)
        } + retail.sumOf { it.cashAmount }
        val cardCol = validOrders.sumOf {
            (if (it.advancePaymentMode == PaymentModes.CARD) it.advancePaid else 0.0) +
                (if (it.balancePaymentMode == PaymentModes.CARD) it.balancePaid else 0.0)
        } + retail.sumOf { it.cardAmount }
        val bankCol = validOrders.sumOf {
            (if (it.advancePaymentMode == PaymentModes.BANK_TRANSFER) it.advancePaid else 0.0) +
                (if (it.balancePaymentMode == PaymentModes.BANK_TRANSFER) it.balancePaid else 0.0)
        } + retail.sumOf { it.transferAmount }

        val page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, 1).create())
        val c = page.canvas
        var y = drawHeader(c, db, "MONTHLY BUSINESS REPORT (A4)", periodLabel, logo)

        // 2x3 KPI grid
        val cardW = (CW - 18f) / 3f
        drawKpiBox(c, M, y, cardW, "TOTAL REVENUE", AtelierLogic.formatMoney(totalRev, cur), "${validOrders.size} bespoke · ${retail.size} retail", NAVY, LIGHT_BG)
        drawKpiBox(c, M + cardW + 9f, y, cardW, "BESPOKE SALES", AtelierLogic.formatMoney(bespokeRev, cur), "$bespokePcs pieces", GOLD_DARK, GOLD_BG)
        drawKpiBox(c, M + (cardW + 9f) * 2, y, cardW, "RETAIL POS", AtelierLogic.formatMoney(retailRev, cur), "${retail.size} bills", NAVY, LIGHT_BG)
        y += 70f
        drawKpiBox(c, M, y, cardW, "EXPENSES", AtelierLogic.formatMoney(totalExp, cur), "${expenses.size} entries", CRIMSON, CRIMSON_BG)
        drawKpiBox(c, M + cardW + 9f, y, cardW, "NET PROFIT", AtelierLogic.formatMoney(netProfit, cur), "Revenue - Expenses", if (netProfit >= 0) EMERALD else CRIMSON, if (netProfit >= 0) EMERALD_BG else CRIMSON_BG)
        drawKpiBox(c, M + (cardW + 9f) * 2, y, cardW, "PENDING BALANCES", AtelierLogic.formatMoney(pendingBal, cur), "${validOrders.count { AtelierLogic.orderBalanceDue(it) > 0 }} unpaid", CRIMSON, LIGHT_BG)
        y += 82f

        // Payment Collections
        c.drawText("PAYMENT COLLECTIONS", M, y + 10f, p(GOLD_DARK, 9f, bold = true))
        y += 16f
        drawKpiBox(c, M, y, cardW, "CASH COLLECTED", AtelierLogic.formatMoney(cashCol, cur), "Drawer & advance", NAVY, LIGHT_BG)
        drawKpiBox(c, M + cardW + 9f, y, cardW, "CARD COLLECTED", AtelierLogic.formatMoney(cardCol, cur), "POS terminal", NAVY, LIGHT_BG)
        drawKpiBox(c, M + (cardW + 9f) * 2, y, cardW, "BANK TRANSFER", AtelierLogic.formatMoney(bankCol, cur), "Direct transfers", NAVY, LIGHT_BG)
        y += 80f

        // Top Kandoora Styles
        val styleQty = mutableMapOf<String, Int>()
        val styleRev = mutableMapOf<String, Double>()
        validOrders.forEach { o ->
            o.items.forEach { it ->
                styleQty[it.spec.style] = (styleQty[it.spec.style] ?: 0) + it.spec.quantity
                styleRev[it.spec.style] = (styleRev[it.spec.style] ?: 0.0) + (it.spec.price * it.spec.quantity)
            }
        }
        val styles = styleQty.keys.map { Triple(it, styleQty[it] ?: 0, styleRev[it] ?: 0.0) }.sortedByDescending { it.third }
        val styleSum = styles.sumOf { it.third }.coerceAtLeast(1.0)

        c.drawText("TOP KANDOORA STYLES", M, y + 10f, p(GOLD_DARK, 9f, bold = true))
        y += 16f
        styles.take(6).forEach { (style, qty, rev) ->
            val pct = ((rev / styleSum) * 100).toInt()
            c.drawText("$style · $qty pcs", M, y + 12f, p(NAVY, 9.5f, bold = true))
            c.drawText("${AtelierLogic.formatMoney(rev, cur)} ($pct%)", W - M, y + 12f, p(NAVY, 9.5f, mono = true, align = Paint.Align.RIGHT))
            c.drawRoundRect(RectF(M, y + 16f, W - M, y + 22f), 3f, 3f, fill(Color.parseColor("#E2E8F0")))
            c.drawRoundRect(RectF(M, y + 16f, M + ((rev / styleSum) * CW).toFloat().coerceAtLeast(8f), y + 22f), 3f, 3f, fill(GOLD))
            y += 28f
        }
        y += 16f

        // Month-by-month overview
        val months = availableMonths(db).take(8)
        c.drawText("MONTH-BY-MONTH SUMMARY", M, y + 10f, p(GOLD_DARK, 9f, bold = true))
        y += 16f
        c.drawRoundRect(RectF(M, y, W - M, y + 24f), 5f, 5f, fill(NAVY))
        c.drawText("MONTH", M + 8f, y + 15f, p(Color.WHITE, 8.5f, bold = true))
        c.drawText("ORDERS", M + 110f, y + 15f, p(Color.WHITE, 8.5f, bold = true))
        c.drawText("BESPOKE", M + 215f, y + 15f, p(Color.WHITE, 8.5f, bold = true, align = Paint.Align.RIGHT))
        c.drawText("RETAIL", M + 310f, y + 15f, p(Color.WHITE, 8.5f, bold = true, align = Paint.Align.RIGHT))
        c.drawText("EXPENSE", M + 410f, y + 15f, p(Color.WHITE, 8.5f, bold = true, align = Paint.Align.RIGHT))
        c.drawText("NET PROFIT", W - M - 8f, y + 15f, p(Color.WHITE, 8.5f, bold = true, align = Paint.Align.RIGHT))
        y += 26f
        months.forEachIndexed { idx, mk ->
            val mo = db.orders.filter { it.status != OrderStatuses.REFUNDED && it.status != OrderStatuses.CANCELLED && it.createdAtIso.startsWith(mk) }
            val mr = db.retailSales.filter { it.status != "Refunded" && it.status != "Cancelled" && it.dateIso.startsWith(mk) }
            val me = db.expenses.filter { it.dateIso.startsWith(mk) }
            val mBes = mo.sumOf { it.totalAmount }
            val mRet = mr.sumOf { it.totalAmount }
            val mExp = me.sumOf { it.amount }
            val mNet = mBes + mRet - mExp
            if (idx % 2 == 1) c.drawRect(RectF(M, y, W - M, y + 22f), fill(LIGHT_BG))
            c.drawText(mk, M + 8f, y + 14f, p(NAVY, 9f, bold = true, mono = true))
            c.drawText("${mo.size} / ${mr.size}", M + 110f, y + 14f, p(SLATE, 8.5f, mono = true))
            c.drawText("%.0f".format(mBes), M + 215f, y + 14f, p(NAVY, 8.5f, mono = true, align = Paint.Align.RIGHT))
            c.drawText("%.0f".format(mRet), M + 310f, y + 14f, p(NAVY, 8.5f, mono = true, align = Paint.Align.RIGHT))
            c.drawText("%.0f".format(mExp), M + 410f, y + 14f, p(CRIMSON, 8.5f, mono = true, align = Paint.Align.RIGHT))
            c.drawText(AtelierLogic.formatMoney(mNet, cur), W - M - 8f, y + 14f, p(if (mNet >= 0) EMERALD else CRIMSON, 8.5f, bold = true, mono = true, align = Paint.Align.RIGHT))
            y += 22f
        }

        drawFooter(c, db, 1)
        doc.finishPage(page)
    }

    // ------------------------------------------------------------------
    // 4. TAILOR WAGES REPORT (A4 PDF)
    // ------------------------------------------------------------------
    private fun drawTailorReport(
        doc: PdfDocument,
        db: AtelierDatabase,
        monthKey: String,
        periodLabel: String,
        logo: Bitmap?
    ) {
        val cur = db.settings.currency
        val rows = AtelierLogic.buildMonthlyTailorReport(db.orders, db.tailors, db.settings.tailorPricing, monthKey)
        val totalPieces = rows.sumOf { it.totalPieces }
        val totalDone = rows.sumOf { it.completedPieces }
        val totalPending = rows.sumOf { it.pendingPieces }
        val totalWages = rows.sumOf { it.totalWages }
        val totalAr = rows.sumOf { it.arabicPieces }
        val totalKw = rows.sumOf { it.kuwaitiPieces }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNum).create())
        var c = page.canvas
        var y = drawHeader(c, db, "TAILOR WAGES REPORT (A4)", periodLabel, logo)

        val cardW = (CW - 18f) / 3f
        drawKpiBox(c, M, y, cardW, "TOTAL PIECES", "$totalPieces PCS", "Done: $totalDone · Pending: $totalPending", NAVY, LIGHT_BG)
        drawKpiBox(c, M + cardW + 9f, y, cardW, "STYLE SPLIT", "AR:$totalAr · KW:$totalKw", "${rows.size} active tailors", GOLD_DARK, GOLD_BG)
        drawKpiBox(c, M + (cardW + 9f) * 2, y, cardW, "TOTAL WAGES", AtelierLogic.formatMoney(totalWages, cur), "Payable for $periodLabel", EMERALD, EMERALD_BG)
        y += 74f

        y = drawTailorTableHeader(c, y)
        rows.forEachIndexed { idx, r ->
            if (y > H - 108f) {
                drawFooter(c, db, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNum).create())
                c = page.canvas
                y = drawHeader(c, db, "TAILOR WAGES REPORT (CONT.)", periodLabel, logo, compact = true)
                y = drawTailorTableHeader(c, y)
            }
            if (idx % 2 == 1) c.drawRect(RectF(M, y, W - M, y + 26f), fill(LIGHT_BG))
            c.drawText(r.tailorName.substringBefore(" (").take(20), M + 8f, y + 16f, p(NAVY, 9.2f, bold = true))
            c.drawText("${r.completedPieces}", M + 158f, y + 16f, p(EMERALD, 9f, bold = true, mono = true, align = Paint.Align.CENTER))
            c.drawText("${r.pendingPieces}", M + 196f, y + 16f, p(CRIMSON, 9f, mono = true, align = Paint.Align.CENTER))
            c.drawText("${r.totalPieces}", M + 234f, y + 16f, p(NAVY, 9f, bold = true, mono = true, align = Paint.Align.CENTER))
            c.drawText("${r.arabicPieces}", M + 272f, y + 16f, p(SLATE, 8.5f, mono = true, align = Paint.Align.CENTER))
            c.drawText("${r.kuwaitiPieces}", M + 308f, y + 16f, p(SLATE, 8.5f, mono = true, align = Paint.Align.CENTER))
            c.drawText("${r.bathCount}", M + 344f, y + 16f, p(SLATE, 8.5f, mono = true, align = Paint.Align.CENTER))
            c.drawText("${r.outStitchCount}", M + 382f, y + 16f, p(SLATE, 8.5f, mono = true, align = Paint.Align.CENTER))
            c.drawText("${r.over48Count}", M + 418f, y + 16f, p(SLATE, 8.5f, mono = true, align = Paint.Align.CENTER))
            c.drawText(AtelierLogic.formatMoney(r.totalWages, cur), W - M - 8f, y + 16f, p(EMERALD, 9.2f, bold = true, mono = true, align = Paint.Align.RIGHT))
            c.drawLine(M, y + 26f, W - M, y + 26f, stroke(Color.parseColor("#E2E8F0"), 0.6f))
            y += 26f
        }

        // Totals Bar
        c.drawRoundRect(RectF(M, y + 6f, W - M, y + 34f), 6f, 6f, fill(NAVY))
        c.drawText("TOTAL PAYABLE", M + 10f, y + 24f, p(Color.WHITE, 9.5f, bold = true))
        c.drawText("$totalDone", M + 158f, y + 24f, p(Color.parseColor("#6EE7B7"), 9f, bold = true, mono = true, align = Paint.Align.CENTER))
        c.drawText("$totalPending", M + 196f, y + 24f, p(Color.parseColor("#FCA5A5"), 9f, bold = true, mono = true, align = Paint.Align.CENTER))
        c.drawText("$totalPieces", M + 234f, y + 24f, p(GOLD, 9.5f, bold = true, mono = true, align = Paint.Align.CENTER))
        c.drawText(AtelierLogic.formatMoney(totalWages, cur), W - M - 10f, y + 24f, p(Color.WHITE, 10.5f, bold = true, mono = true, align = Paint.Align.RIGHT))
        y += 52f

        // Piece-rate table box
        val pr = db.settings.tailorPricing
        c.drawRoundRect(RectF(M, y, W - M, y + 52f), 8f, 8f, fill(GOLD_BG))
        c.drawRoundRect(RectF(M, y, W - M, y + 52f), 8f, 8f, stroke(GOLD, 1f))
        c.drawText("ACTIVE PIECE-RATE SCHEDULE ($cur)", M + 12f, y + 18f, p(GOLD_DARK, 8.5f, bold = true))
        c.drawText(
            "Arabic 48+\": ${pr.arabicOver48.toInt()}  ·  Arabic <48\": ${pr.arabicUnder48.toInt()}  ·  Kuwaiti 48+\": ${pr.kuwaitiOver48.toInt()}  ·  Kuwaiti <48\": ${pr.kuwaitiUnder48.toInt()}  ·  Bath +${pr.bathExtra.toInt()}  ·  Out Stitch +${pr.outStitchExtra.toInt()}  ·  Hand Cuff +${pr.handCuffExtra.toInt()}",
            M + 12f, y + 36f, p(NAVY, 8.5f, mono = true)
        )

        drawFooter(c, db, pageNum)
        doc.finishPage(page)
    }

    private fun drawTailorTableHeader(c: Canvas, y: Float): Float {
        c.drawRoundRect(RectF(M, y, W - M, y + 24f), 5f, 5f, fill(NAVY))
        c.drawText("MASTER TAILOR", M + 8f, y + 15f, p(Color.WHITE, 7.8f, bold = true))
        c.drawText("DONE", M + 158f, y + 15f, p(Color.parseColor("#6EE7B7"), 7.8f, bold = true, align = Paint.Align.CENTER))
        c.drawText("PEND", M + 196f, y + 15f, p(Color.parseColor("#FCA5A5"), 7.8f, bold = true, align = Paint.Align.CENTER))
        c.drawText("TOT", M + 234f, y + 15f, p(Color.WHITE, 7.8f, bold = true, align = Paint.Align.CENTER))
        c.drawText("AR", M + 272f, y + 15f, p(Color.WHITE, 7.8f, bold = true, align = Paint.Align.CENTER))
        c.drawText("KW", M + 308f, y + 15f, p(Color.WHITE, 7.8f, bold = true, align = Paint.Align.CENTER))
        c.drawText("BATH", M + 344f, y + 15f, p(Color.WHITE, 7.8f, bold = true, align = Paint.Align.CENTER))
        c.drawText("OUT", M + 382f, y + 15f, p(Color.WHITE, 7.8f, bold = true, align = Paint.Align.CENTER))
        c.drawText("48+", M + 418f, y + 15f, p(Color.WHITE, 7.8f, bold = true, align = Paint.Align.CENTER))
        c.drawText("WAGES", W - M - 8f, y + 15f, p(Color.WHITE, 7.8f, bold = true, align = Paint.Align.RIGHT))
        return y + 26f
    }

    // ------------------------------------------------------------------
    // Shared PDF drawing helpers
    // ------------------------------------------------------------------
    private fun drawHeader(
        c: Canvas,
        db: AtelierDatabase,
        reportTitle: String,
        periodLabel: String,
        logo: Bitmap?,
        compact: Boolean = false
    ): Float {
        c.drawColor(Color.WHITE)
        val bandH = if (compact) 60f else 90f
        c.drawRect(RectF(0f, 0f, W.toFloat(), bandH), fill(NAVY))
        c.drawRect(RectF(0f, bandH - 4f, W.toFloat(), bandH), fill(GOLD))

        var tx = M
        if (!compact && logo != null) {
            c.drawRoundRect(RectF(M, 16f, M + 54f, 70f), 8f, 8f, fill(Color.WHITE))
            c.drawBitmap(logo, null, RectF(M + 4f, 20f, M + 50f, 66f), null)
            tx = M + 66f
        }
        c.drawText(db.settings.name, tx, if (compact) 28f else 36f, p(Color.WHITE, if (compact) 13f else 17f, bold = true))
        if (!compact) {
            c.drawText("TRN: ${db.settings.trn}  ·  Tel: ${db.settings.phone}", tx, 54f, p(Color.parseColor("#CBD5E1"), 9f))
            c.drawText("Generated: ${todayDateStr()}", tx, 68f, p(Color.parseColor("#94A3B8"), 8f))
        }
        c.drawText(reportTitle, W - M, if (compact) 28f else 38f, p(GOLD, if (compact) 11f else 13f, bold = true, align = Paint.Align.RIGHT))
        c.drawText("Period: $periodLabel", W - M, if (compact) 44f else 58f, p(Color.WHITE, 10f, bold = true, align = Paint.Align.RIGHT))
        return bandH + 16f
    }

    private fun drawKpiBox(
        c: Canvas,
        x: Float,
        y: Float,
        w: Float,
        label: String,
        value: String,
        sub: String,
        valueColor: Int,
        bgColor: Int
    ) {
        val rect = RectF(x, y, x + w, y + 60f)
        c.drawRoundRect(rect, 8f, 8f, fill(bgColor))
        c.drawRoundRect(rect, 8f, 8f, stroke(BORDER, 1f))
        c.drawText(label, x + 10f, y + 17f, p(MUTED, 7.5f, bold = true))
        c.drawText(value, x + 10f, y + 38f, p(valueColor, 13.5f, bold = true, mono = true))
        c.drawText(sub, x + 10f, y + 51f, p(SLATE, 7.5f))
    }

    private fun drawKv(
        c: Canvas,
        label: String,
        value: String,
        left: Float,
        right: Float,
        y: Float,
        valueColor: Int = NAVY,
        bold: Boolean = false
    ) {
        c.drawText(label, left, y, p(if (bold) NAVY else SLATE, if (bold) 9.5f else 8.8f, bold = bold))
        c.drawText(value, right, y, p(valueColor, if (bold) 10f else 8.8f, bold = bold, mono = true, align = Paint.Align.RIGHT))
    }

    private fun drawFooter(c: Canvas, db: AtelierDatabase, pageNum: Int) {
        c.drawLine(M, H - 34f, W - M, H - 34f, stroke(BORDER, 0.8f))
        c.drawText("${db.settings.name} · Official A4 PDF Report", M, H - 20f, p(MUTED, 8f))
        c.drawText("Page $pageNum", W - M, H - 20f, p(MUTED, 8f, align = Paint.Align.RIGHT))
    }

    private fun p(
        color: Int,
        size: Float,
        bold: Boolean = false,
        mono: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT
    ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        textAlign = align
        typeface = when {
            mono && bold -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            mono -> Typeface.MONOSPACE
            bold -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            else -> Typeface.DEFAULT
        }
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    private fun stroke(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
    }
}

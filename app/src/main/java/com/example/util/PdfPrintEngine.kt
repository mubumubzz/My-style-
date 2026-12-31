package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Rect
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
import com.example.data.AtelierConstants
import com.example.data.AtelierLogic
import com.example.ui.components.DirhamCanvasDrawer
import com.example.ui.components.PocketVectorDrawing
import com.example.data.BespokeKandooraItemWithMeasurements
import com.example.data.BespokeOrder
import com.example.data.CustomerSummary
import com.example.data.ProductItem
import com.example.data.RetailSale
import com.example.data.ShopSettings
import java.io.File
import java.io.FileOutputStream

object PdfPrintEngine {
    // ISO paper dimensions in PostScript points (72 pt/in)
    const val A4_WIDTH = 595
    const val A4_HEIGHT = 842
    const val A3_WIDTH = 842
    const val A3_HEIGHT = 1191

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

    fun buildOrderPdf(
        context: Context,
        order: BespokeOrder,
        settings: ShopSettings,
        tab: String,
        showTailorWages: Boolean = true
    ): PdfDocument {
        val doc = PdfDocument()
        val logo = LogoHelper.loadShopLogoBitmap(context, settings)
        var pageNum = 1
        when (tab.uppercase()) {
            "INVOICE" -> {
                val page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum++).create())
                drawInvoiceA4(page.canvas, order, settings, logo)
                doc.finishPage(page)
            }
            "DELIVERY", "TAG" -> {
                val page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum++).create())
                drawDeliveryA4(page.canvas, order, settings, logo)
                doc.finishPage(page)
            }
            "KOT" -> {
                val items = if (order.items.isNotEmpty()) order.items else emptyList()
                if (items.isEmpty()) {
                    val page = doc.startPage(PdfDocument.PageInfo.Builder(A3_WIDTH, A3_HEIGHT, pageNum++).create())
                    drawEmptyKotA3(page.canvas, order, settings)
                    doc.finishPage(page)
                } else {
                    items.forEachIndexed { idx, item ->
                        val page = doc.startPage(PdfDocument.PageInfo.Builder(A3_WIDTH, A3_HEIGHT, pageNum++).create())
                        drawKotA3(page.canvas, order, item, idx + 1, items.size, settings, logo, showTailorWages)
                        doc.finishPage(page)
                    }
                }
            }
            else -> {
                // ALL: A4 Invoice + A4 Delivery Print + A3 KOT sheet per piece
                val invPage = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum++).create())
                drawInvoiceA4(invPage.canvas, order, settings, logo)
                doc.finishPage(invPage)

                val delPage = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pageNum++).create())
                drawDeliveryA4(delPage.canvas, order, settings, logo)
                doc.finishPage(delPage)

                order.items.forEachIndexed { idx, item ->
                    val kotPage = doc.startPage(PdfDocument.PageInfo.Builder(A3_WIDTH, A3_HEIGHT, pageNum++).create())
                    drawKotA3(kotPage.canvas, order, item, idx + 1, order.items.size, settings, logo, showTailorWages)
                    doc.finishPage(kotPage)
                }
            }
        }
        return doc
    }

    fun buildBarcodesPdf(products: List<ProductItem>, settings: ShopSettings): PdfDocument {
        val doc = PdfDocument()
        val perPage = 18 // 3 cols x 6 rows
        val chunks = products.chunked(perPage).ifEmpty { listOf(emptyList()) }
        chunks.forEachIndexed { pIdx, chunk ->
            val page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pIdx + 1).create())
            val c = page.canvas
            c.drawColor(Color.WHITE)

            val titlePaint = paint(NAVY, 16f, bold = true)
            val subPaint = paint(MUTED, 9f)
            c.drawText("${settings.name} — POS Barcode Labels (A4)", 32f, 36f, titlePaint)
            c.drawText("Page ${pIdx + 1} of ${chunks.size} · ${products.size} products", 32f, 52f, subPaint)

            val cols = 3
            val marginX = 28f
            val startY = 72f
            val gapX = 12f
            val gapY = 12f
            val cellW = (A4_WIDTH - marginX * 2 - gapX * (cols - 1)) / cols
            val cellH = 116f

            val boxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = BORDER
                strokeWidth = 1f
                pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
            }

            chunk.forEachIndexed { idx, p ->
                val col = idx % cols
                val row = idx / cols
                val left = marginX + col * (cellW + gapX)
                val top = startY + row * (cellH + gapY)
                val rect = RectF(left, top, left + cellW, top + cellH)
                c.drawRoundRect(rect, 8f, 8f, boxStroke)

                c.drawText(p.name.take(22), left + 8f, top + 14f, paint(NAVY, 8f, bold = true))
                DirhamCanvasDrawer.drawAmount(
                    c,
                    p.price,
                    left + 8f,
                    top + 28f,
                    paint(Color.BLACK, 12.5f, bold = true, mono = true),
                    currency = settings.currency
                )
                c.drawText("${p.sku} · STK: ${p.stock}", left + cellW - 8f, top + 27f, paint(GOLD_DARK, 7f, bold = true, mono = true).apply { textAlign = Paint.Align.RIGHT })

                val code = p.barcode.ifBlank { p.sku }
                val barBmp = CodeGenerators.generateBarcode128Bitmap(code, 960, 220, thicknessLevel = 3)
                c.drawBitmap(barBmp, null, RectF(left + 6f, top + 34f, left + cellW - 6f, top + 92f), crispBarcodePaint())
                val codePaint = paint(Color.BLACK, 9.5f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER }
                c.drawText(code, left + cellW / 2f, top + 106f, codePaint)
            }
            doc.finishPage(page)
        }
        return doc
    }

    fun buildStockBarcodeLabelsPdf(
        product: ProductItem,
        settings: ShopSettings,
        labelMode: String,
        thicknessLevel: Int,
        copies: Int,
        showStockQty: Boolean,
        showPrice: Boolean,
        showCostCode: Boolean = false,
        logoBitmap: Bitmap? = null
    ): PdfDocument {
        val doc = PdfDocument()
        val safeCopies = copies.coerceIn(1, 200)
        val lvl = thicknessLevel.coerceIn(1, 3)
        val code = product.barcode.ifBlank { product.sku }.ifBlank { "629000001" }
        val costCodeTxt = if (showCostCode) AtelierLogic.effectiveCostCode(product, settings) else ""
        val barBmp = CodeGenerators.generateBarcode128Bitmap(code, 1080, 240, thicknessLevel = lvl)
        val barPaint = crispBarcodePaint()
        val mode = labelMode.uppercase()

        if (mode == "THERMAL_50X30" || mode == "THERMAL_58") {
            val wPt = if (mode == "THERMAL_58") 164 else 142
            val hPt = if (mode == "THERMAL_58") 113 else 85
            val pad = if (mode == "THERMAL_58") 7f else 5f
            val titleSize = if (mode == "THERMAL_58") 7.8f else 6.2f
            val priceSize = if (mode == "THERMAL_58") 14.5f else 11.2f
            val subSize = if (mode == "THERMAL_58") 6.4f else 5.2f
            val codeSize = if (mode == "THERMAL_58") 9f else 7.4f

            repeat(safeCopies) { i ->
                val page = doc.startPage(PdfDocument.PageInfo.Builder(wPt, hPt, i + 1).create())
                val c = page.canvas
                c.drawColor(Color.WHITE)

                val shopTxt = settings.name.take(if (logoBitmap != null) 20 else 26)
                val shopFont = paint(Color.BLACK, if (mode == "THERMAL_58") 6.2f else 4.8f, bold = true)
                val hasLogo = logoBitmap != null
                if (hasLogo) {
                    val logoSz = if (mode == "THERMAL_58") 11f else 8.5f
                    val textW = shopFont.measureText(shopTxt)
                    val gap = 3f
                    val startX = (wPt - (logoSz + gap + textW)) / 2f
                    c.drawBitmap(logoBitmap!!, null, RectF(startX, pad - 1f, startX + logoSz, pad - 1f + logoSz), null)
                    shopFont.textAlign = Paint.Align.LEFT
                    c.drawText(shopTxt, startX + logoSz + gap, pad + (if (mode == "THERMAL_58") 7f else 5.5f), shopFont)
                } else {
                    shopFont.textAlign = Paint.Align.CENTER
                    c.drawText(shopTxt, wPt / 2f, pad + 5f, shopFont)
                }
                val titleY = pad + (if (mode == "THERMAL_58") (if (hasLogo) 17.5f else 15f) else (if (hasLogo) 13f else 11.5f))
                c.drawText(product.name.take(26), wPt / 2f, titleY, paint(Color.BLACK, titleSize, bold = true).apply { textAlign = Paint.Align.CENTER })

                var curY = titleY
                if (showPrice) {
                    curY += if (mode == "THERMAL_58") 15.5f else 12f
                    DirhamCanvasDrawer.drawAmount(
                        c,
                        product.price,
                        wPt / 2f,
                        curY,
                        paint(Color.BLACK, priceSize, bold = true, mono = true),
                        currency = settings.currency,
                        alignCenter = true
                    )
                }
                val subLine = buildList {
                    if (showStockQty) add("STK: ${product.stock} PCS")
                    if (costCodeTxt.isNotEmpty()) add(costCodeTxt)
                    if (!showPrice && isEmpty()) add("SKU: ${product.sku}")
                }.joinToString(" · ")
                if (subLine.isNotEmpty()) {
                    curY += if (mode == "THERMAL_58") 8.5f else 6.5f
                    c.drawText(subLine, wPt / 2f, curY, paint(Color.BLACK, subSize, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })
                }

                val barTop = curY + (if (mode == "THERMAL_58") 4f else 3f)
                val barBottom = hPt - pad - (if (mode == "THERMAL_58") 12.5f else 10f)
                c.drawBitmap(barBmp, null, RectF(pad, barTop, wPt - pad, barBottom), barPaint)

                c.drawText(code, wPt / 2f, hPt - pad - 1.5f, paint(Color.BLACK, codeSize, bold = true, mono = true).apply {
                    textAlign = Paint.Align.CENTER
                    letterSpacing = 0.08f
                })
                doc.finishPage(page)
            }
        } else {
            // A4 Sticker Grid: 3 cols x 6 rows = 18 large bold labels per page
            val cols = 3
            val rowsPerPage = 6
            val perPage = cols * rowsPerPage
            val pages = (safeCopies + perPage - 1) / perPage
            val marginX = 24f
            val startY = 48f
            val gapX = 10f
            val gapY = 10f
            val cellW = (A4_WIDTH - marginX * 2 - gapX * (cols - 1)) / cols
            val cellH = 122f
            val boxStroke = strokePaint(Color.BLACK, 0.8f).apply {
                pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
            }

            for (pIdx in 0 until pages) {
                val page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, pIdx + 1).create())
                val c = page.canvas
                c.drawColor(Color.WHITE)
                c.drawText(
                    "${settings.name} — Barcode Labels ($code · $safeCopies copies)",
                    marginX,
                    28f,
                    paint(NAVY, 11.5f, bold = true)
                )
                val countOnPage = (safeCopies - pIdx * perPage).coerceAtMost(perPage)
                for (k in 0 until countOnPage) {
                    val col = k % cols
                    val row = k / cols
                    val left = marginX + col * (cellW + gapX)
                    val top = startY + row * (cellH + gapY)
                    c.drawRoundRect(RectF(left, top, left + cellW, top + cellH), 6f, 6f, boxStroke)

                    val hasLogo = logoBitmap != null
                    val shopPaint = paint(Color.BLACK, 7f, bold = true)
                    val shopTxt = settings.name.take(if (hasLogo) 19 else 24)
                    if (hasLogo) {
                        val logoSz = 13f
                        val textW = shopPaint.measureText(shopTxt)
                        val startX = left + (cellW - (logoSz + 4f + textW)) / 2f
                        c.drawBitmap(logoBitmap!!, null, RectF(startX, top + 4f, startX + logoSz, top + 4f + logoSz), null)
                        shopPaint.textAlign = Paint.Align.LEFT
                        c.drawText(shopTxt, startX + logoSz + 4f, top + 13.5f, shopPaint)
                    } else {
                        shopPaint.textAlign = Paint.Align.CENTER
                        c.drawText(shopTxt, left + cellW / 2f, top + 13f, shopPaint)
                    }
                    c.drawText(product.name.take(24), left + cellW / 2f, top + (if (hasLogo) 25f else 23f), paint(Color.BLACK, 8.2f, bold = true).apply { textAlign = Paint.Align.CENTER })

                    var cellY = top + (if (hasLogo) 25f else 23f)
                    if (showPrice) {
                        cellY += 16f
                        DirhamCanvasDrawer.drawAmount(
                            c,
                            product.price,
                            left + cellW / 2f,
                            cellY,
                            paint(Color.BLACK, 14.5f, bold = true, mono = true),
                            currency = settings.currency,
                            alignCenter = true
                        )
                    }
                    val subMeta = buildList {
                        if (showStockQty) add("STK: ${product.stock} PCS")
                        if (costCodeTxt.isNotEmpty()) add(costCodeTxt)
                        if (!showPrice && isEmpty()) add(product.sku)
                    }.joinToString(" · ")
                    if (subMeta.isNotEmpty()) {
                        cellY += 9.5f
                        c.drawText(subMeta, left + cellW / 2f, cellY, paint(Color.BLACK, 7f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })
                    }

                    c.drawBitmap(barBmp, null, RectF(left + 6f, cellY + 4f, left + cellW - 6f, top + 102f), barPaint)
                    c.drawText(code, left + cellW / 2f, top + 114f, paint(Color.BLACK, 9.5f, bold = true, mono = true).apply {
                        textAlign = Paint.Align.CENTER
                        letterSpacing = 0.08f
                    })
                }
                doc.finishPage(page)
            }
        }
        return doc
    }

    fun printStockBarcodeLabels(
        context: Context,
        product: ProductItem,
        settings: ShopSettings,
        labelMode: String = "THERMAL_50X30",
        thicknessLevel: Int = 3,
        copies: Int = 1,
        showStockQty: Boolean = true,
        showPrice: Boolean = true,
        showCostCode: Boolean = false,
        showLogo: Boolean = true
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val logoBmp = if (showLogo) LogoHelper.loadShopLogoBitmap(context, settings) else null
        val mode = labelMode.uppercase()
        val mediaSize = when (mode) {
            "THERMAL_50X30" -> PrintAttributes.MediaSize("LABEL_50X30", "50x30mm Thermal", 1969, 1181)
            "THERMAL_58" -> PrintAttributes.MediaSize("LABEL_58X40", "58x40mm Thermal", 2283, 1575)
            else -> PrintAttributes.MediaSize.ISO_A4
        }
        val safeName = product.sku.ifBlank { product.name }.take(18).replace(Regex("[^A-Za-z0-9_-]"), "_")
        val jobName = "Barcode_${safeName}_x${copies.coerceIn(1, 200)}"
        val attrs = PrintAttributes.Builder()
            .setMediaSize(mediaSize)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        val adapter = object : PrintDocumentAdapter() {
            private var pdf: PdfDocument? = null
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                pdf?.close()
                pdf = buildStockBarcodeLabelsPdf(product, settings, mode, thicknessLevel, copies, showStockQty, showPrice, showCostCode, logoBmp)
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(pdf?.pages?.size ?: PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    val d = pdf ?: buildStockBarcodeLabelsPdf(product, settings, mode, thicknessLevel, copies, showStockQty, showPrice, showCostCode, logoBmp)
                    FileOutputStream(destination?.fileDescriptor).use { d.writeTo(it) }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                } finally {
                    pdf?.close()
                    pdf = null
                }
            }
        }
        printManager.print(jobName, adapter, attrs)
    }

    private fun crispBarcodePaint(): Paint = Paint().apply {
        isFilterBitmap = false
        isAntiAlias = false
        isDither = false
    }

    fun printOrder(
        context: Context,
        order: BespokeOrder,
        settings: ShopSettings,
        tab: String,
        showTailorWages: Boolean = true
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val isA3 = tab.uppercase() == "KOT"
        val paperLabel = if (isA3) "A3" else "A4"
        val jobName = "${order.invoiceNo}_${tab.uppercase()}_${paperLabel}"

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
                val pageCount = when (tab.uppercase()) {
                    "KOT" -> order.items.size.coerceAtLeast(1)
                    "ALL" -> 2 + order.items.size
                    else -> 1
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(pageCount)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = buildOrderPdf(context, order, settings, tab, showTailorWages)
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        doc.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    doc.close()
                }
            }
        }

        val attrs = PrintAttributes.Builder()
            .setMediaSize(if (isA3) PrintAttributes.MediaSize.ISO_A3 else PrintAttributes.MediaSize.ISO_A4)
            .setResolution(PrintAttributes.Resolution("pdf", "PDF", 300, 300))
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    fun printBarcodesSheet(
        context: Context,
        products: List<ProductItem>,
        settings: ShopSettings
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "MY_STYLE_POS_Barcodes_A4"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                val count = ((products.size - 1).coerceAtLeast(0) / 18) + 1
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(count)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = buildBarcodesPdf(products, settings)
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        doc.writeTo(out)
                    }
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
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    fun shareOrderPdf(
        context: Context,
        order: BespokeOrder,
        settings: ShopSettings,
        tab: String,
        showTailorWages: Boolean = true
    ): Boolean {
        return try {
            val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val safeInv = order.invoiceNo.replace(Regex("[^A-Za-z0-9_-]"), "")
            val paper = if (tab.uppercase() == "KOT") "A3" else "A4"
            val file = File(dir, "${safeInv}_${tab.uppercase()}_${paper}.pdf")
            val doc = buildOrderPdf(context, order, settings, tab, showTailorWages)
            FileOutputStream(file).use { out -> doc.writeTo(out) }
            doc.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${settings.name} · ${order.invoiceNo} ($tab $paper PDF)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share / Save PDF ($paper)"))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun buildPosQrPayload(sale: RetailSale, settings: ShopSettings): String {
        val qty = sale.items.sumOf { it.qty }
        return "POS:${sale.billNo}|NAME:${sale.customerName}|TEL:${sale.customerPhone}|QTY:$qty|TOT:${settings.currency} ${"%.2f".format(sale.totalAmount)}|PAY:${sale.paymentMode}"
    }

    fun buildPosReceiptPdf(
        context: Context,
        sale: RetailSale,
        settings: ShopSettings
    ): PdfDocument {
        val doc = PdfDocument()
        val logo = LogoHelper.loadShopLogoBitmap(context, settings)
        val page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create())
        drawPosInvoiceA4(page.canvas, sale, settings, logo)
        doc.finishPage(page)
        return doc
    }

    fun printPosReceiptA4(
        context: Context,
        sale: RetailSale,
        settings: ShopSettings
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "${sale.billNo}_TAX_INVOICE_A4"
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
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = buildPosReceiptPdf(context, sale, settings)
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

    fun buildPosReceiptThermalPdf(
        context: Context,
        sale: RetailSale,
        settings: ShopSettings
    ): PdfDocument {
        val doc = PdfDocument()
        val logo = LogoHelper.loadShopLogoBitmap(context, settings)
        val wPt = 227 // 80mm at 72 dpi
        val itemCount = sale.items.size.coerceAtLeast(1)
        val hasDisc = sale.discountAmount > 0.0
        val hasCash = sale.paymentMode.equals("Cash", true) && sale.cashTendered > 0.0
        val hPt = (412 + itemCount * 24 + (if (hasDisc) 13 else 0) + (if (hasCash) 26 else 0)).coerceIn(430, 1460)
        val page = doc.startPage(PdfDocument.PageInfo.Builder(wPt, hPt, 1).create())
        drawPosReceiptThermal(page.canvas, wPt.toFloat(), hPt.toFloat(), sale, settings, logo)
        doc.finishPage(page)
        return doc
    }

    fun printPosReceiptThermal(
        context: Context,
        sale: RetailSale,
        settings: ShopSettings
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "${sale.billNo}_POS_THERMAL_80MM"
        val itemCount = sale.items.size.coerceAtLeast(1)
        val hasDisc = sale.discountAmount > 0.0
        val hasCash = sale.paymentMode.equals("Cash", true) && sale.cashTendered > 0.0
        val hPt = (412 + itemCount * 24 + (if (hasDisc) 13 else 0) + (if (hasCash) 26 else 0)).coerceIn(430, 1460)
        val hMils = ((hPt / 72f) * 1000f).toInt().coerceIn(5800, 21000)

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
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = buildPosReceiptThermalPdf(context, sale, settings)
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
        val thermalSize = PrintAttributes.MediaSize("THERMAL_80MM", "Thermal 80mm Roll", 3150, hMils)
        val attrs = PrintAttributes.Builder()
            .setMediaSize(thermalSize)
            .setResolution(PrintAttributes.Resolution("thermal", "Thermal", 203, 203))
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    private fun drawPosReceiptThermal(
        c: Canvas,
        w: Float,
        h: Float,
        sale: RetailSale,
        settings: ShopSettings,
        logo: Bitmap?
    ) {
        c.drawColor(Color.WHITE)
        val pad = 9f
        val cx = w / 2f
        val isClosed = sale.status.equals("Cancelled", true) || sale.status.equals("Refunded", true)
        val hasCash = sale.paymentMode.equals("Cash", true) && sale.cashTendered > 0.0
        val taxableNet = (sale.totalAmount - sale.vatAmount).coerceAtLeast(0.0)
        val dash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.BLACK
            strokeWidth = 0.8f
            pathEffect = DashPathEffect(floatArrayOf(3f, 2f), 0f)
        }
        var y = 10f
        if (logo != null) {
            c.drawBitmap(logo, null, RectF(cx - 17f, y, cx + 17f, y + 34f), null)
            y += 40f
        }
        c.drawText(settings.name.take(30), cx, y + 6f, paint(Color.BLACK, 10.5f, bold = true).apply { textAlign = Paint.Align.CENTER })
        y += 14f
        c.drawText(AtelierLogic.shopNameAr(settings), cx, y + 5f, paint(Color.BLACK, 9f, bold = true).apply { textAlign = Paint.Align.CENTER })
        y += 12f
        if (settings.address.isNotBlank()) {
            c.drawText(settings.address.take(44), cx, y + 4f, paint(Color.BLACK, 6.2f).apply { textAlign = Paint.Align.CENTER })
            y += 8.5f
            if (settings.address.length > 44) {
                c.drawText(settings.address.substring(44).trim().take(44), cx, y + 4f, paint(Color.BLACK, 6.2f).apply { textAlign = Paint.Align.CENTER })
                y += 8.5f
            }
        }
        val addrAr = AtelierLogic.shopAddressAr(settings)
        if (addrAr.isNotBlank()) {
            val mid = addrAr.indexOf(' ', (addrAr.length / 2).coerceAtLeast(10))
            if (mid > 0 && addrAr.length > 44) {
                c.drawText(addrAr.substring(0, mid), cx, y + 4f, paint(Color.BLACK, 6.4f).apply { textAlign = Paint.Align.CENTER })
                y += 9f
                c.drawText(addrAr.substring(mid + 1), cx, y + 4f, paint(Color.BLACK, 6.4f).apply { textAlign = Paint.Align.CENTER })
                y += 9f
            } else {
                c.drawText(addrAr, cx, y + 4f, paint(Color.BLACK, 6.4f).apply { textAlign = Paint.Align.CENTER })
                y += 9f
            }
        }
        c.drawText("TRN: ${settings.trn}", cx, y + 5f, paint(Color.BLACK, 6.8f, bold = true).apply { textAlign = Paint.Align.CENTER })
        y += 9.5f
        if (settings.phone.isNotBlank()) {
            c.drawText("Tel: ${settings.phone}", cx, y + 5f, paint(Color.BLACK, 7f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })
            y += 9.5f
            c.drawText("هاتف: ${AtelierLogic.shopPhoneAr(settings)}", cx, y + 5f, paint(Color.BLACK, 7.2f, bold = true).apply { textAlign = Paint.Align.CENTER })
            y += 10f
        }
        val badgeRect = RectF(cx - 64f, y + 1f, cx + 64f, y + 15f)
        c.drawRect(badgeRect, strokePaint(Color.BLACK, 1f))
        c.drawText(if (isClosed) sale.status.uppercase() else "TAX INVOICE · فاتورة ضريبية", cx, y + 10.8f, paint(Color.BLACK, 6.8f, bold = true).apply { textAlign = Paint.Align.CENTER })
        y += 21f

        c.drawLine(pad, y, w - pad, y, dash)
        y += 10f
        c.drawText("Bill: ${sale.billNo}", pad, y, paint(Color.BLACK, 7.4f, bold = true, mono = true))
        c.drawText(sale.dateIso.take(10), w - pad, y, paint(Color.BLACK, 7.2f, mono = true).apply { textAlign = Paint.Align.RIGHT })
        y += 10.5f
        c.drawText("Client: ${sale.customerName.ifBlank { "Walk-in" }.take(22)}", pad, y, paint(Color.BLACK, 7.2f, bold = true))
        c.drawText(sale.paymentMode, w - pad, y, paint(Color.BLACK, 7.2f, bold = true).apply { textAlign = Paint.Align.RIGHT })
        if (sale.customerPhone.isNotBlank()) {
            y += 10f
            c.drawText("Mobile: ${sale.customerPhone}", pad, y, paint(Color.BLACK, 7f, mono = true))
        }
        y += 7f
        c.drawLine(pad, y, w - pad, y, dash)
        y += 9f
        c.drawText("ITEM / الصنف", pad, y, paint(Color.BLACK, 6.6f, bold = true))
        c.drawText("AMOUNT", w - pad, y, paint(Color.BLACK, 6.6f, bold = true).apply { textAlign = Paint.Align.RIGHT })
        y += 3.5f
        c.drawLine(pad, y, w - pad, y, strokePaint(Color.BLACK, 0.8f))
        y += 10f

        sale.items.forEachIndexed { idx, line ->
            val lt = line.price * line.qty
            c.drawText("${idx + 1}. ${line.name.take(26)}", pad, y, paint(Color.BLACK, 7.4f, bold = true))
            DirhamCanvasDrawer.drawAmount(c, lt, w - pad, y, paint(Color.BLACK, 7.6f, bold = true, mono = true), settings.currency, alignRight = true)
            y += 9.5f
            val lineSpec = AtelierLogic.formatCartLineSpec(line)
            val metaLine = buildList {
                add("${line.qty} × ${"%.2f".format(line.price)}")
                if (lineSpec.isNotBlank()) add(lineSpec)
                if (line.sku.isNotBlank()) add(line.sku)
            }.joinToString(" · ")
            c.drawText(metaLine.take(48), pad + 6f, y, paint(Color.BLACK, 6.2f, mono = true))
            if (line.note.isNotBlank()) {
                y += 8f
                c.drawText("Note: ${line.note.take(30)}", pad + 6f, y, paint(Color.BLACK, 6f))
            }
            y += 12f
        }
        y -= 2f
        c.drawLine(pad, y, w - pad, y, dash)
        y += 10f

        val effPaidTh = if (sale.paidAmount >= 0.0) sale.paidAmount else (sale.totalAmount - sale.dueAmount).coerceAtLeast(0.0)
        val effDueTh = sale.dueAmount.coerceAtLeast(0.0)

        fun thRow(lbl: String, amt: Double, bold: Boolean = false, size: Float = 7.4f, pfx: String = "") {
            c.drawText(lbl, pad, y, paint(Color.BLACK, size, bold = bold))
            DirhamCanvasDrawer.drawAmount(c, amt, w - pad, y, paint(Color.BLACK, size, bold = bold, mono = true), settings.currency, prefix = pfx, alignRight = true)
            y += if (bold) 12.5f else 10.5f
        }
        thRow("Subtotal / الفرعي", sale.subtotal)
        if (sale.discountAmount > 0.0) thRow("Discount", sale.discountAmount, pfx = "-")
        if (sale.taxRemoved) {
            thRow("Tax (Removed)", 0.0)
        } else {
            thRow("Taxable (Excl. VAT)", taxableNet)
            thRow("VAT 5% (incl.) / الضريبة", sale.vatAmount)
        }
        if (sale.shippingAmount > 0.0) thRow("Shipping / التوصيل", sale.shippingAmount)
        y -= 2f
        c.drawLine(pad, y, w - pad, y, strokePaint(Color.BLACK, 1.2f))
        y += 12f
        thRow(if (isClosed) sale.status.uppercase() else "TOTAL / الإجمالي", sale.totalAmount, bold = true, size = 10f)
        c.drawLine(pad, y - 5f, w - pad, y - 5f, strokePaint(Color.BLACK, 1.2f))
        y += 5f
        if (effDueTh > 0.01) {
            thRow("Paid / المدفوع", effPaidTh, size = 7.2f)
            thRow("Due / المتبقي", effDueTh, bold = true, size = 7.6f)
        }
        if (hasCash) {
            thRow("Cash Tendered", sale.cashTendered, size = 7f)
            thRow("Change Due", sale.changeDue, bold = true, size = 7.4f)
        }
        if (sale.billNote.isNotBlank()) {
            c.drawText("Note: ${sale.billNote.take(36)}", pad, y + 3f, paint(Color.BLACK, 6.2f))
            y += 10f
        }
        c.drawLine(pad, y, w - pad, y, dash)
        y += 7f

        val qrBmp = CodeGenerators.generateQrBitmap(buildPosQrPayload(sale, settings), 200)
        val cleanBar = sale.billNo.filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "POS-1" }
        val barBmp = CodeGenerators.generateBarcode128Bitmap(cleanBar, 720, 160, thicknessLevel = 2)
        val qrSz = 42f
        c.drawRect(RectF(pad + 2f, y, pad + 2f + qrSz, y + qrSz), strokePaint(Color.BLACK, 0.7f))
        c.drawBitmap(qrBmp, null, RectF(pad + 4f, y + 2f, pad + qrSz, y + qrSz - 2f), null)
        val barLeft = pad + qrSz + 10f
        val barW = (w - pad - barLeft).coerceAtLeast(80f)
        c.drawBitmap(barBmp, null, RectF(barLeft, y + 4f, barLeft + barW, y + 32f), crispBarcodePaint())
        c.drawText(cleanBar, barLeft + barW / 2f, y + 41f, paint(Color.BLACK, 7f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })
        y += qrSz + 12f

        c.drawText("Thank you! · شكراً لتسوقكم معنا", cx, y, paint(Color.BLACK, 7f, bold = true).apply { textAlign = Paint.Align.CENTER })
        y += 9.5f
        AtelierLogic.posThermalPolicyLines(settings).forEachIndexed { idx, line ->
            if (y < h - 4f) {
                c.drawText(
                    line,
                    cx,
                    y,
                    paint(Color.BLACK, if (idx == 0) 5.8f else 5.3f, bold = idx == 0).apply { textAlign = Paint.Align.CENTER }
                )
                y += 8f
            }
        }
    }

    fun sharePosReceiptPdf(
        context: Context,
        sale: RetailSale,
        settings: ShopSettings,
        thermal: Boolean = false
    ): Boolean {
        return try {
            val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val safeBill = sale.billNo.replace(Regex("[^A-Za-z0-9_-]"), "")
            val tag = if (thermal) "THERMAL_80MM" else "A4"
            val file = File(dir, "${safeBill}_POS_$tag.pdf")
            val doc = if (thermal) buildPosReceiptThermalPdf(context, sale, settings) else buildPosReceiptPdf(context, sale, settings)
            FileOutputStream(file).use { out -> doc.writeTo(out) }
            doc.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${settings.name} · ${sale.billNo} (POS $tag)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share / Save POS Invoice PDF ($tag)"))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun buildOrderQrPayload(order: BespokeOrder, settings: ShopSettings): String {
        val pcs = order.items.sumOf { it.spec.quantity }
        val bal = AtelierLogic.orderBalanceDue(order)
        return "INV:${order.invoiceNo}|NAME:${order.customerName}|TEL:${order.customerPhone}|PCS:$pcs|BAL:${settings.currency} ${"%.2f".format(bal)}|DUE:${order.deliveryDate}"
    }

    fun buildClientQrPayload(client: CustomerSummary, settings: ShopSettings): String {
        val lastInv = client.lastOrder?.invoiceNo ?: "CLIENT"
        return "CLIENT:${client.key}|NAME:${client.name}|TEL:${client.phone}|INV:$lastInv|SHOP:${settings.name}"
    }

    fun printClientQrCard(
        context: Context,
        client: CustomerSummary,
        settings: ShopSettings,
        loyalty: AtelierLogic.LoyaltySummary? = null
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val safeName = client.name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Client" }
        val jobName = "MY_STYLE_Client_QR_$safeName"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = PdfDocument()
                val page = doc.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create())
                val c = page.canvas
                c.drawColor(Color.WHITE)
                val logo = LogoHelper.loadShopLogoBitmap(context, settings)
                val cx = A4_WIDTH / 2f
                val cardBottom = if (loyalty != null && settings.loyaltyEnabled) 560f else 520f
                val card = RectF(64f, 64f, A4_WIDTH - 64f, cardBottom)
                c.drawRoundRect(card, 18f, 18f, fillPaint(Color.parseColor("#FAF8F3")))
                c.drawRoundRect(card, 18f, 18f, strokePaint(GOLD, 2.5f))
                c.drawRoundRect(RectF(64f, 64f, A4_WIDTH - 64f, 146f), 18f, 18f, fillPaint(NAVY))
                c.drawRect(64f, 120f, A4_WIDTH - 64f, 146f, fillPaint(NAVY))
                if (logo != null) {
                    c.drawRoundRect(RectF(86f, 80f, 134f, 128f), 10f, 10f, fillPaint(Color.WHITE))
                    c.drawBitmap(logo, null, RectF(90f, 84f, 130f, 124f), null)
                }
                val qx = if (logo != null) 148f else 88f
                val passLbl = if (loyalty != null && settings.loyaltyEnabled) "LOYALTY PASS · بطاقة الولاء" else "CUSTOMER QR PASS · بطاقة العميل"
                c.drawText(settings.name, qx, 96f, paint(Color.WHITE, 17f, bold = true))
                c.drawText(AtelierLogic.shopNameAr(settings), qx, 111f, paint(Color.parseColor("#E7CFA0"), 10.5f, bold = true))
                c.drawText(AtelierLogic.shopAddressAr(settings).take(66), qx, 124f, paint(Color.parseColor("#CBD5E1"), 7.4f))
                c.drawText("هاتف: ${AtelierLogic.shopPhoneAr(settings)}  ·  $passLbl", qx, 137f, paint(Color.parseColor("#CBD5E1"), 8.2f, bold = true))

                c.drawText(client.name, cx, 182f, paint(NAVY, 22f, bold = true).apply { textAlign = Paint.Align.CENTER })
                c.drawText(client.phone, cx, 206f, paint(SLATE, 13f, mono = true).apply { textAlign = Paint.Align.CENTER })
                c.drawText("${client.vipTier.uppercase()} · ${client.ordersCount} ORDERS", cx, 228f, paint(GOLD_DARK, 10.5f, bold = true).apply { textAlign = Paint.Align.CENTER })

                val qrTop: Float
                val qrPayload: String
                val barCode: String
                if (loyalty != null && settings.loyaltyEnabled) {
                    val box = RectF(cx - 140f, 240f, cx + 140f, 272f)
                    c.drawRoundRect(box, 10f, 10f, fillPaint(Color.parseColor("#FAF3E0")))
                    c.drawRoundRect(box, 10f, 10f, strokePaint(GOLD, 1.5f))
                    c.drawText(
                        "★ ${loyalty.availablePoints} pts = ${AtelierLogic.formatMoney(loyalty.valueAed, settings.currency)}",
                        cx, 261f,
                        paint(NAVY, 13f, bold = true).apply { textAlign = Paint.Align.CENTER }
                    )
                    qrTop = 286f
                    qrPayload = AtelierLogic.buildLoyaltyQrPayload(client.name, client.phone, client.key, loyalty, settings)
                    barCode = AtelierLogic.buildLoyaltyBarcode(client.phone, client.key)
                } else {
                    qrTop = 244f
                    qrPayload = buildClientQrPayload(client, settings)
                    barCode = (client.lastOrder?.invoiceNo ?: client.phone).filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "CLIENT" }
                }

                val qrBmp = CodeGenerators.generateQrBitmap(qrPayload, 420)
                val qrRect = RectF(cx - 88f, qrTop, cx + 88f, qrTop + 176f)
                c.drawRoundRect(RectF(qrRect.left - 8f, qrRect.top - 8f, qrRect.right + 8f, qrRect.bottom + 8f), 12f, 12f, fillPaint(Color.WHITE))
                c.drawRoundRect(RectF(qrRect.left - 8f, qrRect.top - 8f, qrRect.right + 8f, qrRect.bottom + 8f), 12f, 12f, strokePaint(BORDER, 1.5f))
                c.drawBitmap(qrBmp, null, qrRect, null)

                val barBmp = CodeGenerators.generateBarcode128Bitmap(barCode, 960, 220, thicknessLevel = 2)
                val barTop = qrTop + 190f
                c.drawBitmap(barBmp, null, RectF(cx - 125f, barTop, cx + 125f, barTop + 50f), crispBarcodePaint())
                c.drawText(barCode, cx, barTop + 68f, paint(NAVY, 11f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

                doc.finishPage(page)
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
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    fun shareLoyaltyPassPng(
        context: Context,
        client: CustomerSummary,
        loyalty: AtelierLogic.LoyaltySummary,
        settings: ShopSettings,
        captionText: String
    ): Boolean {
        return try {
            val w = 900
            val h = 1320
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)

            // Dark luxury card backdrop with gold border
            c.drawColor(Color.parseColor("#0B1120"))
            val outer = RectF(28f, 28f, (w - 28).toFloat(), (h - 28).toFloat())
            c.drawRoundRect(outer, 44f, 44f, fillPaint(NAVY))
            c.drawRoundRect(outer, 44f, 44f, strokePaint(GOLD, 6f))
            // Soft gold top accent strip
            c.drawRoundRect(RectF(62f, 62f, (w - 62).toFloat(), 210f), 26f, 26f, fillPaint(Color.parseColor("#162238")))
            c.drawRoundRect(RectF(62f, 62f, (w - 62).toFloat(), 210f), 26f, 26f, strokePaint(Color.parseColor("#5C4A26"), 2f))

            val logo = LogoHelper.loadShopLogoBitmap(context, settings)
            if (logo != null) {
                val logoBg = RectF(90f, 88f, 184f, 182f)
                c.drawRoundRect(logoBg, 20f, 20f, fillPaint(Color.WHITE))
                c.drawBitmap(logo, null, RectF(98f, 96f, 176f, 174f), null)
            }
            val tx = if (logo != null) 210f else 92f
            c.drawText(settings.name.take(28), tx, 126f, paint(Color.WHITE, 34f, bold = true))
            c.drawText(AtelierLogic.shopNameAr(settings).take(32), tx, 162f, paint(Color.parseColor("#E7CFA0"), 23f, bold = true))
            c.drawText("LOYALTY PASS · بطاقة الولاء", tx, 192f, paint(Color.parseColor("#94A3B8"), 19f, bold = true))

            val cx = w / 2f
            c.drawText(client.name.take(28), cx, 290f, paint(Color.WHITE, 46f, bold = true).apply { textAlign = Paint.Align.CENTER })
            c.drawText(client.phone, cx, 336f, paint(Color.parseColor("#CBD5E1"), 26f, mono = true).apply { textAlign = Paint.Align.CENTER })
            c.drawText("${client.vipTier.uppercase()} MEMBER · ${client.ordersCount} ORDERS", cx, 376f, paint(Color.parseColor("#E7CFA0"), 21f, bold = true).apply { textAlign = Paint.Align.CENTER })

            // Balance Highlight Box
            val balBox = RectF(84f, 412f, (w - 84).toFloat(), 540f)
            c.drawRoundRect(balBox, 26f, 26f, fillPaint(Color.parseColor("#FAF3E0")))
            c.drawRoundRect(balBox, 26f, 26f, strokePaint(GOLD, 4f))
            c.drawText("AVAILABLE LOYALTY BALANCE · الرصيد المتاح", cx, 456f, paint(GOLD_DARK, 19f, bold = true).apply { textAlign = Paint.Align.CENTER })
            c.drawText(
                "★ ${loyalty.availablePoints} pts = ${AtelierLogic.formatMoney(loyalty.valueAed, settings.currency)}",
                cx, 512f,
                paint(NAVY, 42f, bold = true).apply { textAlign = Paint.Align.CENTER }
            )

            val passId = AtelierLogic.buildLoyaltyBarcode(client.phone, client.key)
            val qrPayload = AtelierLogic.buildLoyaltyQrPayload(client.name, client.phone, client.key, loyalty, settings)
            val qrBmp = CodeGenerators.generateQrBitmap(qrPayload, 520)
            val qrCard = RectF(cx - 210f, 578f, cx + 210f, 998f)
            c.drawRoundRect(qrCard, 30f, 30f, fillPaint(Color.WHITE))
            c.drawBitmap(qrBmp, null, RectF(qrCard.left + 26f, qrCard.top + 26f, qrCard.right - 26f, qrCard.bottom - 26f), null)

            // Barcode strip
            val barCard = RectF(84f, 1028f, (w - 84).toFloat(), 1190f)
            c.drawRoundRect(barCard, 24f, 24f, fillPaint(Color.WHITE))
            val barBmp = CodeGenerators.generateBarcode128Bitmap(passId, 960, 220, thicknessLevel = 2)
            c.drawBitmap(barBmp, null, RectF(barCard.left + 40f, barCard.top + 20f, barCard.right - 40f, barCard.top + 118f), crispBarcodePaint())
            c.drawText(passId, cx, barCard.top + 148f, paint(NAVY, 24f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

            c.drawText("Scan at checkout to earn & redeem points", cx, 1236f, paint(Color.parseColor("#CBD5E1"), 20f).apply { textAlign = Paint.Align.CENTER })
            c.drawText("امسح الرمز عند الدفع لكسب واستبدال النقاط", cx, 1266f, paint(Color.parseColor("#E7CFA0"), 20f, bold = true).apply { textAlign = Paint.Align.CENTER })

            val dir = File(context.cacheDir, "passes").apply { mkdirs() }
            val safe = client.name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Member" }
            val file = File(dir, "LoyaltyPass_${safe}.png")
            FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
            bmp.recycle()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, captionText)
                putExtra(Intent.EXTRA_SUBJECT, "${settings.name} Loyalty Pass · ${client.name}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Loyalty Pass (WhatsApp / Save)"))
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun drawInvoiceA4(
        c: Canvas,
        order: BespokeOrder,
        settings: ShopSettings,
        logo: Bitmap?
    ) {
        c.drawColor(Color.WHITE)
        val m = 36f
        val contentW = A4_WIDTH - m * 2
        val bal = AtelierLogic.orderBalanceDue(order)
        val totalPcs = order.items.sumOf { it.spec.quantity }

        // Top Navy Header Band
        val bandRect = RectF(0f, 0f, A4_WIDTH.toFloat(), 116f)
        c.drawRect(bandRect, fillPaint(NAVY))
        c.drawRect(RectF(0f, 112f, A4_WIDTH.toFloat(), 116f), fillPaint(GOLD))

        logo?.let {
            c.drawRoundRect(RectF(m, 22f, m + 64f, 86f), 10f, 10f, fillPaint(Color.WHITE))
            c.drawBitmap(it, null, RectF(m + 4f, 26f, m + 60f, 82f), null)
        }
        val textX = if (logo != null) m + 78f else m
        c.drawText(settings.name, textX, 37f, paint(Color.WHITE, 18.5f, bold = true))
        c.drawText(AtelierLogic.shopNameAr(settings), textX, 53f, paint(GOLD, 10.5f))
        c.drawText("TRN: ${settings.trn}  ·  Tel: ${settings.phone}", textX, 68f, paint(Color.parseColor("#CBD5E1"), 8.8f))
        c.drawText("هاتف: ${AtelierLogic.shopPhoneAr(settings)}  ·  الرقم الضريبي: ${AtelierLogic.toArabicDigits(settings.trn)}", textX, 80f, paint(Color.parseColor("#E2E8F0"), 8.2f))
        c.drawText(settings.address.take(78), textX, 93f, paint(Color.parseColor("#94A3B8"), 7.3f))
        c.drawText(AtelierLogic.shopAddressAr(settings).take(82), textX, 104f, paint(Color.parseColor("#CBD5E1"), 7.2f))

        val invBadgePaint = paint(GOLD, 11f, bold = true).apply { textAlign = Paint.Align.RIGHT }
        c.drawText("TAX INVOICE (A4)", A4_WIDTH - m, 42f, invBadgePaint)
        val invNoPaint = paint(Color.WHITE, 20f, bold = true, mono = true).apply { textAlign = Paint.Align.RIGHT }
        c.drawText(order.invoiceNo, A4_WIDTH - m, 68f, invNoPaint)
        val dateRight = paint(Color.parseColor("#CBD5E1"), 9f).apply { textAlign = Paint.Align.RIGHT }
        c.drawText("Date: ${order.createdAtIso.take(10)}", A4_WIDTH - m, 84f, dateRight)
        c.drawText("Due: ${order.deliveryDate}", A4_WIDTH - m, 98f, dateRight)

        // Client Card
        var y = 136f
        c.drawRoundRect(RectF(m, y, m + contentW, y + 66f), 10f, 10f, fillPaint(LIGHT_BG))
        c.drawRoundRect(RectF(m, y, m + contentW, y + 66f), 10f, 10f, strokePaint(BORDER, 1f))
        c.drawText("BILL TO", m + 14f, y + 18f, paint(GOLD_DARK, 8.5f, bold = true))
        c.drawText(order.customerName, m + 14f, y + 36f, paint(NAVY, 14f, bold = true))
        c.drawText("Phone / WhatsApp: ${order.customerPhone}", m + 14f, y + 52f, paint(SLATE, 10f, mono = true))

        val rightStatX = A4_WIDTH - m - 14f
        val rAlignLabel = paint(MUTED, 8.5f, bold = true).apply { textAlign = Paint.Align.RIGHT }
        val rAlignVal = paint(NAVY, 12f, bold = true, mono = true).apply { textAlign = Paint.Align.RIGHT }
        c.drawText("TOTAL PIECES", rightStatX, y + 18f, rAlignLabel)
        c.drawText("$totalPcs PCS", rightStatX, y + 36f, rAlignVal)
        c.drawText("Status: ${order.status}${if (order.isUrgent) " · URGENT" else ""}", rightStatX, y + 52f, paint(if (order.isUrgent) CRIMSON else SLATE, 9.5f, bold = order.isUrgent).apply { textAlign = Paint.Align.RIGHT })

        // Items Table Header
        y += 88f
        c.drawRoundRect(RectF(m, y, m + contentW, y + 26f), 6f, 6f, fillPaint(NAVY))
        c.drawText("#", m + 10f, y + 17f, paint(Color.WHITE, 9f, bold = true))
        c.drawText("ITEM & BESPOKE SPECIFICATION", m + 30f, y + 17f, paint(Color.WHITE, 9f, bold = true))
        c.drawText("QTY", m + 340f, y + 17f, paint(Color.WHITE, 9f, bold = true))
        c.drawText("UNIT", m + 390f, y + 17f, paint(Color.WHITE, 9f, bold = true))
        c.drawText("AMOUNT", A4_WIDTH - m - 10f, y + 17f, paint(Color.WHITE, 9f, bold = true).apply { textAlign = Paint.Align.RIGHT })
        y += 32f

        order.items.forEachIndexed { idx, item ->
            val s = item.spec
            val lineTotal = s.price * s.quantity
            val showInvPocket = AtelierLogic.shouldShowChestPocket(s)
            val rowH = if (showInvPocket) 62f else 48f
            if (idx % 2 == 1) {
                c.drawRect(RectF(m, y - 4f, m + contentW, y + rowH - 4f), fillPaint(LIGHT_BG))
            }
            c.drawText("${idx + 1}", m + 10f, y + 16f, paint(NAVY, 10f, bold = true, mono = true))
            c.drawText("${s.style} — ${s.selectedModelLabel}".take(42), m + 30f, y + 16f, paint(NAVY, 10.5f, bold = true))
            c.drawText("${s.fabric} · ${s.fabricColorName} (#${s.fabricColorNumber}) · ${s.finishStyle}".take(50), m + 30f, y + 30f, paint(SLATE, 8.5f))
            c.drawText("Collar: ${s.collarType} · Placket: ${s.placketType}".take(48), m + 30f, y + 42f, paint(MUTED, 8f))
            if (showInvPocket) {
                val pOpt = AtelierConstants.chestPocketOptionForValue(s.chestPocketModel)
                val pNo = AtelierConstants.chestPocketModelNumber(s.chestPocketModel)
                c.drawText("Pocket: Model $pNo · ${pOpt.label} (${pOpt.labelAr})".take(48), m + 30f, y + 54f, paint(GOLD_DARK, 8f, bold = true))
                val pBoxLeft = m + 280f
                val pBoxTop = y - 1f
                c.drawRoundRect(RectF(pBoxLeft, pBoxTop, pBoxLeft + 52f, pBoxTop + 56f), 6f, 6f, fillPaint(Color.parseColor("#FAF8F3")))
                c.drawRoundRect(RectF(pBoxLeft, pBoxTop, pBoxLeft + 52f, pBoxTop + 56f), 6f, 6f, strokePaint(GOLD, 1.4f))
                PocketVectorDrawing.drawOnAndroidCanvas(c, pOpt.shape, pBoxLeft + 4f, pBoxTop + 2f, 44f, 43f, darkBg = false)
                c.drawText("MODEL $pNo", pBoxLeft + 26f, pBoxTop + 52f, paint(NAVY, 6.5f, bold = true).apply { textAlign = Paint.Align.CENTER })
            }
            c.drawText("${s.quantity}", m + 344f, y + 18f, paint(NAVY, 10f, bold = true, mono = true))
            DirhamCanvasDrawer.drawAmount(c, s.price, m + 388f, y + 18f, paint(SLATE, 9f, mono = true), settings.currency)
            DirhamCanvasDrawer.drawAmount(c, lineTotal, A4_WIDTH - m - 10f, y + 18f, paint(NAVY, 9.8f, bold = true, mono = true), settings.currency, alignRight = true)
            y += rowH
            c.drawLine(m, y - 2f, m + contentW, y - 2f, strokePaint(BORDER, 0.7f))
        }

        // Totals Summary Box
        y += 18f
        val totX = A4_WIDTH - m - 246f
        val totW = 246f
        val boxH = if (order.discountAmount > 0) 150f else 132f
        c.drawRoundRect(RectF(totX, y, totX + totW, y + boxH), 10f, 10f, fillPaint(GOLD_BG))
        c.drawRoundRect(RectF(totX, y, totX + totW, y + boxH), 10f, 10f, strokePaint(GOLD, 1f))

        var ty = y + 22f
        drawCurrencyLine(c, "Subtotal", order.subtotal, totX + 12f, totX + totW - 12f, ty, false, settings.currency)
        ty += 18f
        if (order.discountAmount > 0) {
            drawCurrencyLine(c, "Discount", order.discountAmount, totX + 12f, totX + totW - 12f, ty, false, settings.currency, prefix = "-", valueColor = EMERALD)
            ty += 18f
        }
        drawCurrencyLine(c, "VAT Included (5%)", order.vatAmount, totX + 12f, totX + totW - 12f, ty, false, settings.currency)
        ty += 20f
        c.drawLine(totX + 12f, ty - 8f, totX + totW - 12f, ty - 8f, strokePaint(GOLD, 1f))
        drawCurrencyLine(c, "TOTAL", order.totalAmount, totX + 12f, totX + totW - 12f, ty + 6f, true, settings.currency, size = 12f)
        ty += 24f
        drawCurrencyLine(c, "Paid (${order.advancePaymentMode})", order.advancePaid + order.balancePaid, totX + 12f, totX + totW - 12f, ty, false, settings.currency, size = 9.5f, valueColor = EMERALD)
        ty += 20f
        drawCurrencyLine(c, "BALANCE DUE", bal, totX + 12f, totX + totW - 12f, ty, true, settings.currency, size = 11.5f, valueColor = if (bal > 0) CRIMSON else EMERALD)

        // Notes on left of totals
        if (order.notes.isNotBlank()) {
            c.drawText("ORDER NOTES", m, y + 16f, paint(GOLD_DARK, 8.5f, bold = true))
            c.drawText(order.notes.take(60), m, y + 34f, paint(SLATE, 9.5f))
        }
        c.drawText("Served by: ${order.staffName}", m, y + boxH - 10f, paint(MUTED, 9f))

        // Tailoring & Kandoora Exchange Policy Box
        val policyTop = (y + boxH + 12f).coerceAtMost(A4_HEIGHT - 296f)
        val policyH = drawPolicyBoxOnCanvas(
            c = c,
            left = m,
            top = policyTop,
            width = contentW,
            title = "TAILORING & KANDOORA POLICY · سياسة التفصيل والكندورة (UAE)",
            enLines = AtelierLogic.tailoringPolicyLinesEn(settings),
            arSummary = AtelierLogic.tailoringPolicySummaryAr(settings)
        )

        // Signature lines
        val sigY = (policyTop + policyH + 22f).coerceAtLeast(A4_HEIGHT - 160f).coerceAtMost(A4_HEIGHT - 128f)
        c.drawLine(m, sigY, m + 168f, sigY, strokePaint(BORDER, 1f))
        c.drawText("Customer Signature", m, sigY + 13f, paint(MUTED, 8.2f, bold = true))
        c.drawLine(A4_WIDTH - m - 168f, sigY, A4_WIDTH - m, sigY, strokePaint(BORDER, 1f))
        c.drawText("Authorized Signatory", A4_WIDTH - m - 168f, sigY + 13f, paint(MUTED, 8.2f, bold = true))

        // Bottom-right compact QR + Barcode verification band
        val footY = A4_HEIGHT - 96f
        c.drawLine(m, footY - 10f, A4_WIDTH - m, footY - 10f, strokePaint(BORDER, 0.8f))

        val barCode = order.invoiceNo.filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "K-1001" }
        val barBmp = CodeGenerators.generateBarcode128Bitmap(barCode, 600, 120, thicknessLevel = 2)
        val barW = 132f
        val barH = 34f
        val barFrame = RectF(A4_WIDTH - m - barW, footY + 10f, A4_WIDTH - m, footY + 10f + barH)
        c.drawRect(barFrame, fillPaint(Color.WHITE))
        c.drawRect(barFrame, strokePaint(BORDER, 0.7f))
        c.drawBitmap(barBmp, null, RectF(barFrame.left + 5f, barFrame.top + 3f, barFrame.right - 5f, barFrame.bottom - 3f), crispBarcodePaint())
        c.drawText(order.invoiceNo, barFrame.centerX(), barFrame.bottom + 10f, paint(NAVY, 8f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

        val qrSize = 52f
        val qrLeft = barFrame.left - 10f - qrSize
        val qrBmp = CodeGenerators.generateQrBitmap(buildOrderQrPayload(order, settings), 220)
        c.drawRoundRect(RectF(qrLeft - 1.5f, footY - 1.5f, qrLeft + qrSize + 1.5f, footY + qrSize + 1.5f), 4f, 4f, fillPaint(Color.WHITE))
        c.drawRoundRect(RectF(qrLeft - 1.5f, footY - 1.5f, qrLeft + qrSize + 1.5f, footY + qrSize + 1.5f), 4f, 4f, strokePaint(BORDER, 0.7f))
        c.drawBitmap(qrBmp, null, RectF(qrLeft, footY, qrLeft + qrSize, footY + qrSize), null)
        c.drawText("Order QR", qrLeft + qrSize / 2f, footY + qrSize + 9f, paint(MUTED, 6.8f).apply { textAlign = Paint.Align.CENTER })

        c.drawText("Thank you for choosing ${settings.name}", m, footY + 26f, paint(MUTED, 8.2f, bold = true))
        c.drawText("UAE Tax Invoice · 5% VAT Inclusive", m, footY + 40f, paint(MUTED, 7.2f))
    }

    private fun drawPosInvoiceA4(
        c: Canvas,
        sale: RetailSale,
        settings: ShopSettings,
        logo: Bitmap?
    ) {
        c.drawColor(Color.WHITE)
        val m = 28f
        val contentW = A4_WIDTH - m * 2
        val totalQty = sale.items.sumOf { it.qty }
        val isClosed = sale.status.equals("Cancelled", true) || sale.status.equals("Refunded", true)
        val taxableNet = (sale.totalAmount - sale.vatAmount).coerceAtLeast(0.0)

        // Compact Header Band
        val hdrH = 98f
        c.drawRect(RectF(0f, 0f, A4_WIDTH.toFloat(), hdrH), fillPaint(NAVY))
        c.drawRect(RectF(0f, hdrH - 3.5f, A4_WIDTH.toFloat(), hdrH), fillPaint(GOLD))

        logo?.let {
            c.drawRoundRect(RectF(m, 20f, m + 54f, 74f), 8f, 8f, fillPaint(Color.WHITE))
            c.drawBitmap(it, null, RectF(m + 3f, 23f, m + 51f, 71f), null)
        }
        val textX = if (logo != null) m + 64f else m
        c.drawText(settings.name, textX, 30f, paint(Color.WHITE, 15.5f, bold = true))
        c.drawText(AtelierLogic.shopNameAr(settings), textX, 44f, paint(GOLD, 9.5f))
        c.drawText("TRN: ${settings.trn}  ·  Tel: ${settings.phone}", textX, 57f, paint(Color.parseColor("#CBD5E1"), 8f))
        c.drawText("هاتف: ${AtelierLogic.shopPhoneAr(settings)}  ·  الرقم الضريبي: ${AtelierLogic.toArabicDigits(settings.trn)}", textX, 68f, paint(Color.parseColor("#E2E8F0"), 7.6f))
        c.drawText(settings.address.take(80), textX, 80f, paint(Color.parseColor("#94A3B8"), 6.9f))
        c.drawText(AtelierLogic.shopAddressAr(settings).take(84), textX, 90f, paint(Color.parseColor("#CBD5E1"), 6.9f))

        c.drawText("TAX INVOICE · POS", A4_WIDTH - m, 30f, paint(GOLD, 9.5f, bold = true).apply { textAlign = Paint.Align.RIGHT })
        c.drawText(sale.billNo, A4_WIDTH - m, 50f, paint(Color.WHITE, 16.5f, bold = true, mono = true).apply { textAlign = Paint.Align.RIGHT })
        c.drawText("Date: ${sale.dateIso.take(10)}", A4_WIDTH - m, 65f, paint(Color.parseColor("#CBD5E1"), 8f).apply { textAlign = Paint.Align.RIGHT })
        c.drawText("Status: ${sale.status.ifBlank { "Paid" }}", A4_WIDTH - m, 78f, paint(if (isClosed) Color.parseColor("#FCA5A5") else Color.parseColor("#86EFAC"), 8f, bold = true).apply { textAlign = Paint.Align.RIGHT })

        // Compact Bill To / Invoice Details
        var y = hdrH + 10f
        c.drawRoundRect(RectF(m, y, m + contentW, y + 48f), 8f, 8f, fillPaint(LIGHT_BG))
        c.drawRoundRect(RectF(m, y, m + contentW, y + 48f), 8f, 8f, strokePaint(BORDER, 0.9f))
        c.drawText("BILL TO", m + 12f, y + 14f, paint(GOLD_DARK, 7.5f, bold = true))
        c.drawText(sale.customerName.ifBlank { "Walk-in Client" }, m + 12f, y + 29f, paint(NAVY, 12f, bold = true))
        c.drawText(if (sale.customerPhone.isNotBlank()) "Mobile: ${sale.customerPhone}" else "Retail Counter Sale", m + 12f, y + 41f, paint(SLATE, 8.2f, mono = sale.customerPhone.isNotBlank()))

        val rX = A4_WIDTH - m - 12f
        c.drawText("PAYMENT & ITEMS", rX, y + 14f, paint(MUTED, 7.5f, bold = true).apply { textAlign = Paint.Align.RIGHT })
        c.drawText("$totalQty ITEM${if (totalQty == 1) "" else "S"} · ${sale.paymentMode}", rX, y + 29f, paint(NAVY, 10.5f, bold = true).apply { textAlign = Paint.Align.RIGHT })
        c.drawText("Cashier: ${sale.staffName.ifBlank { "Staff" }}", rX, y + 41f, paint(SLATE, 8.2f).apply { textAlign = Paint.Align.RIGHT })

        // Pre-compute bottom section height so EVERY item always fits on ONE single A4 page
        val hasDisc = sale.discountAmount > 0.0
        val hasShip = sale.shippingAmount > 0.0
        val effPaidA4 = if (sale.paidAmount >= 0.0) sale.paidAmount else (sale.totalAmount - sale.dueAmount).coerceAtLeast(0.0)
        val effDueA4 = sale.dueAmount.coerceAtLeast(0.0)
        val hasDue = effDueA4 > 0.01
        val hasCashDetail = sale.paymentMode.equals("Cash", true) && sale.cashTendered > 0.0
        val boxH = 82f + (if (hasDisc) 14f else 0f) + (if (hasShip) 14f else 0f) + (if (hasDue) 28f else 0f) + (if (hasCashDetail) 28f else 0f)
        val footerReserve = 96f // QR + small barcode + signatures + thank-you
        val tableHeaderY = y + 58f
        val tableHeaderH = 22f
        val itemsTopY = tableHeaderY + tableHeaderH + 2f
        val maxItemsBottomY = A4_HEIGHT - footerReserve - boxH - 22f
        val availItemsH = (maxItemsBottomY - itemsTopY).coerceAtLeast(80f)
        val itemCount = sale.items.size.coerceAtLeast(1)
        val rowH = (availItemsH / itemCount).coerceIn(12f, 22f)
        val rowFont = when {
            rowH < 14f -> 7.2f
            rowH < 17f -> 8.0f
            else -> 9.0f
        }
        val rowTextOffset = rowH * 0.68f

        // Items Table Header
        c.drawRoundRect(RectF(m, tableHeaderY, m + contentW, tableHeaderY + tableHeaderH), 5f, 5f, fillPaint(NAVY))
        c.drawText("#", m + 8f, tableHeaderY + 14.5f, paint(Color.WHITE, 8f, bold = true))
        c.drawText("ITEM DESCRIPTION", m + 28f, tableHeaderY + 14.5f, paint(Color.WHITE, 8f, bold = true))
        c.drawText("SKU", m + 284f, tableHeaderY + 14.5f, paint(Color.WHITE, 8f, bold = true))
        c.drawText("QTY", m + 354f, tableHeaderY + 14.5f, paint(Color.WHITE, 8f, bold = true))
        c.drawText("UNIT", m + 394f, tableHeaderY + 14.5f, paint(Color.WHITE, 8f, bold = true))
        c.drawText("AMOUNT", A4_WIDTH - m - 8f, tableHeaderY + 14.5f, paint(Color.WHITE, 8f, bold = true).apply { textAlign = Paint.Align.RIGHT })

        y = itemsTopY
        sale.items.forEachIndexed { idx, line ->
            val lineTotal = line.price * line.qty
            if (idx % 2 == 1) {
                c.drawRect(RectF(m, y, m + contentW, y + rowH), fillPaint(LIGHT_BG))
            }
            val lineSpec = AtelierLogic.formatCartLineSpec(line)
            val baseName = if (lineSpec.isNotBlank()) "${line.name} ($lineSpec)" else line.name
            val desc = if (line.note.isNotBlank()) "$baseName · ${line.note}".take(48) else baseName.take(48)
            c.drawText("${idx + 1}", m + 8f, y + rowTextOffset, paint(NAVY, rowFont - 0.3f, bold = true, mono = true))
            c.drawText(desc, m + 28f, y + rowTextOffset, paint(NAVY, rowFont, bold = true))
            c.drawText(line.sku.take(12), m + 284f, y + rowTextOffset, paint(MUTED, (rowFont - 1f).coerceAtLeast(6.5f), mono = true))
            c.drawText("${line.qty}", m + 358f, y + rowTextOffset, paint(NAVY, rowFont - 0.2f, bold = true, mono = true))
            DirhamCanvasDrawer.drawAmount(c, line.price, m + 394f, y + rowTextOffset, paint(SLATE, (rowFont - 0.5f).coerceAtLeast(6.8f), mono = true), settings.currency)
            DirhamCanvasDrawer.drawAmount(c, lineTotal, A4_WIDTH - m - 8f, y + rowTextOffset, paint(NAVY, rowFont, bold = true, mono = true), settings.currency, alignRight = true)
            y += rowH
            c.drawLine(m, y, m + contentW, y, strokePaint(BORDER, 0.5f))
        }

        // Compact Totals Summary Box right below items (stays cleanly above footer)
        val sumY = (y + 12f).coerceAtMost(A4_HEIGHT - footerReserve - boxH - 8f)
        val totW = 228f
        val totX = A4_WIDTH - m - totW
        c.drawRoundRect(RectF(totX, sumY, totX + totW, sumY + boxH), 8f, 8f, fillPaint(GOLD_BG))
        c.drawRoundRect(RectF(totX, sumY, totX + totW, sumY + boxH), 8f, 8f, strokePaint(GOLD, 0.9f))

        var ty = sumY + 16f
        drawCurrencyLine(c, "Subtotal", sale.subtotal, totX + 10f, totX + totW - 10f, ty, false, settings.currency, size = 8.6f)
        ty += 14f
        if (hasDisc) {
            val dTag = AtelierLogic.formatDiscountTag(sale.discountType, sale.discountValue)
            drawCurrencyLine(c, "Discount${if (dTag.isNotEmpty()) " ($dTag)" else ""}", sale.discountAmount, totX + 10f, totX + totW - 10f, ty, false, settings.currency, size = 8.6f, prefix = "-", valueColor = EMERALD)
            ty += 14f
        }
        if (sale.taxRemoved) {
            drawCurrencyLine(c, "Tax (Removed)", 0.0, totX + 10f, totX + totW - 10f, ty, false, settings.currency, size = 8.4f)
            ty += 14f
        } else {
            drawCurrencyLine(c, "Taxable Net (Excl. VAT)", taxableNet, totX + 10f, totX + totW - 10f, ty, false, settings.currency, size = 8.4f)
            ty += 14f
            drawCurrencyLine(c, "VAT Included (5%)", sale.vatAmount, totX + 10f, totX + totW - 10f, ty, false, settings.currency, size = 8.4f)
            ty += 14f
        }
        if (hasShip) {
            drawCurrencyLine(c, "Shipping", sale.shippingAmount, totX + 10f, totX + totW - 10f, ty, false, settings.currency, size = 8.4f)
            ty += 14f
        }
        ty += 1f
        c.drawLine(totX + 10f, ty - 6f, totX + totW - 10f, ty - 6f, strokePaint(GOLD, 0.9f))
        drawCurrencyLine(
            c,
            if (isClosed) sale.status.uppercase() else if (hasDue) "GRAND TOTAL" else "TOTAL PAID",
            sale.totalAmount,
            totX + 10f,
            totX + totW - 10f,
            ty + 6f,
            true,
            settings.currency,
            size = 11f,
            valueColor = if (isClosed) CRIMSON else NAVY
        )
        if (hasDue) {
            ty += 19f
            drawCurrencyLine(c, "Paid Amount", effPaidA4, totX + 10f, totX + totW - 10f, ty, false, settings.currency, size = 8.2f, valueColor = EMERALD)
            ty += 13f
            drawCurrencyLine(c, "Balance Due", effDueA4, totX + 10f, totX + totW - 10f, ty, true, settings.currency, size = 8.5f, valueColor = CRIMSON)
        }
        if (hasCashDetail) {
            ty += 19f
            drawCurrencyLine(c, "Cash Tendered", sale.cashTendered, totX + 10f, totX + totW - 10f, ty, false, settings.currency, size = 8.2f)
            ty += 13f
            drawCurrencyLine(c, "Change Due", sale.changeDue, totX + 10f, totX + totW - 10f, ty, true, settings.currency, size = 8.5f, valueColor = EMERALD)
        }

        // Left side notes + signatures beside totals box (saves vertical height!)
        if (isClosed && !sale.refundReason.isNullOrBlank()) {
            c.drawText("REASON: ${sale.refundReason.take(52)}", m, sumY + 14f, paint(CRIMSON, 8.5f, bold = true))
        }
        c.drawText(
            if (sale.taxRemoved) "Tax Removed · No cash refund · Exchange ${AtelierLogic.posExchangeDays(settings)} days"
            else "UAE Tax Invoice · 5% VAT Incl. · No cash refund · Exchange ${AtelierLogic.posExchangeDays(settings)} days",
            m, sumY + 26f, paint(MUTED, 7.2f)
        )
        c.drawText("Payment Mode: ${sale.paymentMode}", m, sumY + 39f, paint(SLATE, 8.2f, bold = true))
        if (sale.billNote.isNotBlank()) {
            c.drawText("Note: ${sale.billNote.take(52)}", m, sumY + 52f, paint(GOLD_DARK, 7.8f, bold = true))
        }

        val sigY = sumY + boxH - 12f
        c.drawLine(m, sigY, m + 126f, sigY, strokePaint(BORDER, 0.8f))
        c.drawText("Customer Signature", m, sigY + 10f, paint(MUTED, 7.2f, bold = true))
        c.drawLine(m + 142f, sigY, m + 268f, sigY, strokePaint(BORDER, 0.8f))
        c.drawText("Authorized Signatory", m + 142f, sigY + 10f, paint(MUTED, 7.2f, bold = true))

        val posPolicyTop = (sumY + boxH + 14f).coerceAtMost(A4_HEIGHT - 178f)
        val posPolicyH = drawPolicyBoxOnCanvas(
            c = c,
            left = m,
            top = posPolicyTop,
            width = contentW,
            title = "EXCHANGE & RETURN POLICY · سياسة الاستبدال والاسترجاع (UAE)",
            enLines = AtelierLogic.posPolicyLinesEn(settings),
            arSummary = AtelierLogic.posPolicySummaryAr(settings)
        )

        // Compact QR & Small Barcode tucked into bottom-right corner
        val footY = (posPolicyTop + posPolicyH + 14f).coerceAtMost(A4_HEIGHT - 74f)
        c.drawLine(m, footY - 7f, A4_WIDTH - m, footY - 7f, strokePaint(BORDER, 0.7f))

        val barCode = sale.billNo.filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "POS-501" }
        val barBmp = CodeGenerators.generateBarcode128Bitmap(barCode, 460, 100)
        val barW = 122f
        val barH = 30f
        val barFrame = RectF(A4_WIDTH - m - barW, footY + 8f, A4_WIDTH - m, footY + 8f + barH)
        c.drawRect(barFrame, fillPaint(Color.WHITE))
        c.drawRect(barFrame, strokePaint(BORDER, 0.7f))
        c.drawBitmap(barBmp, null, RectF(barFrame.left + 4f, barFrame.top + 3f, barFrame.right - 4f, barFrame.bottom - 3f), crispBarcodePaint())
        c.drawText(sale.billNo, barFrame.centerX(), barFrame.bottom + 9f, paint(NAVY, 7.6f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

        val qrSize = 46f
        val qrLeft = barFrame.left - 9f - qrSize
        val qrBmp = CodeGenerators.generateQrBitmap(buildPosQrPayload(sale, settings), 200)
        c.drawRoundRect(RectF(qrLeft - 1.5f, footY - 1.5f, qrLeft + qrSize + 1.5f, footY + qrSize + 1.5f), 4f, 4f, fillPaint(Color.WHITE))
        c.drawRoundRect(RectF(qrLeft - 1.5f, footY - 1.5f, qrLeft + qrSize + 1.5f, footY + qrSize + 1.5f), 4f, 4f, strokePaint(BORDER, 0.7f))
        c.drawBitmap(qrBmp, null, RectF(qrLeft, footY, qrLeft + qrSize, footY + qrSize), null)
        c.drawText("Scan QR", qrLeft + qrSize / 2f, footY + qrSize + 8f, paint(MUTED, 6.2f).apply { textAlign = Paint.Align.CENTER })

        c.drawText("Thank you for shopping at ${settings.name}", m, footY + 26f, paint(MUTED, 7.6f, bold = true))
    }

    private fun wrapCanvasText(text: String, p: Paint, maxWidth: Float): List<String> {
        val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = StringBuilder(words[0])
        for (i in 1 until words.size) {
            val candidate = "${current} ${words[i]}"
            if (p.measureText(candidate) <= maxWidth) {
                current.append(' ').append(words[i])
            } else {
                lines.add(current.toString())
                current = StringBuilder(words[i])
            }
        }
        lines.add(current.toString())
        return lines
    }

    private fun drawPolicyBoxOnCanvas(
        c: Canvas,
        left: Float,
        top: Float,
        width: Float,
        title: String,
        enLines: List<String>,
        arSummary: String
    ): Float {
        val padX = 9f
        val innerW = width - padX * 2f
        val titleP = paint(NAVY, 6.9f, bold = true)
        val bodyP = paint(SLATE, 6.1f)
        val arP = paint(GOLD_DARK, 6.0f)
        val wrappedEn = enLines.flatMap { wrapCanvasText("• $it", bodyP, innerW) }
        val wrappedAr = wrapCanvasText(arSummary, arP, innerW)
        val boxH = 15f + wrappedEn.size * 8.2f + 4f + wrappedAr.size * 8.6f + 7f
        val rect = RectF(left, top, left + width, top + boxH)
        c.drawRoundRect(rect, 6f, 6f, fillPaint(LIGHT_BG))
        c.drawRoundRect(rect, 6f, 6f, strokePaint(BORDER, 0.8f))
        var yy = top + 11f
        c.drawText(title, left + padX, yy, titleP)
        yy += 9.2f
        wrappedEn.forEach { ln ->
            c.drawText(ln, left + padX, yy, bodyP)
            yy += 8.2f
        }
        yy += 3f
        wrappedAr.forEach { ln ->
            c.drawText(ln, left + padX, yy, arP)
            yy += 8.6f
        }
        return boxH
    }

    /**
     * A4 DELIVERY PRINT — prominently displays all 6 requested items:
     * Piece count, Customer Name, Phone Number, Balance Amount, QR Code, Barcode
     */
    private fun drawDeliveryA4(
        c: Canvas,
        order: BespokeOrder,
        settings: ShopSettings,
        logo: Bitmap?
    ) {
        c.drawColor(Color.WHITE)
        val m = 40f
        val contentW = A4_WIDTH - m * 2
        val totalPcs = order.items.sumOf { it.spec.quantity }
        val bal = AtelierLogic.orderBalanceDue(order)
        val isPaid = bal <= 0.01

        // Outer printable delivery label card frame
        val frame = RectF(m, m, A4_WIDTH - m, A4_HEIGHT - m)
        c.drawRoundRect(frame, 18f, 18f, strokePaint(NAVY, 3f))

        // Header Bar
        c.drawRoundRect(RectF(m, m, A4_WIDTH - m, m + 98f), 16f, 16f, fillPaint(NAVY))
        c.drawRect(RectF(m, m + 76f, A4_WIDTH - m, m + 98f), fillPaint(NAVY))
        c.drawRect(RectF(m, m + 94f, A4_WIDTH - m, m + 98f), fillPaint(GOLD))

        logo?.let {
            c.drawRoundRect(RectF(m + 18f, m + 18f, m + 76f, m + 76f), 10f, 10f, fillPaint(Color.WHITE))
            c.drawBitmap(it, null, RectF(m + 22f, m + 22f, m + 72f, m + 72f), null)
        }
        val hx = if (logo != null) m + 90f else m + 20f
        c.drawText(settings.name, hx, m + 32f, paint(Color.WHITE, 18.5f, bold = true))
        c.drawText(AtelierLogic.shopNameAr(settings), hx, m + 49f, paint(GOLD, 11f, bold = true))
        c.drawText("DELIVERY PRINT · PICKUP SLIP (A4)", hx, m + 65f, paint(Color.parseColor("#E2E8F0"), 9.5f, bold = true))
        c.drawText("Tel: ${settings.phone}  ·  هاتف: ${AtelierLogic.shopPhoneAr(settings)}", hx, m + 81f, paint(Color.parseColor("#CBD5E1"), 8.8f))

        val invRight = paint(GOLD, 22f, bold = true, mono = true).apply { textAlign = Paint.Align.RIGHT }
        c.drawText(order.invoiceNo, A4_WIDTH - m - 20f, m + 50f, invRight)
        c.drawText("Due: ${order.deliveryDate}", A4_WIDTH - m - 20f, m + 74f, paint(Color.WHITE, 11f, bold = true).apply { textAlign = Paint.Align.RIGHT })

        var y = m + 124f

        // Urgent strip if applicable
        if (order.isUrgent) {
            c.drawRoundRect(RectF(m + 20f, y, A4_WIDTH - m - 20f, y + 34f), 8f, 8f, fillPaint(CRIMSON))
            c.drawText("★  URGENT DELIVERY ORDER  ★", A4_WIDTH / 2f, y + 22f, paint(Color.WHITE, 13f, bold = true).apply { textAlign = Paint.Align.CENTER })
            y += 48f
        }

        // Big 1: CUSTOMER NAME & PHONE
        c.drawRoundRect(RectF(m + 20f, y, A4_WIDTH - m - 20f, y + 116f), 14f, 14f, fillPaint(LIGHT_BG))
        c.drawRoundRect(RectF(m + 20f, y, A4_WIDTH - m - 20f, y + 116f), 14f, 14f, strokePaint(BORDER, 1.5f))
        c.drawText("CUSTOMER NAME  /  الاسم", m + 38f, y + 24f, paint(GOLD_DARK, 10f, bold = true))
        c.drawText(order.customerName.take(30), m + 38f, y + 58f, paint(NAVY, 26f, bold = true))
        c.drawText("PHONE  /  رقم الهاتف", m + 38f, y + 82f, paint(MUTED, 9.5f, bold = true))
        c.drawText(order.customerPhone, m + 38f, y + 104f, paint(NAVY, 19f, bold = true, mono = true))
        y += 136f

        // Big 2-Column Highlight: PIECES COUNT & BALANCE AMOUNT
        val halfW = (contentW - 40f - 16f) / 2f
        val leftCard = RectF(m + 20f, y, m + 20f + halfW, y + 128f)
        c.drawRoundRect(leftCard, 14f, 14f, fillPaint(GOLD_BG))
        c.drawRoundRect(leftCard, 14f, 14f, strokePaint(GOLD, 2.5f))
        c.drawText("PIECES / عدد القطع", leftCard.centerX(), leftCard.top + 28f, paint(GOLD_DARK, 10.5f, bold = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText("$totalPcs", leftCard.centerX(), leftCard.top + 86f, paint(NAVY, 52f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText(if (totalPcs == 1) "GARMENT PIECE" else "GARMENT PIECES", leftCard.centerX(), leftCard.top + 110f, paint(SLATE, 10.5f, bold = true).apply { textAlign = Paint.Align.CENTER })

        val rightCard = RectF(leftCard.right + 16f, y, A4_WIDTH - m - 20f, y + 128f)
        c.drawRoundRect(rightCard, 14f, 14f, fillPaint(if (isPaid) EMERALD_BG else CRIMSON_BG))
        c.drawRoundRect(rightCard, 14f, 14f, strokePaint(if (isPaid) EMERALD else CRIMSON, 2.5f))
        c.drawText("BALANCE AMOUNT / المتبقي", rightCard.centerX(), rightCard.top + 28f, paint(if (isPaid) EMERALD else CRIMSON, 10f, bold = true).apply { textAlign = Paint.Align.CENTER })
        if (isPaid) {
            c.drawText(
                "PAID",
                rightCard.centerX(),
                rightCard.top + 80f,
                paint(EMERALD, 34f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER }
            )
        } else {
            DirhamCanvasDrawer.drawAmount(
                c,
                bal,
                rightCard.centerX(),
                rightCard.top + 80f,
                paint(CRIMSON, 23f, bold = true, mono = true),
                settings.currency,
                alignCenter = true
            )
        }
        run {
            val infoPaint = paint(SLATE, 8.8f)
            val paidAmt = order.advancePaid + order.balancePaid
            val totLbl = "Total: "
            val sepLbl = "  ·  Paid: "
            val totLblW = infoPaint.measureText(totLbl)
            val totAmtW = DirhamCanvasDrawer.measureAmountWidth(order.totalAmount, infoPaint, settings.currency)
            val sepW = infoPaint.measureText(sepLbl)
            val paidAmtW = DirhamCanvasDrawer.measureAmountWidth(paidAmt, infoPaint, settings.currency)
            val rowW = totLblW + totAmtW + sepW + paidAmtW
            var rx = rightCard.centerX() - rowW / 2f
            val ry = rightCard.top + 108f
            c.drawText(totLbl, rx, ry, infoPaint)
            rx += totLblW
            DirhamCanvasDrawer.drawAmount(c, order.totalAmount, rx, ry, infoPaint, settings.currency)
            rx += totAmtW
            c.drawText(sepLbl, rx, ry, infoPaint)
            rx += sepW
            DirhamCanvasDrawer.drawAmount(c, paidAmt, rx, ry, infoPaint, settings.currency)
        }
        y += 148f

        // Piece Summary + Pocket Drawing Strip (only for Saudi, Kuwaiti, Jallabiya, Qatari)
        val pocketItems = order.items.filter { it ->
            AtelierLogic.shouldShowChestPocket(it.spec) ||
                (AtelierLogic.supportsChestPocket(it.spec.style) && it.spec.pocketSketchStrokes.isNotEmpty())
        }
        val showDelPocket = pocketItems.isNotEmpty()
        val delRows = order.items.size.coerceAtLeast(1).coerceAtMost(3)
        val summaryBoxH = if (showDelPocket) (46f + delRows * 38f).coerceAtLeast(104f) else 66f
        c.drawRoundRect(RectF(m + 20f, y, A4_WIDTH - m - 20f, y + summaryBoxH), 10f, 10f, fillPaint(LIGHT_BG))
        c.drawRoundRect(RectF(m + 20f, y, A4_WIDTH - m - 20f, y + summaryBoxH), 10f, 10f, strokePaint(BORDER, 1f))
        c.drawText("ITEMS INCLUDED", m + 34f, y + 18f, paint(MUTED, 8.5f, bold = true))
        val rightEdge = A4_WIDTH - m - 32f
        order.items.take(3).forEachIndexed { idx, it ->
            val sp = it.spec
            val lineY = y + 36f + idx * 36f
            val line = "${idx + 1}. ${sp.style} (${sp.fabricColorName}) × ${sp.quantity} — ${sp.fabric}"
            val hasP = AtelierLogic.shouldShowChestPocket(sp)
            c.drawText(line.take(if (showDelPocket) 44 else 66), m + 34f, lineY, paint(NAVY, 10f, bold = true))
            if (hasP) {
                val pOpt = AtelierConstants.chestPocketOptionForValue(sp.chestPocketModel)
                val pNo = AtelierConstants.chestPocketModelNumber(sp.chestPocketModel)
                c.drawText("Pocket Model $pNo: ${pOpt.label} (${pOpt.labelAr})", m + 34f, lineY + 13f, paint(GOLD_DARK, 8.5f, bold = true))
            }
        }
        if (showDelPocket) {
            val drawPockets = pocketItems.filter { AtelierLogic.shouldShowChestPocket(it.spec) }.take(2)
            drawPockets.forEachIndexed { pIdx, pItem ->
                val pOpt = AtelierConstants.chestPocketOptionForValue(pItem.spec.chestPocketModel)
                val pNo = AtelierConstants.chestPocketModelNumber(pItem.spec.chestPocketModel)
                val boxW = 72f
                val pLeft = rightEdge - boxW - pIdx * (boxW + 10f)
                c.drawRoundRect(RectF(pLeft, y + 10f, pLeft + boxW, y + 86f), 8f, 8f, fillPaint(Color.parseColor("#FAF8F3")))
                c.drawRoundRect(RectF(pLeft, y + 10f, pLeft + boxW, y + 86f), 8f, 8f, strokePaint(GOLD, 1.5f))
                PocketVectorDrawing.drawOnAndroidCanvas(c, pOpt.shape, pLeft + 7f, y + 13f, 58f, 56f, darkBg = false)
                c.drawText("MODEL $pNo", pLeft + boxW / 2f, y + 81f, paint(NAVY, 7.2f, bold = true).apply { textAlign = Paint.Align.CENTER })
            }
            val sketchSpec = pocketItems.firstOrNull { AtelierLogic.supportsChestPocket(it.spec.style) && it.spec.pocketSketchStrokes.isNotEmpty() }?.spec
            if (sketchSpec != null) {
                val sLeft = rightEdge - drawPockets.size * 82f - 88f
                if (sLeft > m + 200f) {
                    PocketVectorDrawing.drawSketchStrokesOnAndroidCanvas(
                        c, sketchSpec.pocketSketchStrokes, isPocketGuide = true,
                        left = sLeft, top = y + 10f, width = 82f, height = 76f
                    )
                }
            }
        }
        y += summaryBoxH + 16f

        // Compact QR Code + Barcode tucked cleanly into bottom-right corner
        val footY = A4_HEIGHT - m - 78f
        c.drawLine(m + 14f, footY - 10f, A4_WIDTH - m - 14f, footY - 10f, strokePaint(BORDER, 0.9f))

        val barCode = order.items.firstOrNull()?.spec?.barcode?.ifBlank { order.invoiceNo } ?: order.invoiceNo
        val cleanBarCode = barCode.filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "K-1001" }
        val barBmp = CodeGenerators.generateBarcode128Bitmap(cleanBarCode, 600, 120, thicknessLevel = 2)
        val barW = 138f
        val barH = 34f
        val barRight = A4_WIDTH - m - 16f
        val barFrame = RectF(barRight - barW, footY + 10f, barRight, footY + 10f + barH)
        c.drawRect(barFrame, fillPaint(Color.WHITE))
        c.drawRect(barFrame, strokePaint(BORDER, 0.7f))
        c.drawBitmap(barBmp, null, RectF(barFrame.left + 5f, barFrame.top + 3f, barFrame.right - 5f, barFrame.bottom - 3f), crispBarcodePaint())
        c.drawText(cleanBarCode, barFrame.centerX(), barFrame.bottom + 10f, paint(NAVY, 8.2f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

        val qrSize = 54f
        val qrLeft = barFrame.left - 10f - qrSize
        val qrBmp = CodeGenerators.generateQrBitmap(buildOrderQrPayload(order, settings), 240)
        c.drawRoundRect(RectF(qrLeft - 2f, footY - 2f, qrLeft + qrSize + 2f, footY + qrSize + 2f), 5f, 5f, fillPaint(Color.WHITE))
        c.drawRoundRect(RectF(qrLeft - 2f, footY - 2f, qrLeft + qrSize + 2f, footY + qrSize + 2f), 5f, 5f, strokePaint(BORDER, 0.7f))
        c.drawBitmap(qrBmp, null, RectF(qrLeft, footY, qrLeft + qrSize, footY + qrSize), null)
        c.drawText("Order QR", qrLeft + qrSize / 2f, footY + qrSize + 9f, paint(MUTED, 6.8f).apply { textAlign = Paint.Align.CENTER })

        // Footer info on left
        c.drawText("Status: ${order.status} · Due: ${order.deliveryDate}", m + 16f, footY + 20f, paint(NAVY, 8.6f, bold = true))
        c.drawText(settings.address.take(58), m + 16f, footY + 32f, paint(MUTED, 7.2f))
        c.drawText(AtelierLogic.shopAddressAr(settings).take(62), m + 16f, footY + 44f, paint(SLATE, 7.2f))
    }

    /**
     * A3 MASTER TAILOR KOT — spacious cutting table workshop sheet (297×420 mm)
     */
    private fun drawKotA3(
        c: Canvas,
        order: BespokeOrder,
        item: BespokeKandooraItemWithMeasurements,
        pieceIndex: Int,
        pieceCount: Int,
        settings: ShopSettings,
        logo: Bitmap?,
        showTailorWages: Boolean = true
    ) {
        val s = item.spec
        val m = item.measurements
        val margin = 40f
        val contentW = A3_WIDTH - margin * 2
        val conv = AtelierLogic.computeCutConversion(s.style, s.measurementSystem, m.length)
        val breadcrumb = AtelierLogic.buildKotBreadcrumb(s)

        c.drawColor(Color.WHITE)

        // Header Band (compact so specs, chart, notes, drawings & footer all fit cleanly on 1 A3 page)
        c.drawRect(RectF(0f, 0f, A3_WIDTH.toFloat(), 106f), fillPaint(NAVY))
        c.drawRect(RectF(0f, 100f, A3_WIDTH.toFloat(), 106f), fillPaint(GOLD))

        logo?.let {
            c.drawRoundRect(RectF(margin, 16f, margin + 68f, 84f), 10f, 10f, fillPaint(Color.WHITE))
            c.drawBitmap(it, null, RectF(margin + 4f, 20f, margin + 64f, 80f), null)
        }
        val hx = if (logo != null) margin + 84f else margin
        c.drawText("TAILOR WORKSHOP KOT · A3", hx, 36f, paint(GOLD, 12f, bold = true))
        c.drawText("${order.invoiceNo}  ·  ${order.customerName}", hx, 66f, paint(Color.WHITE, 24f, bold = true))
        c.drawText("Due: ${order.deliveryDate}  ·  Stage: ${s.itemStatus}  ·  Piece $pieceIndex of $pieceCount", hx, 88f, paint(Color.parseColor("#CBD5E1"), 12f))

        // Piece Qty Badge
        val qtyBadge = RectF(A3_WIDTH - margin - 122f, 22f, A3_WIDTH - margin, 82f)
        c.drawRoundRect(qtyBadge, 12f, 12f, fillPaint(GOLD))
        c.drawText("${s.quantity} PCS", qtyBadge.centerX(), qtyBadge.centerY() + 9f, paint(NAVY, 25f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

        var y = 122f

        // Breadcrumb pill box (e.g. AR · SADA · TH SP or AR · PRESS · TH SADA)
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 50f), 10f, 10f, fillPaint(Color.WHITE))
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 50f), 10f, 10f, strokePaint(NAVY, 2.4f))
        c.drawText(breadcrumb, margin + 20f, y + 33f, paint(NAVY, 22f, bold = true, mono = true))
        c.drawText(if (order.isUrgent) "URGENT" else s.style.uppercase(), A3_WIDTH - margin - 20f, y + 32f, paint(if (order.isUrgent) CRIMSON else GOLD_DARK, 16f, bold = true).apply { textAlign = Paint.Align.RIGHT })
        y += 62f

        // Highlighted Fabric & Tailor Price Card
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 82f), 11f, 11f, fillPaint(Color.parseColor("#FFFBEB")))
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 82f), 11f, 11f, strokePaint(GOLD, 2.2f))
        c.drawRoundRect(RectF(margin + 14f, y + 10f, margin + 128f, y + 28f), 6f, 6f, fillPaint(GOLD))
        c.drawText("FABRIC / CLOTH", margin + 71f, y + 22.5f, paint(NAVY, 9.5f, bold = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText("${s.fabric.ifBlank { "Cloth" }}${if (s.fabricColorName.isNotBlank()) " — ${s.fabricColorName}" else ""}${if (s.fabricColorNumber.isNotBlank()) " (#${s.fabricColorNumber})" else ""}".take(44), margin + 18f, y + 51f, paint(NAVY, 19f, bold = true))
        c.drawText("Meters: ${s.fabricMeters}  ·  Source: ${s.fabricSource}  ·  Inner Cloth: ${s.innerCloth}", margin + 18f, y + 71f, paint(SLATE, 11.5f, bold = true))

        if (showTailorWages) {
            val unitWage = AtelierLogic.calculateTailorPieceRate(item, settings.tailorPricing).total
            val priceBox = RectF(A3_WIDTH - margin - 188f, y + 10f, A3_WIDTH - margin - 14f, y + 72f)
            c.drawRoundRect(priceBox, 9f, 9f, fillPaint(NAVY))
            c.drawText("TAILOR PRICE", priceBox.centerX(), priceBox.top + 17f, paint(GOLD, 9f, bold = true).apply { textAlign = Paint.Align.CENTER })
            val pText = "${settings.currency} ${unitWage.toInt()}/pc"
            c.drawText(pText, priceBox.centerX(), priceBox.top + 38f, paint(Color.WHITE, 16f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })
            if (s.quantity > 1) {
                c.drawText("Total: ${settings.currency} ${(unitWage * s.quantity).toInt()}", priceBox.centerX(), priceBox.top + 54f, paint(Color.parseColor("#6EE7B7"), 10f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })
            }
        }
        y += 94f

        // Cut conversion warning banner if needed
        if (conv.needed) {
            c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 40f), 9f, 9f, fillPaint(CRIMSON_BG))
            c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 40f), 9f, 9f, strokePaint(CRIMSON, 1.5f))
            c.drawText("⚠ CUT CONVERSION: ${conv.summaryText}", margin + 18f, y + 25f, paint(CRIMSON, 13f, bold = true))
            y += 50f
        }

        // Spec Grid (2 columns) — COMPLETELY omit Chest Pocket on Emirati/Arabic or when None!
        val thCodeSpec = AtelierLogic.kotTarbooshaCode(s)
        val tarbooshaDisplay = when {
            thCodeSpec.isNotEmpty() -> "$thCodeSpec${if (s.tarbooshaModelNumber.isNotBlank()) " #${s.tarbooshaModelNumber}" else ""}"
            s.tarbooshaModelNumber.isNotBlank() -> "Model #${s.tarbooshaModelNumber}"
            else -> ""
        }
        val specs = buildList {
            add("Style" to s.style)
            add("Finish" to s.finishStyle)
            add("Size System" to s.measurementSystem)
            add("Fit Profile" to s.fit)
            if (AtelierLogic.getStyleSkillCategory(s.style) == "kuwaiti") {
                add("Collar Model" to s.collarType)
                add("Collar Shape" to s.collarShape)
                add("Sleeve / Cuff" to s.sleeveCuffType)
            }
            add("Opening / Button" to AtelierLogic.kotOpeningCode(s))
            if (AtelierLogic.shouldShowChestPocket(s)) {
                add("Chest Pocket" to "Model ${AtelierConstants.chestPocketModelNumber(s.chestPocketModel)} · ${s.chestPocketModel}")
            }
            if (tarbooshaDisplay.isNotEmpty()) {
                add("Tarboosha" to tarbooshaDisplay)
            }
            add("Stitching" to s.stitchingType)
            add("Pen Pocket" to s.penPocket)
            add("Mobile Pocket" to s.mobilePocket)
            add("Pleat Type" to s.pleatType)
            add("Extras" to listOfNotNull(
                if (s.outStitch) "Out Stitch" else null,
                if (s.handCuff) "Hand Cuff" else null,
                if (s.handKuwaiti) "Hand Kuwaiti" else null,
                if (s.includeKuwaitiTag) "& Kuwaiti" else null
            ).joinToString(" · ").ifBlank { "Standard" })
        }

        val colW = (contentW - 18f) / 2f
        val rowH = 31f
        val rowsCount = (specs.size + 1) / 2
        val specBoxH = 28f + rowsCount * rowH + 10f
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + specBoxH), 10f, 10f, fillPaint(LIGHT_BG))
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + specBoxH), 10f, 10f, strokePaint(BORDER, 1.5f))
        c.drawText("TAILORING SPECIFICATIONS", margin + 18f, y + 20f, paint(GOLD_DARK, 10.5f, bold = true))

        specs.forEachIndexed { idx, (label, value) ->
            val col = idx % 2
            val row = idx / 2
            val sx = margin + 18f + col * (colW + 18f)
            val sy = y + 39f + row * rowH
            c.drawText(label.uppercase(), sx, sy, paint(MUTED, 8.5f, bold = true))
            c.drawText(value.take(36), sx, sy + 15f, paint(NAVY, 12.5f, bold = true))
        }
        y += specBoxH + 16f

        // MASTER TAILOR MEASUREMENT CHART (Exact Shop Format with ¼, ½, ¾ fractions)
        c.drawText("TAILOR MEASUREMENT SHEET (INCHES)", margin, y + 14f, paint(GOLD_DARK, 12f, bold = true))
        y += 22f
        val pdfCutLen = if (conv.needed && conv.cutLength != null) {
            AtelierLogic.formatFractionDouble(conv.cutLength)
        } else {
            AtelierLogic.formatFraction(m.length)
        }
        val isConverted = conv.needed && conv.cutLength != null
        val kotBoxH = 238f
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + kotBoxH), 12f, 12f, fillPaint(Color.WHITE))
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + kotBoxH), 12f, 12f, strokePaint(NAVY, 2.5f))

        // Row 1 (5 columns): LENGTH | SHOULDER | HAND LENGTH | OPEN/RIGHAL | NECK
        val r1H = 96f
        val r1ColW = contentW / 5f
        c.drawLine(margin, y + r1H, A3_WIDTH - margin, y + r1H, strokePaint(BORDER, 1.5f))
        // Highlight Shoulder column softly
        c.drawRect(RectF(margin + r1ColW + 1f, y + 2f, margin + r1ColW * 2f - 1f, y + r1H - 1f), fillPaint(Color.parseColor("#FFFBF0")))
        for (colIdx in 1..4) {
            val lx = margin + colIdx * r1ColW
            c.drawLine(lx, y, lx, y + r1H, strokePaint(BORDER, 1.2f))
        }

        // Col 1: Length
        val c1Cx = margin + r1ColW * 0.5f
        if (isConverted) {
            c.drawRect(RectF(margin + 2f, y + 2f, margin + r1ColW - 1f, y + r1H - 1f), fillPaint(CRIMSON_BG))
        }
        c.drawText(if (isConverted) "CUT LEN (${conv.deltaLabel})" else "LENGTH", c1Cx, y + 21f, paint(if (isConverted) CRIMSON else MUTED, if (isConverted) 8.5f else 10f, bold = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText(pdfCutLen.ifBlank { "—" }, c1Cx, y + (if (isConverted) 65f else 70f), paint(if (isConverted) CRIMSON else NAVY, 32f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })
        if (isConverted) {
            c.drawText("ORIG: ${AtelierLogic.formatFraction(m.length)}\"", c1Cx, y + 86f, paint(SLATE, 9.5f, bold = true).apply { textAlign = Paint.Align.CENTER })
        }

        // Col 2: Shoulder
        val cShCx = margin + r1ColW * 1.5f
        c.drawText("SHOULDER", cShCx, y + 21f, paint(GOLD_DARK, 10f, bold = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText(AtelierLogic.formatFraction(m.shoulder).ifBlank { "—" }, cShCx, y + 70f, paint(NAVY, 32f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

        // Col 3: Hand Length
        val c2Cx = margin + r1ColW * 2.5f
        c.drawText("HAND LENGTH", c2Cx, y + 21f, paint(MUTED, 9.5f, bold = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText(AtelierLogic.formatFraction(m.sleeve).ifBlank { "—" }, c2Cx, y + 70f, paint(NAVY, 32f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

        // Col 4: Open / Righal stacked fraction with crisp horizontal line
        val c3Cx = margin + r1ColW * 3.5f
        c.drawText("OPEN / RIGHAL", c3Cx, y + 18f, paint(MUTED, 8.8f, bold = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText(AtelierLogic.formatFraction(m.cuff).ifBlank { "—" }, c3Cx, y + 48f, paint(NAVY, 22f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })
        c.drawLine(c3Cx - 38f, y + 55f, c3Cx + 38f, y + 55f, strokePaint(NAVY, 2.4f))
        c.drawText(AtelierLogic.formatFraction(m.armhole).ifBlank { "—" }, c3Cx, y + 83f, paint(NAVY, 22f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

        // Col 5: N + Neck
        val c4Cx = margin + r1ColW * 4.5f
        c.drawText("NECK", c4Cx, y + 21f, paint(MUTED, 10f, bold = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText("N ${AtelierLogic.formatFraction(m.neck).ifBlank { "—" }}", c4Cx, y + 70f, paint(NAVY, 28f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

        // Row 2 (3 columns): Body | Hip | Bottom
        val r2Y = y + r1H
        val r2H = 84f
        val r2ColW = contentW / 3f
        c.drawLine(margin, r2Y + r2H, A3_WIDTH - margin, r2Y + r2H, strokePaint(BORDER, 1.5f))
        for (colIdx in 1..2) {
            val lx = margin + colIdx * r2ColW
            c.drawLine(lx, r2Y, lx, r2Y + r2H, strokePaint(BORDER, 1.2f))
        }
        val row2Items = listOf("BODY" to m.chest, "HIP" to m.hip, "BOTTOM" to m.bottomFlare)
        row2Items.forEachIndexed { idx, (lbl, v) ->
            val rcx = margin + r2ColW * (idx + 0.5f)
            c.drawText(lbl, rcx, r2Y + 21f, paint(MUTED, 11f, bold = true).apply { textAlign = Paint.Align.CENTER })
            c.drawText(AtelierLogic.formatFraction(v).ifBlank { "—" }, rcx, r2Y + 64f, paint(NAVY, 35f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })
        }

        // Row 3: Style Code Strip (SADA / PRESS / CHAIN  ·  TH SP / TH SADA)
        val r3Y = r2Y + r2H
        val r3H = kotBoxH - r1H - r2H
        c.drawRoundRect(RectF(margin + 2f, r3Y + 2f, A3_WIDTH - margin - 2f, r3Y + r3H - 2f), 10f, 10f, fillPaint(GOLD_BG))
        c.drawRect(RectF(margin + 2f, r3Y + 2f, A3_WIDTH - margin - 2f, r3Y + 14f), fillPaint(GOLD_BG))
        val codeLine = AtelierLogic.kotStyleCodeParts(s).joinToString("     ·     ")
        c.drawText(codeLine, A3_WIDTH / 2f, r3Y + r3H * 0.66f, paint(NAVY, 24f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

        y += kotBoxH + 8f
        // Compact extra reference line with fractions (Shoulder already in Row 1)
        val extras = listOfNotNull(
            m.neckTotal.takeIf { it.isNotBlank() }?.let { "Neck Total: ${AtelierLogic.formatFraction(it)}" },
            m.seat.takeIf { it.isNotBlank() }?.let { "Seat: ${AtelierLogic.formatFraction(it)}" },
            m.bodyFull.takeIf { it.isNotBlank() }?.let { "Body Full: ${AtelierLogic.formatFraction(it)}" }
        )
        if (extras.isNotEmpty()) {
            c.drawText("EXTRA REF: ${extras.joinToString("  ·  ")}", margin, y + 12f, paint(MUTED, 11f, bold = true))
            y += 20f
        } else {
            y += 6f
        }

        // Highlighted Pocket / Work & Extras / Notes Boxes (always cleanly above footY!)
        val footY = A3_HEIGHT - 122f
        val pocketHighlightTxt = buildList {
            if (AtelierLogic.shouldShowChestPocket(s)) add("Chest: M${AtelierConstants.chestPocketModelNumber(s.chestPocketModel)} ${s.chestPocketModel}")
            if (s.mobilePocket.isNotBlank()) add("Mobile: ${s.mobilePocket}")
            if (s.penPocket.isNotBlank()) add("Pen: ${s.penPocket}")
            if (s.pockets.isNotEmpty()) add("Side/Inner: ${s.pockets.joinToString(", ")}")
        }.joinToString("  ·  ")
        val workHighlightTxt = buildList {
            if (s.outStitch) add("Out Stitch")
            if (s.handCuff) add("Hand Cuff")
            if (s.handKuwaiti) add("Hand Kuwaiti")
            if (s.includeKuwaitiTag) add("& Kuwaiti")
            addAll(s.emiratiWorks)
            addAll(s.workTags)
        }.distinct().joinToString("  ·  ")

        if (pocketHighlightTxt.isNotBlank() && y + 34f <= footY - 18f) {
            c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 32f), 8f, 8f, fillPaint(Color.parseColor("#EEF2FF")))
            c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 32f), 8f, 8f, strokePaint(Color.parseColor("#6366F1"), 1.6f))
            c.drawText("POCKETS: $pocketHighlightTxt".take(92), margin + 14f, y + 20.5f, paint(Color.parseColor("#3730A3"), 11.5f, bold = true))
            y += 38f
        }
        if (workHighlightTxt.isNotBlank() && y + 34f <= footY - 18f) {
            c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 32f), 8f, 8f, fillPaint(Color.parseColor("#FEF3C7")))
            c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 32f), 8f, 8f, strokePaint(Color.parseColor("#D97706"), 1.6f))
            c.drawText("WORK & EXTRAS: $workHighlightTxt".take(92), margin + 14f, y + 20.5f, paint(Color.parseColor("#92400E"), 11.5f, bold = true))
            y += 38f
        }
        if ((s.notes.isNotBlank() || s.tarbooshaNote.isNotBlank()) && y + 48f <= footY - 18f) {
            val nh = if (s.notes.isNotBlank() && s.tarbooshaNote.isNotBlank()) 52f else 32f
            c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + nh), 8f, 8f, fillPaint(GOLD_BG))
            c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + nh), 8f, 8f, strokePaint(GOLD, 1.4f))
            var ny = y + 20f
            if (s.notes.isNotBlank()) {
                c.drawText("NOTE: ${s.notes}".take(96), margin + 14f, ny, paint(NAVY, 11.5f, bold = true))
                ny += 20f
            }
            if (s.tarbooshaNote.isNotBlank()) {
                c.drawText("TARBOOSHA NOTE: ${s.tarbooshaNote}".take(92), margin + 14f, ny, paint(SLATE, 11f, bold = true))
            }
            y += nh + 10f
        }

        // Drawings Band: Selected Chest Pocket Diagram (ONLY for Saudi/Kuwaiti/Jallabiya/Qatari!) + Extra Sketches
        val availDrawH = (footY - 20f - y).coerceAtLeast(0f)
        val showPocketDiagram = AtelierLogic.shouldShowChestPocket(s)
        val showExtraPocketSketch = AtelierLogic.supportsChestPocket(s.style) && s.pocketSketchStrokes.isNotEmpty()
        val activeBoxes = (if (showPocketDiagram) 1 else 0) +
            (if (showExtraPocketSketch) 1 else 0) +
            (if (s.sketchStrokes.isNotEmpty()) 1 else 0)
        if (availDrawH >= 100f && activeBoxes > 0) {
            val cardH = minOf(190f, availDrawH)
            var dx = margin
            val boxCols = activeBoxes.coerceIn(1, 3)
            val boxW = (contentW - 12f * (boxCols - 1)) / boxCols

            if (showPocketDiagram) {
                val pOpt = AtelierConstants.chestPocketOptionForValue(s.chestPocketModel)
                val pNo = AtelierConstants.chestPocketModelNumber(s.chestPocketModel)
                c.drawRoundRect(RectF(dx, y, dx + boxW, y + cardH), 12f, 12f, fillPaint(Color.parseColor("#FAF8F3")))
                c.drawRoundRect(RectF(dx, y, dx + boxW, y + cardH), 12f, 12f, strokePaint(GOLD, 2.2f))
                c.drawText("TAILOR POCKET · MODEL $pNo · جيب الصدر", dx + boxW / 2f, y + 18f, paint(GOLD_DARK, 10.5f, bold = true).apply { textAlign = Paint.Align.CENTER })
                val drawSz = minOf(cardH - 54f, boxW - 36f).coerceAtLeast(64f)
                PocketVectorDrawing.drawOnAndroidCanvas(
                    c, pOpt.shape,
                    dx + (boxW - drawSz) / 2f, y + 24f,
                    drawSz, drawSz,
                    darkBg = false
                )
                c.drawText("Model $pNo · ${pOpt.label}", dx + boxW / 2f, y + cardH - 18f, paint(NAVY, 11.5f, bold = true).apply { textAlign = Paint.Align.CENTER })
                c.drawText(pOpt.labelAr, dx + boxW / 2f, y + cardH - 5f, paint(MUTED, 9.5f).apply { textAlign = Paint.Align.CENTER })
                dx += boxW + 12f
            }

            if (showExtraPocketSketch && dx + boxW <= A3_WIDTH - margin + 2f) {
                c.drawText("EXTRA POCKET SKETCH", dx + boxW / 2f, y + 14f, paint(GOLD_DARK, 9.5f, bold = true).apply { textAlign = Paint.Align.CENTER })
                PocketVectorDrawing.drawSketchStrokesOnAndroidCanvas(
                    c, s.pocketSketchStrokes, isPocketGuide = true,
                    left = dx, top = y + 18f, width = boxW, height = cardH - 32f
                )
                if (s.pocketSketchNote.isNotBlank()) {
                    c.drawText(s.pocketSketchNote.take(28), dx + boxW / 2f, y + cardH - 3f, paint(SLATE, 8.5f).apply { textAlign = Paint.Align.CENTER })
                }
                dx += boxW + 12f
            }

            if (s.sketchStrokes.isNotEmpty() && dx + boxW <= A3_WIDTH - margin + 2f) {
                c.drawText("CUSTOM / COLLAR SKETCH", dx + boxW / 2f, y + 14f, paint(GOLD_DARK, 9.5f, bold = true).apply { textAlign = Paint.Align.CENTER })
                PocketVectorDrawing.drawSketchStrokesOnAndroidCanvas(
                    c, s.sketchStrokes, isPocketGuide = s.sketchGuide == "POCKET_ONLY",
                    left = dx, top = y + 18f, width = boxW, height = cardH - 32f
                )
                if (s.drawingNotes.isNotBlank()) {
                    c.drawText(s.drawingNotes.take(28), dx + boxW / 2f, y + cardH - 3f, paint(SLATE, 8.5f).apply { textAlign = Paint.Align.CENTER })
                }
            }
        }

        // Footer: Tailor on left, PCS corner badge + QR + Barcode on right
        c.drawLine(margin, footY - 10f, A3_WIDTH - margin, footY - 10f, strokePaint(BORDER, 1.2f))

        val codeStr = s.barcode.ifBlank { "${order.invoiceNo}-P$pieceIndex" }.filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "K-1001" }
        val barBmp = CodeGenerators.generateBarcode128Bitmap(codeStr, 640, 120, thicknessLevel = 2)
        val barW = 148f
        val barH = 38f
        val barFrame = RectF(A3_WIDTH - margin - barW, footY + 12f, A3_WIDTH - margin, footY + 12f + barH)
        c.drawRect(barFrame, fillPaint(Color.WHITE))
        c.drawRect(barFrame, strokePaint(BORDER, 0.9f))
        c.drawBitmap(barBmp, null, RectF(barFrame.left + 6f, barFrame.top + 4f, barFrame.right - 6f, barFrame.bottom - 4f), crispBarcodePaint())
        c.drawText(codeStr, barFrame.centerX(), barFrame.bottom + 12f, paint(NAVY, 9.2f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

        val qrSize = 56f
        val qrLeft = barFrame.left - 12f - qrSize
        val qrBmp = CodeGenerators.generateQrBitmap(buildOrderQrPayload(order, settings), 240)
        c.drawRoundRect(RectF(qrLeft - 2f, footY - 1f, qrLeft + qrSize + 2f, footY + qrSize + 3f), 5f, 5f, fillPaint(Color.WHITE))
        c.drawRoundRect(RectF(qrLeft - 2f, footY - 1f, qrLeft + qrSize + 2f, footY + qrSize + 3f), 5f, 5f, strokePaint(BORDER, 0.9f))
        c.drawBitmap(qrBmp, null, RectF(qrLeft, footY + 1f, qrLeft + qrSize, footY + 1f + qrSize), null)
        c.drawText("Order QR", qrLeft + qrSize / 2f, footY + qrSize + 13f, paint(MUTED, 7.8f).apply { textAlign = Paint.Align.CENTER })

        // Bold PCS corner badge next to QR/Barcode
        val pcsBox = RectF(qrLeft - 110f, footY + 4f, qrLeft - 14f, footY + 54f)
        c.drawRoundRect(pcsBox, 9f, 9f, fillPaint(NAVY))
        c.drawRoundRect(pcsBox, 9f, 9f, strokePaint(GOLD, 1.8f))
        c.drawText("PIECES", pcsBox.centerX(), pcsBox.top + 15f, paint(GOLD, 8.2f, bold = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText("${s.quantity.coerceAtLeast(1)} PCS", pcsBox.centerX(), pcsBox.top + 38f, paint(Color.WHITE, 18f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

        // Left side: Assigned Tailor + shop caption
        c.drawText("MASTER TAILOR", margin, footY + 14f, paint(GOLD_DARK, 9.5f, bold = true))
        c.drawText(s.assignedTailor.ifBlank { "Unassigned" }.substringBefore(" ("), margin, footY + 36f, paint(NAVY, 19f, bold = true))
        val kAr = settings.nameAr.ifBlank { "ماي ستايل للملابس الرجالية" }
        c.drawText("Piece $pieceIndex of $pieceCount · A3 KOT · ${settings.name} · $kAr", margin, footY + 56f, paint(MUTED, 9.5f, bold = true))
    }

    private fun drawEmptyKotA3(c: Canvas, order: BespokeOrder, settings: ShopSettings) {
        c.drawColor(Color.WHITE)
        c.drawText("${settings.name} — KOT (${order.invoiceNo})", 48f, 80f, paint(NAVY, 24f, bold = true))
        c.drawText("No garment pieces attached to this order.", 48f, 120f, paint(SLATE, 16f))
    }

    private fun drawCurrencyLine(
        c: Canvas,
        label: String,
        amount: Double,
        left: Float,
        right: Float,
        y: Float,
        bold: Boolean,
        currency: String,
        prefix: String = "",
        size: Float = 10f,
        valueColor: Int = NAVY
    ) {
        c.drawText(label, left, y, paint(if (bold) NAVY else SLATE, size, bold = bold))
        val valPaint = paint(valueColor, size, bold = bold, mono = true)
        DirhamCanvasDrawer.drawAmount(
            canvas = c,
            amount = amount,
            x = right,
            baselineY = y,
            paint = valPaint,
            currency = currency,
            prefix = prefix,
            alignRight = true
        )
    }

    private fun drawAmountLine(
        c: Canvas,
        label: String,
        value: String,
        left: Float,
        right: Float,
        y: Float,
        bold: Boolean,
        size: Float = 10f,
        valueColor: Int = NAVY
    ) {
        c.drawText(label, left, y, paint(if (bold) NAVY else SLATE, size, bold = bold))
        c.drawText(value, right, y, paint(valueColor, size, bold = bold, mono = true).apply { textAlign = Paint.Align.RIGHT })
    }

    private fun paint(color: Int, size: Float, bold: Boolean = false, mono: Boolean = false) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            typeface = when {
                mono && bold -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                mono -> Typeface.MONOSPACE
                bold -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                else -> Typeface.DEFAULT
            }
        }

    private fun fillPaint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    private fun strokePaint(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
    }
}

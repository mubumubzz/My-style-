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

                c.drawText(p.name.take(24), left + 8f, top + 16f, paint(NAVY, 8.5f, bold = true))
                c.drawText("${p.sku} · ${AtelierLogic.formatMoney(p.price, settings.currency)} · Stock: ${p.stock} pcs", left + 8f, top + 28f, paint(GOLD_DARK, 7.6f, bold = true, mono = true))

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
        logoBitmap: Bitmap? = null
    ): PdfDocument {
        val doc = PdfDocument()
        val safeCopies = copies.coerceIn(1, 200)
        val lvl = thicknessLevel.coerceIn(1, 3)
        val code = product.barcode.ifBlank { product.sku }.ifBlank { "629000001" }
        val barBmp = CodeGenerators.generateBarcode128Bitmap(code, 1080, 240, thicknessLevel = lvl)
        val barPaint = crispBarcodePaint()
        val mode = labelMode.uppercase()

        if (mode == "THERMAL_50X30" || mode == "THERMAL_58") {
            val wPt = if (mode == "THERMAL_58") 164 else 142
            val hPt = if (mode == "THERMAL_58") 113 else 85
            val pad = if (mode == "THERMAL_58") 8f else 6f
            val titleSize = if (mode == "THERMAL_58") 8.5f else 7f
            val metaSize = if (mode == "THERMAL_58") 7.8f else 6.3f
            val codeSize = if (mode == "THERMAL_58") 9.5f else 7.8f

            repeat(safeCopies) { i ->
                val page = doc.startPage(PdfDocument.PageInfo.Builder(wPt, hPt, i + 1).create())
                val c = page.canvas
                c.drawColor(Color.WHITE)

                val shopTxt = settings.name.take(if (logoBitmap != null) 20 else 26)
                val shopFont = paint(Color.BLACK, if (mode == "THERMAL_58") 6.8f else 5.4f, bold = true)
                val hasLogo = logoBitmap != null
                if (hasLogo) {
                    val logoSz = if (mode == "THERMAL_58") 13f else 10f
                    val textW = shopFont.measureText(shopTxt)
                    val gap = 3f
                    val startX = (wPt - (logoSz + gap + textW)) / 2f
                    c.drawBitmap(logoBitmap!!, null, RectF(startX, pad - 1f, startX + logoSz, pad - 1f + logoSz), null)
                    shopFont.textAlign = Paint.Align.LEFT
                    c.drawText(shopTxt, startX + logoSz + gap, pad + (if (mode == "THERMAL_58") 8f else 6f), shopFont)
                } else {
                    shopFont.textAlign = Paint.Align.CENTER
                    c.drawText(shopTxt, wPt / 2f, pad + 6f, shopFont)
                }
                val titleY = pad + (if (mode == "THERMAL_58") (if (hasLogo) 20f else 17f) else (if (hasLogo) 15.5f else 14f))
                c.drawText(product.name.take(26), wPt / 2f, titleY, paint(Color.BLACK, titleSize, bold = true).apply { textAlign = Paint.Align.CENTER })

                val metaParts = buildList {
                    if (showPrice) add(AtelierLogic.formatMoney(product.price, settings.currency))
                    if (showStockQty) add("STK: ${product.stock} PCS")
                    if (isEmpty()) add("SKU: ${product.sku}")
                }.joinToString("  ·  ")
                val metaY = pad + (if (mode == "THERMAL_58") (if (hasLogo) 31f else 29f) else (if (hasLogo) 23.5f else 22.5f))
                c.drawText(metaParts, wPt / 2f, metaY, paint(Color.BLACK, metaSize, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

                val barTop = pad + (if (mode == "THERMAL_58") (if (hasLogo) 36f else 34f) else (if (hasLogo) 27f else 26f))
                val barBottom = hPt - pad - (if (mode == "THERMAL_58") 14f else 11f)
                c.drawBitmap(barBmp, null, RectF(pad, barTop, wPt - pad, barBottom), barPaint)

                c.drawText(code, wPt / 2f, hPt - pad - 2f, paint(Color.BLACK, codeSize, bold = true, mono = true).apply {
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
                    c.drawText(product.name.take(24), left + cellW / 2f, top + (if (hasLogo) 28f else 26f), paint(Color.BLACK, 8.8f, bold = true).apply { textAlign = Paint.Align.CENTER })

                    val meta = buildList {
                        if (showPrice) add(AtelierLogic.formatMoney(product.price, settings.currency))
                        if (showStockQty) add("STK: ${product.stock} PCS")
                        if (isEmpty()) add(product.sku)
                    }.joinToString("  ·  ")
                    c.drawText(meta, left + cellW / 2f, top + (if (hasLogo) 40f else 39f), paint(Color.BLACK, 8f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

                    c.drawBitmap(barBmp, null, RectF(left + 6f, top + (if (hasLogo) 46f else 45f), left + cellW - 6f, top + 101f), barPaint)
                    c.drawText(code, left + cellW / 2f, top + 114f, paint(Color.BLACK, 10f, bold = true, mono = true).apply {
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
                pdf = buildStockBarcodeLabelsPdf(product, settings, mode, thicknessLevel, copies, showStockQty, showPrice, logoBmp)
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
                    val d = pdf ?: buildStockBarcodeLabelsPdf(product, settings, mode, thicknessLevel, copies, showStockQty, showPrice, logoBmp)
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

    fun sharePosReceiptPdf(
        context: Context,
        sale: RetailSale,
        settings: ShopSettings
    ): Boolean {
        return try {
            val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val safeBill = sale.billNo.replace(Regex("[^A-Za-z0-9_-]"), "")
            val file = File(dir, "${safeBill}_POS_A4.pdf")
            val doc = buildPosReceiptPdf(context, sale, settings)
            FileOutputStream(file).use { out -> doc.writeTo(out) }
            doc.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${settings.name} · ${sale.billNo} (POS Tax Invoice A4)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share / Save POS Invoice PDF (A4)"))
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

    fun printClientQrCard(context: Context, client: CustomerSummary, settings: ShopSettings) {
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
                val card = RectF(64f, 64f, A4_WIDTH - 64f, 520f)
                c.drawRoundRect(card, 18f, 18f, fillPaint(Color.parseColor("#FAF8F3")))
                c.drawRoundRect(card, 18f, 18f, strokePaint(GOLD, 2.5f))
                c.drawRoundRect(RectF(64f, 64f, A4_WIDTH - 64f, 146f), 18f, 18f, fillPaint(NAVY))
                c.drawRect(64f, 120f, A4_WIDTH - 64f, 146f, fillPaint(NAVY))
                if (logo != null) {
                    c.drawRoundRect(RectF(86f, 80f, 134f, 128f), 10f, 10f, fillPaint(Color.WHITE))
                    c.drawBitmap(logo, null, RectF(90f, 84f, 130f, 124f), null)
                }
                c.drawText(settings.name, if (logo != null) 148f else 88f, 106f, paint(Color.WHITE, 18f, bold = true))
                c.drawText("CUSTOMER QR PASS · بطاقة العميل", if (logo != null) 148f else 88f, 126f, paint(Color.parseColor("#E7CFA0"), 10f, bold = true))

                c.drawText(client.name, cx, 182f, paint(NAVY, 22f, bold = true).apply { textAlign = Paint.Align.CENTER })
                c.drawText(client.phone, cx, 206f, paint(SLATE, 13f, mono = true).apply { textAlign = Paint.Align.CENTER })
                c.drawText("${client.vipTier.uppercase()} · ${client.ordersCount} ORDERS", cx, 228f, paint(GOLD_DARK, 10.5f, bold = true).apply { textAlign = Paint.Align.CENTER })

                val qrBmp = CodeGenerators.generateQrBitmap(buildClientQrPayload(client, settings), 420)
                val qrRect = RectF(cx - 88f, 244f, cx + 88f, 420f)
                c.drawRoundRect(RectF(qrRect.left - 8f, qrRect.top - 8f, qrRect.right + 8f, qrRect.bottom + 8f), 12f, 12f, fillPaint(Color.WHITE))
                c.drawRoundRect(RectF(qrRect.left - 8f, qrRect.top - 8f, qrRect.right + 8f, qrRect.bottom + 8f), 12f, 12f, strokePaint(BORDER, 1.5f))
                c.drawBitmap(qrBmp, null, qrRect, null)

                val barCode = (client.lastOrder?.invoiceNo ?: client.phone).filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "CLIENT" }
                val barBmp = CodeGenerators.generateBarcode128Bitmap(barCode, 960, 220, thicknessLevel = 2)
                c.drawBitmap(barBmp, null, RectF(cx - 125f, 434f, cx + 125f, 484f), crispBarcodePaint())
                c.drawText(barCode, cx, 502f, paint(NAVY, 11f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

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
        c.drawText(settings.name, textX, 46f, paint(Color.WHITE, 20f, bold = true))
        if (settings.nameAr.isNotBlank()) {
            c.drawText(settings.nameAr, textX, 64f, paint(GOLD, 11f))
        }
        c.drawText("TRN: ${settings.trn}  ·  Tel: ${settings.phone}", textX, 82f, paint(Color.parseColor("#CBD5E1"), 9.5f))
        c.drawText(settings.address.take(78), textX, 96f, paint(Color.parseColor("#94A3B8"), 8f))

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
            val showInvPocket = AtelierLogic.getStyleSkillCategory(s.style) == "kuwaiti" ||
                (s.chestPocketModel.isNotBlank() && !s.chestPocketModel.equals("None", ignoreCase = true))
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

        // Signature lines
        val sigY = A4_HEIGHT - 172f
        c.drawLine(m, sigY, m + 168f, sigY, strokePaint(BORDER, 1f))
        c.drawText("Customer Signature", m, sigY + 13f, paint(MUTED, 8.2f, bold = true))
        c.drawLine(A4_WIDTH - m - 168f, sigY, A4_WIDTH - m, sigY, strokePaint(BORDER, 1f))
        c.drawText("Authorized Signatory", A4_WIDTH - m - 168f, sigY + 13f, paint(MUTED, 8.2f, bold = true))

        // Bottom QR + Barcode verification band
        val footY = A4_HEIGHT - 140f
        c.drawLine(m, footY - 12f, A4_WIDTH - m, footY - 12f, strokePaint(BORDER, 1f))

        val qrBmp = CodeGenerators.generateQrBitmap(buildOrderQrPayload(order, settings), 280)
        c.drawRoundRect(RectF(m - 2f, footY - 2f, m + 94f, footY + 94f), 6f, 6f, fillPaint(Color.WHITE))
        c.drawRoundRect(RectF(m - 2f, footY - 2f, m + 94f, footY + 94f), 6f, 6f, strokePaint(BORDER, 0.8f))
        c.drawBitmap(qrBmp, null, RectF(m, footY, m + 92f, footY + 92f), null)
        c.drawText("Scan QR for Order Details", m, footY + 106f, paint(MUTED, 8f))

        val barCode = order.invoiceNo.filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "K-1001" }
        val barBmp = CodeGenerators.generateBarcode128Bitmap(barCode, 960, 220, thicknessLevel = 2)
        val barFrame = RectF(A4_WIDTH - m - 238f, footY + 8f, A4_WIDTH - m, footY + 78f)
        c.drawRect(barFrame, fillPaint(Color.WHITE))
        c.drawRect(barFrame, strokePaint(BORDER, 0.8f))
        c.drawBitmap(barBmp, null, RectF(barFrame.left + 8f, barFrame.top + 6f, barFrame.right - 8f, barFrame.bottom - 6f), crispBarcodePaint())
        c.drawText(order.invoiceNo, barFrame.centerX(), footY + 92f, paint(NAVY, 11f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText("Thank you for choosing ${settings.name}", A4_WIDTH / 2f, A4_HEIGHT - 18f, paint(MUTED, 8.5f).apply { textAlign = Paint.Align.CENTER })
    }

    private fun drawPosInvoiceA4(
        c: Canvas,
        sale: RetailSale,
        settings: ShopSettings,
        logo: Bitmap?
    ) {
        c.drawColor(Color.WHITE)
        val m = 36f
        val contentW = A4_WIDTH - m * 2
        val totalQty = sale.items.sumOf { it.qty }
        val isClosed = sale.status.equals("Cancelled", true) || sale.status.equals("Refunded", true)
        val taxableNet = (sale.totalAmount - sale.vatAmount).coerceAtLeast(0.0)

        // Header Band
        c.drawRect(RectF(0f, 0f, A4_WIDTH.toFloat(), 116f), fillPaint(NAVY))
        c.drawRect(RectF(0f, 112f, A4_WIDTH.toFloat(), 116f), fillPaint(GOLD))

        logo?.let {
            c.drawRoundRect(RectF(m, 22f, m + 64f, 86f), 10f, 10f, fillPaint(Color.WHITE))
            c.drawBitmap(it, null, RectF(m + 4f, 26f, m + 60f, 82f), null)
        }
        val textX = if (logo != null) m + 78f else m
        c.drawText(settings.name, textX, 46f, paint(Color.WHITE, 20f, bold = true))
        if (settings.nameAr.isNotBlank()) {
            c.drawText(settings.nameAr, textX, 64f, paint(GOLD, 11f))
        }
        c.drawText("TRN: ${settings.trn}  ·  Tel: ${settings.phone}", textX, 82f, paint(Color.parseColor("#CBD5E1"), 9.5f))
        c.drawText(settings.address.take(78), textX, 96f, paint(Color.parseColor("#94A3B8"), 8f))

        c.drawText("TAX INVOICE · POS (A4)", A4_WIDTH - m, 42f, paint(GOLD, 11f, bold = true).apply { textAlign = Paint.Align.RIGHT })
        c.drawText(sale.billNo, A4_WIDTH - m, 68f, paint(Color.WHITE, 20f, bold = true, mono = true).apply { textAlign = Paint.Align.RIGHT })
        c.drawText("Date: ${sale.dateIso.take(10)}", A4_WIDTH - m, 84f, paint(Color.parseColor("#CBD5E1"), 9f).apply { textAlign = Paint.Align.RIGHT })
        c.drawText("Status: ${sale.status.ifBlank { "Paid" }}", A4_WIDTH - m, 98f, paint(if (isClosed) Color.parseColor("#FCA5A5") else Color.parseColor("#86EFAC"), 9f, bold = true).apply { textAlign = Paint.Align.RIGHT })

        // Bill To / Invoice Details
        var y = 136f
        c.drawRoundRect(RectF(m, y, m + contentW, y + 66f), 10f, 10f, fillPaint(LIGHT_BG))
        c.drawRoundRect(RectF(m, y, m + contentW, y + 66f), 10f, 10f, strokePaint(BORDER, 1f))
        c.drawText("BILL TO", m + 14f, y + 18f, paint(GOLD_DARK, 8.5f, bold = true))
        c.drawText(sale.customerName.ifBlank { "Walk-in Client" }, m + 14f, y + 36f, paint(NAVY, 14f, bold = true))
        c.drawText(if (sale.customerPhone.isNotBlank()) "Mobile: ${sale.customerPhone}" else "Retail Counter Sale", m + 14f, y + 52f, paint(SLATE, 9.5f, mono = sale.customerPhone.isNotBlank()))

        val rX = A4_WIDTH - m - 14f
        c.drawText("PAYMENT & ITEMS", rX, y + 18f, paint(MUTED, 8.5f, bold = true).apply { textAlign = Paint.Align.RIGHT })
        c.drawText("$totalQty ITEM${if (totalQty == 1) "" else "S"} · ${sale.paymentMode}", rX, y + 36f, paint(NAVY, 11.5f, bold = true).apply { textAlign = Paint.Align.RIGHT })
        c.drawText("Cashier: ${sale.staffName.ifBlank { "Staff" }}", rX, y + 52f, paint(SLATE, 9.5f).apply { textAlign = Paint.Align.RIGHT })

        // Items Table
        y += 86f
        c.drawRoundRect(RectF(m, y, m + contentW, y + 26f), 6f, 6f, fillPaint(NAVY))
        c.drawText("#", m + 10f, y + 17f, paint(Color.WHITE, 9f, bold = true))
        c.drawText("ITEM DESCRIPTION", m + 32f, y + 17f, paint(Color.WHITE, 9f, bold = true))
        c.drawText("SKU", m + 276f, y + 17f, paint(Color.WHITE, 9f, bold = true))
        c.drawText("QTY", m + 346f, y + 17f, paint(Color.WHITE, 9f, bold = true))
        c.drawText("UNIT", m + 390f, y + 17f, paint(Color.WHITE, 9f, bold = true))
        c.drawText("AMOUNT", A4_WIDTH - m - 10f, y + 17f, paint(Color.WHITE, 9f, bold = true).apply { textAlign = Paint.Align.RIGHT })
        y += 32f

        sale.items.forEachIndexed { idx, line ->
            val lineTotal = line.price * line.qty
            if (idx % 2 == 1) {
                c.drawRect(RectF(m, y - 4f, m + contentW, y + 26f), fillPaint(LIGHT_BG))
            }
            c.drawText("${idx + 1}", m + 10f, y + 14f, paint(NAVY, 9.5f, bold = true, mono = true))
            c.drawText(line.name.take(38), m + 32f, y + 14f, paint(NAVY, 10f, bold = true))
            c.drawText(line.sku.take(12), m + 276f, y + 14f, paint(MUTED, 8.5f, mono = true))
            c.drawText("${line.qty}", m + 350f, y + 14f, paint(NAVY, 9.5f, bold = true, mono = true))
            DirhamCanvasDrawer.drawAmount(c, line.price, m + 390f, y + 14f, paint(SLATE, 9f, mono = true), settings.currency)
            DirhamCanvasDrawer.drawAmount(c, lineTotal, A4_WIDTH - m - 10f, y + 14f, paint(NAVY, 9.8f, bold = true, mono = true), settings.currency, alignRight = true)
            y += 30f
            c.drawLine(m, y - 2f, m + contentW, y - 2f, strokePaint(BORDER, 0.7f))
        }

        // Totals Summary Box
        y += 20f
        val totX = A4_WIDTH - m - 246f
        val totW = 246f
        val hasDisc = sale.discountAmount > 0.0
        val hasCashDetail = sale.paymentMode.equals("Cash", true) && sale.cashTendered > 0.0
        val boxH = 112f + (if (hasDisc) 18f else 0f) + (if (hasCashDetail) 34f else 0f)
        c.drawRoundRect(RectF(totX, y, totX + totW, y + boxH), 10f, 10f, fillPaint(GOLD_BG))
        c.drawRoundRect(RectF(totX, y, totX + totW, y + boxH), 10f, 10f, strokePaint(GOLD, 1f))

        var ty = y + 22f
        drawCurrencyLine(c, "Subtotal", sale.subtotal, totX + 12f, totX + totW - 12f, ty, false, settings.currency)
        ty += 18f
        if (hasDisc) {
            val dTag = AtelierLogic.formatDiscountTag(sale.discountType, sale.discountValue)
            drawCurrencyLine(c, "Discount${if (dTag.isNotEmpty()) " ($dTag)" else ""}", sale.discountAmount, totX + 12f, totX + totW - 12f, ty, false, settings.currency, prefix = "-", valueColor = EMERALD)
            ty += 18f
        }
        drawCurrencyLine(c, "Taxable Net (Excl. VAT)", taxableNet, totX + 12f, totX + totW - 12f, ty, false, settings.currency)
        ty += 18f
        drawCurrencyLine(c, "VAT Included (5%)", sale.vatAmount, totX + 12f, totX + totW - 12f, ty, false, settings.currency)
        ty += 18f
        c.drawLine(totX + 12f, ty - 7f, totX + totW - 12f, ty - 7f, strokePaint(GOLD, 1f))
        drawCurrencyLine(c, if (isClosed) sale.status.uppercase() else "TOTAL PAID", sale.totalAmount, totX + 12f, totX + totW - 12f, ty + 7f, true, settings.currency, size = 12f, valueColor = if (isClosed) CRIMSON else NAVY)
        if (hasCashDetail) {
            ty += 24f
            drawCurrencyLine(c, "Cash Tendered", sale.cashTendered, totX + 12f, totX + totW - 12f, ty, false, settings.currency, size = 9.2f)
            ty += 16f
            drawCurrencyLine(c, "Change Due", sale.changeDue, totX + 12f, totX + totW - 12f, ty, true, settings.currency, size = 9.5f, valueColor = EMERALD)
        }

        if (isClosed && !sale.refundReason.isNullOrBlank()) {
            c.drawText("REASON: ${sale.refundReason.take(56)}", m, y + 20f, paint(CRIMSON, 9.5f, bold = true))
        }
        c.drawText("Payment Mode: ${sale.paymentMode}", m, y + boxH - 10f, paint(MUTED, 9f))

        // Signatures
        val sigY = A4_HEIGHT - 172f
        c.drawLine(m, sigY, m + 168f, sigY, strokePaint(BORDER, 1f))
        c.drawText("Customer Signature", m, sigY + 13f, paint(MUTED, 8.2f, bold = true))
        c.drawLine(A4_WIDTH - m - 168f, sigY, A4_WIDTH - m, sigY, strokePaint(BORDER, 1f))
        c.drawText("Authorized Signatory", A4_WIDTH - m - 168f, sigY + 13f, paint(MUTED, 8.2f, bold = true))

        // QR & Barcode Footer
        val footY = A4_HEIGHT - 140f
        c.drawLine(m, footY - 12f, A4_WIDTH - m, footY - 12f, strokePaint(BORDER, 1f))

        val qrBmp = CodeGenerators.generateQrBitmap(buildPosQrPayload(sale, settings), 280)
        c.drawRoundRect(RectF(m - 2f, footY - 2f, m + 94f, footY + 94f), 6f, 6f, fillPaint(Color.WHITE))
        c.drawRoundRect(RectF(m - 2f, footY - 2f, m + 94f, footY + 94f), 6f, 6f, strokePaint(BORDER, 0.8f))
        c.drawBitmap(qrBmp, null, RectF(m, footY, m + 92f, footY + 92f), null)
        c.drawText("Scan QR for Bill Details", m, footY + 106f, paint(MUTED, 8f))

        val barCode = sale.billNo.filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "R-501" }
        val barBmp = CodeGenerators.generateBarcode128Bitmap(barCode, 620, 150)
        val barFrame = RectF(A4_WIDTH - m - 238f, footY + 8f, A4_WIDTH - m, footY + 78f)
        c.drawRect(barFrame, fillPaint(Color.WHITE))
        c.drawRect(barFrame, strokePaint(BORDER, 0.8f))
        c.drawBitmap(barBmp, null, RectF(barFrame.left + 8f, barFrame.top + 6f, barFrame.right - 8f, barFrame.bottom - 6f), null)
        c.drawText(sale.billNo, barFrame.centerX(), footY + 92f, paint(NAVY, 11f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText("Thank you for shopping at ${settings.name}", A4_WIDTH / 2f, A4_HEIGHT - 18f, paint(MUTED, 8.5f).apply { textAlign = Paint.Align.CENTER })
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
        c.drawText(settings.name, hx, m + 42f, paint(Color.WHITE, 20f, bold = true))
        c.drawText("DELIVERY PRINT · PICKUP SLIP (A4)", hx, m + 64f, paint(GOLD, 12f, bold = true))
        c.drawText("Tel: ${settings.phone}", hx, m + 82f, paint(Color.parseColor("#CBD5E1"), 10f))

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
        c.drawText("CUSTOMER NAME  /  പേര്", m + 38f, y + 24f, paint(GOLD_DARK, 10f, bold = true))
        c.drawText(order.customerName.take(30), m + 38f, y + 58f, paint(NAVY, 26f, bold = true))
        c.drawText("PHONE  /  ഫോൺ നമ്പർ", m + 38f, y + 82f, paint(MUTED, 9.5f, bold = true))
        c.drawText(order.customerPhone, m + 38f, y + 104f, paint(NAVY, 19f, bold = true, mono = true))
        y += 136f

        // Big 2-Column Highlight: PIECES COUNT & BALANCE AMOUNT
        val halfW = (contentW - 40f - 16f) / 2f
        val leftCard = RectF(m + 20f, y, m + 20f + halfW, y + 128f)
        c.drawRoundRect(leftCard, 14f, 14f, fillPaint(GOLD_BG))
        c.drawRoundRect(leftCard, 14f, 14f, strokePaint(GOLD, 2.5f))
        c.drawText("PIECES / എത്ര പീസ്", leftCard.centerX(), leftCard.top + 28f, paint(GOLD_DARK, 10.5f, bold = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText("$totalPcs", leftCard.centerX(), leftCard.top + 86f, paint(NAVY, 52f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText(if (totalPcs == 1) "GARMENT PIECE" else "GARMENT PIECES", leftCard.centerX(), leftCard.top + 110f, paint(SLATE, 10.5f, bold = true).apply { textAlign = Paint.Align.CENTER })

        val rightCard = RectF(leftCard.right + 16f, y, A4_WIDTH - m - 20f, y + 128f)
        c.drawRoundRect(rightCard, 14f, 14f, fillPaint(if (isPaid) EMERALD_BG else CRIMSON_BG))
        c.drawRoundRect(rightCard, 14f, 14f, strokePaint(if (isPaid) EMERALD else CRIMSON, 2.5f))
        c.drawText("BALANCE AMOUNT / ബാലൻസ്", rightCard.centerX(), rightCard.top + 28f, paint(if (isPaid) EMERALD else CRIMSON, 10f, bold = true).apply { textAlign = Paint.Align.CENTER })
        if (isPaid) {
            c.drawText(
                "PAID",
                rightCard.centerX(),
                rightCard.top + 80f,
                paint(EMERALD, 34f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER }
            )
        } else {
            val balPaint = paint(CRIMSON, 23f, bold = true, mono = true)
            val numStr = String.format(java.util.Locale.US, "%,.2f", bal)
            val symSz = maxOf(10f, balPaint.textSize * 0.92f)
            val gap = maxOf(2f, balPaint.textSize * 0.16f)
            val isAed = settings.currency.isBlank() || settings.currency.equals("AED", ignoreCase = true)
            val totalW = (if (isAed) symSz + gap else balPaint.measureText("${settings.currency} ")) + balPaint.measureText(numStr)
            DirhamCanvasDrawer.drawAmount(
                c,
                bal,
                rightCard.centerX() - totalW / 2f,
                rightCard.top + 80f,
                balPaint,
                settings.currency
            )
        }
        c.drawText(
            "Total: ${AtelierLogic.formatMoney(order.totalAmount, settings.currency)}  ·  Paid: ${AtelierLogic.formatMoney(order.advancePaid + order.balancePaid, settings.currency)}",
            rightCard.centerX(),
            rightCard.top + 108f,
            paint(SLATE, 8.8f).apply { textAlign = Paint.Align.CENTER }
        )
        y += 148f

        // Piece Summary + Pocket Drawing Strip (covers ALL items, not just the first)
        val pocketItems = order.items.filter { it ->
            AtelierLogic.getStyleSkillCategory(it.spec.style) == "kuwaiti" ||
                (it.spec.chestPocketModel.isNotBlank() && !it.spec.chestPocketModel.equals("None", ignoreCase = true)) ||
                it.spec.pocketSketchStrokes.isNotEmpty()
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
            val hasP = AtelierLogic.getStyleSkillCategory(sp.style) == "kuwaiti" ||
                (sp.chestPocketModel.isNotBlank() && !sp.chestPocketModel.equals("None", ignoreCase = true)) ||
                sp.pocketSketchStrokes.isNotEmpty()
            c.drawText(line.take(if (showDelPocket) 44 else 66), m + 34f, lineY, paint(NAVY, 10f, bold = true))
            if (hasP) {
                val pOpt = AtelierConstants.chestPocketOptionForValue(sp.chestPocketModel)
                val pNo = AtelierConstants.chestPocketModelNumber(sp.chestPocketModel)
                c.drawText("Pocket Model $pNo: ${pOpt.label} (${pOpt.labelAr})", m + 34f, lineY + 13f, paint(GOLD_DARK, 8.5f, bold = true))
            }
        }
        if (showDelPocket) {
            val drawPockets = pocketItems.take(2)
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
            val sketchSpec = pocketItems.firstOrNull { it.spec.pocketSketchStrokes.isNotEmpty() }?.spec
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

        // Big QR Code + Code-128 Barcode Block
        val qrSize = 144f
        val qrBmp = CodeGenerators.generateQrBitmap(buildOrderQrPayload(order, settings), 420)
        val qrBox = RectF(A4_WIDTH / 2f - qrSize / 2f - 10f, y, A4_WIDTH / 2f + qrSize / 2f + 10f, y + qrSize + 20f)
        c.drawRoundRect(qrBox, 12f, 12f, strokePaint(BORDER, 1.5f))
        c.drawBitmap(qrBmp, null, RectF(qrBox.left + 10f, qrBox.top + 10f, qrBox.right - 10f, qrBox.bottom - 10f), null)
        c.drawText("SCAN QR CODE (ORDER & BALANCE)", A4_WIDTH / 2f, qrBox.bottom + 16f, paint(MUTED, 9.5f, bold = true).apply { textAlign = Paint.Align.CENTER })
        y = qrBox.bottom + 30f

        val barCode = order.items.firstOrNull()?.spec?.barcode?.ifBlank { order.invoiceNo } ?: order.invoiceNo
        val cleanBarCode = barCode.filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "K-1001" }
        val barBmp = CodeGenerators.generateBarcode128Bitmap(cleanBarCode, 960, 220, thicknessLevel = 2)
        val barRect = RectF(m + 44f, y, A4_WIDTH - m - 44f, y + 68f)
        c.drawBitmap(barBmp, null, barRect, crispBarcodePaint())
        c.drawText(cleanBarCode, A4_WIDTH / 2f, barRect.bottom + 18f, paint(NAVY, 14f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

        // Footer
        c.drawText("Status: ${order.status}  ·  ${settings.address.take(64)}", A4_WIDTH / 2f, A4_HEIGHT - m - 18f, paint(MUTED, 8.5f).apply { textAlign = Paint.Align.CENTER })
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

        // Header Band
        c.drawRect(RectF(0f, 0f, A3_WIDTH.toFloat(), 132f), fillPaint(NAVY))
        c.drawRect(RectF(0f, 126f, A3_WIDTH.toFloat(), 132f), fillPaint(GOLD))

        logo?.let {
            c.drawRoundRect(RectF(margin, 24f, margin + 76f, 100f), 12f, 12f, fillPaint(Color.WHITE))
            c.drawBitmap(it, null, RectF(margin + 4f, 28f, margin + 72f, 96f), null)
        }
        val hx = if (logo != null) margin + 94f else margin
        c.drawText("TAILOR WORKSHOP KOT · A3", hx, 46f, paint(GOLD, 13f, bold = true))
        c.drawText("${order.invoiceNo}  ·  ${order.customerName}", hx, 80f, paint(Color.WHITE, 26f, bold = true))
        c.drawText("Due: ${order.deliveryDate}  ·  Stage: ${s.itemStatus}  ·  Piece $pieceIndex of $pieceCount", hx, 106f, paint(Color.parseColor("#CBD5E1"), 13f))

        // Huge Piece Qty Badge
        val qtyBadge = RectF(A3_WIDTH - margin - 130f, 30f, A3_WIDTH - margin, 98f)
        c.drawRoundRect(qtyBadge, 14f, 14f, fillPaint(GOLD))
        c.drawText("${s.quantity} PCS", qtyBadge.centerX(), qtyBadge.centerY() + 10f, paint(NAVY, 28f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

        var y = 156f

        // Breadcrumb pill box
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 62f), 12f, 12f, fillPaint(Color.WHITE))
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 62f), 12f, 12f, strokePaint(NAVY, 2.5f))
        c.drawText(breadcrumb, margin + 22f, y + 40f, paint(NAVY, 24f, bold = true, mono = true))
        c.drawText(if (order.isUrgent) "URGENT" else s.style.uppercase(), A3_WIDTH - margin - 22f, y + 40f, paint(if (order.isUrgent) CRIMSON else GOLD_DARK, 18f, bold = true).apply { textAlign = Paint.Align.RIGHT })
        y += 84f

        // Fabric & Assigned Tailor Card
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 96f), 12f, 12f, fillPaint(GOLD_BG))
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 96f), 12f, 12f, strokePaint(GOLD, 1.5f))
        c.drawText("FABRIC & COLOR", margin + 20f, y + 24f, paint(GOLD_DARK, 11f, bold = true))
        c.drawText("${s.fabric} — ${s.fabricColorName} (#${s.fabricColorNumber})", margin + 20f, y + 54f, paint(NAVY, 20f, bold = true))
        c.drawText("Meters: ${s.fabricMeters}  ·  Source: ${s.fabricSource}  ·  Inner Cloth: ${s.innerCloth}", margin + 20f, y + 78f, paint(SLATE, 13f))

        c.drawText("MASTER TAILOR", A3_WIDTH - margin - 20f, y + 24f, paint(GOLD_DARK, 11f, bold = true).apply { textAlign = Paint.Align.RIGHT })
        c.drawText(s.assignedTailor.ifBlank { "Unassigned" }.substringBefore(" ("), A3_WIDTH - margin - 20f, y + 54f, paint(NAVY, 20f, bold = true).apply { textAlign = Paint.Align.RIGHT })
        if (showTailorWages) {
            c.drawText("Rate: ${settings.currency} ${"%.0f".format(s.tailorPieceRate)}/pc", A3_WIDTH - margin - 20f, y + 78f, paint(SLATE, 13f).apply { textAlign = Paint.Align.RIGHT })
        }
        y += 116f

        // Cut conversion warning banner if needed
        if (conv.needed) {
            c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 48f), 10f, 10f, fillPaint(CRIMSON_BG))
            c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 48f), 10f, 10f, strokePaint(CRIMSON, 1.5f))
            c.drawText("⚠ CUT CONVERSION: ${conv.summaryText}", margin + 20f, y + 30f, paint(CRIMSON, 14f, bold = true))
            y += 66f
        }

        // Spec Grid (2 columns)
        val specs = listOf(
            "Style" to s.style,
            "Finish" to s.finishStyle,
            "Size System" to s.measurementSystem,
            "Fit Profile" to s.fit,
            "Collar Model" to s.collarType,
            "Collar Shape" to s.collarShape,
            "Placket / Button" to s.placketType,
            "Button Type" to s.emiratiButtonType,
            "Chest Pocket" to "Model ${AtelierConstants.chestPocketModelNumber(s.chestPocketModel)} · ${s.chestPocketModel}",
            "Sleeve / Cuff" to s.sleeveCuffType,
            "Tarboosha" to "${s.tarbooshaType} ${s.tarbooshaModelNumber}".trim(),
            "Stitching" to s.stitchingType,
            "Pen Pocket" to s.penPocket,
            "Mobile Pocket" to s.mobilePocket,
            "Pleat Type" to s.pleatType,
            "Extras" to listOfNotNull(
                if (s.outStitch) "Out Stitch" else null,
                if (s.handCuff) "Hand Cuff" else null,
                if (s.handKuwaiti) "Hand Kuwaiti" else null,
                if (s.includeKuwaitiTag) "& Kuwaiti" else null
            ).joinToString(" · ").ifBlank { "Standard" }
        )

        val colW = (contentW - 18f) / 2f
        val rowH = 38f
        val rowsCount = (specs.size + 1) / 2
        val specBoxH = 34f + rowsCount * rowH + 14f
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + specBoxH), 12f, 12f, fillPaint(LIGHT_BG))
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + specBoxH), 12f, 12f, strokePaint(BORDER, 1.5f))
        c.drawText("TAILORING SPECIFICATIONS", margin + 20f, y + 24f, paint(GOLD_DARK, 12f, bold = true))

        specs.forEachIndexed { idx, (label, value) ->
            val col = idx % 2
            val row = idx / 2
            val sx = margin + 20f + col * (colW + 18f)
            val sy = y + 48f + row * rowH
            c.drawText(label.uppercase(), sx, sy, paint(MUTED, 9.5f, bold = true))
            c.drawText(value.take(36), sx, sy + 18f, paint(NAVY, 13.5f, bold = true))
        }
        y += specBoxH + 22f

        // MASTER TAILOR MEASUREMENT CHART (Exact Shop Format)
        // Row 1: Length  |  Hand Len  |  Open / Righal (fraction)  |  N <Neck>
        // Row 2: Body    |  Hip       |  Bottom
        // Row 3: SADA / PRESS / CHAIN  ·  TH SP / TH SADA
        c.drawText("TAILOR MEASUREMENT SHEET (INCHES)", margin, y + 16f, paint(GOLD_DARK, 13f, bold = true))
        y += 26f
        val pdfCutLen = if (conv.needed && conv.cutLength != null) {
            val cl = conv.cutLength
            if (cl % 1.0 == 0.0) cl.toInt().toString() else "%.2f".format(cl).trimEnd('0').trimEnd('.')
        } else {
            m.length
        }
        val isConverted = conv.needed && conv.cutLength != null
        val kotBoxH = 266f
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + kotBoxH), 14f, 14f, fillPaint(Color.WHITE))
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + kotBoxH), 14f, 14f, strokePaint(NAVY, 2.5f))

        // Row 1 (4 columns)
        val r1H = 108f
        val r1ColW = contentW / 4f
        c.drawLine(margin, y + r1H, A3_WIDTH - margin, y + r1H, strokePaint(BORDER, 1.5f))
        for (colIdx in 1..3) {
            val lx = margin + colIdx * r1ColW
            c.drawLine(lx, y, lx, y + r1H, strokePaint(BORDER, 1.2f))
        }

        // Col 1: Length
        val c1Cx = margin + r1ColW * 0.5f
        if (isConverted) {
            c.drawRect(RectF(margin + 2f, y + 2f, margin + r1ColW - 1f, y + r1H - 1f), fillPaint(CRIMSON_BG))
        }
        c.drawText(if (isConverted) "CUT LENGTH (${conv.deltaLabel})" else "LENGTH", c1Cx, y + 24f, paint(if (isConverted) CRIMSON else MUTED, if (isConverted) 9.5f else 11.5f, bold = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText(pdfCutLen.ifBlank { "—" }, c1Cx, y + (if (isConverted) 72f else 78f), paint(if (isConverted) CRIMSON else NAVY, 38f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })
        if (isConverted) {
            c.drawText("ORIG: ${m.length}\"", c1Cx, y + 96f, paint(SLATE, 10.5f, bold = true).apply { textAlign = Paint.Align.CENTER })
        }

        // Col 2: Hand Length
        val c2Cx = margin + r1ColW * 1.5f
        c.drawText("HAND LENGTH", c2Cx, y + 24f, paint(MUTED, 11.5f, bold = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText(m.sleeve.ifBlank { "—" }, c2Cx, y + 78f, paint(NAVY, 38f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

        // Col 3: Open / Righal stacked fraction with crisp horizontal line
        val c3Cx = margin + r1ColW * 2.5f
        c.drawText("OPEN / RIGHAL", c3Cx, y + 20f, paint(MUTED, 10f, bold = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText(m.cuff.ifBlank { "—" }, c3Cx, y + 53f, paint(NAVY, 26f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })
        c.drawLine(c3Cx - 48f, y + 61f, c3Cx + 48f, y + 61f, strokePaint(NAVY, 2.8f))
        c.drawText(m.armhole.ifBlank { "—" }, c3Cx, y + 92f, paint(NAVY, 26f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

        // Col 4: N + Neck
        val c4Cx = margin + r1ColW * 3.5f
        c.drawText("NECK", c4Cx, y + 24f, paint(MUTED, 11.5f, bold = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText("N  ${m.neck.ifBlank { "—" }}", c4Cx, y + 78f, paint(NAVY, 34f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

        // Row 2 (3 columns): Body | Hip | Bottom
        val r2Y = y + r1H
        val r2H = 92f
        val r2ColW = contentW / 3f
        c.drawLine(margin, r2Y + r2H, A3_WIDTH - margin, r2Y + r2H, strokePaint(BORDER, 1.5f))
        for (colIdx in 1..2) {
            val lx = margin + colIdx * r2ColW
            c.drawLine(lx, r2Y, lx, r2Y + r2H, strokePaint(BORDER, 1.2f))
        }
        val row2Items = listOf("BODY" to m.chest, "HIP" to m.hip, "BOTTOM" to m.bottomFlare)
        row2Items.forEachIndexed { idx, (lbl, v) ->
            val rcx = margin + r2ColW * (idx + 0.5f)
            c.drawText(lbl, rcx, r2Y + 24f, paint(MUTED, 12f, bold = true).apply { textAlign = Paint.Align.CENTER })
            c.drawText(v.ifBlank { "—" }, rcx, r2Y + 70f, paint(NAVY, 38f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })
        }

        // Row 3: Style Code Strip (SADA / PRESS / CHAIN  ·  TH SP / TH SADA)
        val r3Y = r2Y + r2H
        val r3H = kotBoxH - r1H - r2H
        c.drawRoundRect(RectF(margin + 2f, r3Y + 2f, A3_WIDTH - margin - 2f, r3Y + r3H - 2f), 12f, 12f, fillPaint(GOLD_BG))
        c.drawRect(RectF(margin + 2f, r3Y + 2f, A3_WIDTH - margin - 2f, r3Y + 18f), fillPaint(GOLD_BG))
        val openCode = AtelierLogic.kotOpeningCode(s)
        val thCode = AtelierLogic.kotTarbooshaCode(s)
        val codeLine = listOf(openCode, thCode).filter { it.isNotEmpty() }.joinToString("     ·     ")
        c.drawText(codeLine, A3_WIDTH / 2f, r3Y + r3H * 0.65f, paint(NAVY, 26f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })

        y += kotBoxH + 10f
        // Compact extra reference line if secondary measurements are present
        val extras = listOfNotNull(
            m.shoulder.takeIf { it.isNotBlank() }?.let { "Shoulder: $it" },
            m.neckTotal.takeIf { it.isNotBlank() }?.let { "Neck Total: $it" },
            m.seat.takeIf { it.isNotBlank() }?.let { "Seat: $it" },
            m.bodyFull.takeIf { it.isNotBlank() }?.let { "Body Full: $it" }
        )
        if (extras.isNotEmpty()) {
            c.drawText("EXTRA REF: ${extras.joinToString("  ·  ")}", margin, y + 12f, paint(MUTED, 11f, bold = true))
            y += 22f
        } else {
            y += 8f
        }

        // Notes / Pockets / Work Tags
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 104f), 12f, 12f, fillPaint(LIGHT_BG))
        c.drawRoundRect(RectF(margin, y, A3_WIDTH - margin, y + 104f), 12f, 12f, strokePaint(BORDER, 1.5f))
        c.drawText("POCKETS: ${s.pockets.joinToString(" · ").ifBlank { "Standard" }}".take(92), margin + 18f, y + 26f, paint(NAVY, 12f, bold = true))
        c.drawText("WORK TAGS: ${(s.emiratiWorks + s.workTags).joinToString(" · ").ifBlank { "None" }}".take(92), margin + 18f, y + 50f, paint(GOLD_DARK, 12f, bold = true))
        c.drawText("NOTE: ${s.notes.ifBlank { "No special notes." }}".take(96), margin + 18f, y + 76f, paint(SLATE, 13f))
        if (s.tarbooshaNote.isNotBlank()) {
            c.drawText("TARBOOSHA NOTE: ${s.tarbooshaNote.take(86)}", margin + 18f, y + 96f, paint(SLATE, 11.5f))
        }
        y += 120f

        // Drawings Band: Selected Chest Pocket Diagram + Extra Pocket Sketch + Collar Sketch
        val footY = A3_HEIGHT - 134f
        val availDrawH = (footY - 24f - y).coerceAtLeast(0f)
        if (availDrawH >= 110f) {
            val cardH = minOf(178f, availDrawH)
            val isKw = AtelierLogic.getStyleSkillCategory(s.style) == "kuwaiti"
            val showPocketDiagram = isKw || (s.chestPocketModel.isNotBlank() && !s.chestPocketModel.equals("None", ignoreCase = true))
            var dx = margin
            val activeBoxes = (if (showPocketDiagram) 1 else 0) +
                (if (s.pocketSketchStrokes.isNotEmpty()) 1 else 0) +
                (if (s.sketchStrokes.isNotEmpty()) 1 else 0)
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

            if (s.pocketSketchStrokes.isNotEmpty() && dx + boxW <= A3_WIDTH - margin + 2f) {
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

        // Footer with QR & Barcode
        c.drawLine(margin, footY - 14f, A3_WIDTH - margin, footY - 14f, strokePaint(BORDER, 1.5f))
        val qrBmp = CodeGenerators.generateQrBitmap(buildOrderQrPayload(order, settings), 300)
        c.drawBitmap(qrBmp, null, RectF(margin, footY, margin + 96f, footY + 96f), null)
        c.drawText("Order QR", margin + 48f, footY + 112f, paint(MUTED, 10f).apply { textAlign = Paint.Align.CENTER })

        val codeStr = s.barcode.ifBlank { "${order.invoiceNo}-P$pieceIndex" }.filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "K-1001" }
        val barBmp = CodeGenerators.generateBarcode128Bitmap(codeStr, 960, 220, thicknessLevel = 2)
        c.drawBitmap(barBmp, null, RectF(A3_WIDTH - margin - 290f, footY + 8f, A3_WIDTH - margin, footY + 82f), crispBarcodePaint())
        c.drawText(codeStr, A3_WIDTH - margin - 140f, footY + 100f, paint(NAVY, 13f, bold = true, mono = true).apply { textAlign = Paint.Align.CENTER })
        c.drawText("A3 Master Cutting & Stitching Sheet · ${settings.name}", A3_WIDTH / 2f, footY + 60f, paint(MUTED, 11f).apply { textAlign = Paint.Align.CENTER })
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

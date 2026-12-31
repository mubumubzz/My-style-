package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AtelierConstants
import com.example.data.AtelierDatabase
import com.example.data.AtelierLogic
import com.example.data.Category
import com.example.data.FootwearSizeVariant
import com.example.data.HeldPosBill
import com.example.data.PaymentModes
import com.example.data.ProductItem
import com.example.data.RetailCartLine
import com.example.data.RetailSale
import com.example.data.nowIso
import com.example.data.ShopSettings
import java.util.Locale
import androidx.compose.material.icons.filled.Layers
import com.example.ui.components.AddFabricDialog
import com.example.ui.components.AtelierCard
import com.example.ui.components.AtelierDropdown
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.CategoryManagerDialog
import com.example.ui.components.DirhamAmountText
import com.example.ui.components.MonoText
import com.example.ui.components.ProductEditorDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.StockBarcodeLabelDialog
import com.example.ui.components.StockDetailsDialog
import com.example.ui.components.StockValuationItemCard
import com.example.ui.components.StockValuationSummaryCard
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyObsidian
import com.example.util.PdfPrintEngine
import com.example.util.tr
import com.example.util.ProductPhotoImage
import com.example.util.RealBarcode128Image
import com.example.util.RealQrCodeImage
import com.example.util.ShopLogoImage

@Composable
fun PosRegisterScreen(
    db: AtelierDatabase,
    activeStaffName: String,
    onCompleteSale: (RetailSale) -> Unit,
    onSaveHeldBill: (HeldPosBill) -> Unit = {},
    onDeleteHeldBill: (String) -> Unit = {},
    onAddCategory: (Category) -> Unit,
    onUpdateCategory: (Category) -> Unit = {},
    onMoveCategory: (String, Int) -> Unit = { _, _ -> },
    onDeleteCategory: (String) -> Unit = {},
    onMoveAllFootwearToCategory: (String) -> Unit = {},
    onAddProduct: (ProductItem) -> Unit = {},
    onUpdateProduct: (ProductItem) -> Unit = {},
    onDeleteProduct: (String) -> Unit = {},
    onAddFabricOption: (String) -> Unit = {},
    onUpdateSettings: ((ShopSettings) -> ShopSettings) -> Unit = {},
    onAdjustStock: (String, Int) -> Unit = { _, _ -> },
    onSetStock: (String, Int) -> Unit = { _, _ -> },
    onAdjustMeters: (String, Double) -> Unit = { _, _ -> },
    onSetMeters: (String, Double) -> Unit = { _, _ -> },
    onAdjustVariantMeters: (String, String, Double) -> Unit = { _, _, _ -> },
    onAdjustFootwearSizeQty: (String, String, String, Int) -> Unit = { _, _, _, _ -> },
    onCancelSale: (String, String) -> Unit = { _, _ -> },
    onRefundSale: (String, String) -> Unit = { _, _ -> },
    onExportStockCsv: () -> String = { "" },
    onImportStockCsv: (String) -> Unit = {},
    onShowToast: (String) -> Unit,
    pendingScanCode: String? = null,
    onPendingScanConsumed: () -> Unit = {},
    openScannerTick: Int = 0
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var selectedCatId by remember { mutableStateOf("ALL") }
    var posView by remember { mutableStateOf("CATALOG") } // CATALOG | STOCK | BILLS
    var showCartModal by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }
    var lastScanMessage by remember { mutableStateOf("") }
    var lastScanIsError by remember { mutableStateOf(false) }
    var lastScanNonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(openScannerTick) {
        if (openScannerTick > 0) {
            if (posView == "BILLS") posView = "CATALOG"
            lastScanMessage = ""
            lastScanIsError = false
            showScanner = true
        }
    }
    var showAddCategory by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var posActionSale by remember { mutableStateOf<RetailSale?>(null) }
    var posActionType by remember { mutableStateOf("CANCEL") }
    var posActionReason by remember { mutableStateOf("") }
    var receiptSale by remember { mutableStateOf<RetailSale?>(null) }
    var detailProductId by remember { mutableStateOf<String?>(null) }
    var editingProduct by remember { mutableStateOf<ProductItem?>(null) }
    var showProductEditor by remember { mutableStateOf(false) }
    var addProductAsFootwear by remember { mutableStateOf(false) }
    var footwearPickerProduct by remember { mutableStateOf<ProductItem?>(null) }
    var editingFabric by remember { mutableStateOf<ProductItem?>(null) }
    var showFabricEditor by remember { mutableStateOf(false) }
    var productPendingDelete by remember { mutableStateOf<ProductItem?>(null) }
    val cart = remember { mutableStateListOf<RetailCartLine>() }
    val showHistory = posView == "BILLS"
    val showStock = posView == "STOCK"
    var pendingCsvContent by remember { mutableStateOf<String?>(null) }
    val exportCsvLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val content = pendingCsvContent
        pendingCsvContent = null
        if (uri != null && !content.isNullOrBlank()) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray(Charsets.UTF_8)) }
                true
            }.getOrDefault(false)
            onShowToast(if (ok) "Stock sheet (.csv) exported!" else "Could not save CSV sheet.")
        }
    }
    val importCsvLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
            if (!text.isNullOrBlank()) onImportStockCsv(text)
            else onShowToast("Could not read CSV file.")
        }
    }

    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var discountLabel by remember { mutableStateOf("No Discount") }
    var discountValStr by remember { mutableStateOf("") }
    var discountPctStr by remember { mutableStateOf("") }
    var discountAmtStr by remember { mutableStateOf("") }
    var loyaltyRedeemedPts by remember { mutableIntStateOf(0) }
    var removeTax by remember { mutableStateOf(false) }
    var shippingStr by remember { mutableStateOf("") }
    var billNote by remember { mutableStateOf("") }
    var paidAmountStr by remember { mutableStateOf("") }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showHeldBillsDialog by remember { mutableStateOf(false) }
    var successSale by remember { mutableStateOf<RetailSale?>(null) }
    var paymentMode by remember { mutableStateOf(PaymentModes.CASH) }
    var cashTenderedStr by remember { mutableStateOf("") }
    var splitCashStr by remember { mutableStateOf("") }
    var splitCardStr by remember { mutableStateOf("") }

    val posCategories = remember(db.categories, db.products, showStock) {
        if (showStock) {
            db.categories
        } else {
            db.categories.filter { cat ->
                val catProds = db.products.filter { it.categoryId == cat.id }
                val lowerName = cat.name.trim().lowercase()
                val looksFabricCat = lowerName.contains("fabric") || lowerName.contains("cloth")
                if (catProds.isEmpty()) !looksFabricCat
                else catProds.any { !AtelierLogic.isFabricRoll(it) }
            }
        }
    }

    val effectiveCatId = remember(selectedCatId, posCategories, showStock) {
        if (!showStock && selectedCatId != "ALL" && posCategories.none { it.id == selectedCatId }) "ALL" else selectedCatId
    }

    var selectedBrand by remember { mutableStateOf("ALL") }
    val footwearBrands = remember(db.products) {
        db.products.mapNotNull { p ->
            if (AtelierLogic.isFootwearProduct(p) && p.brandName.isNotBlank()) p.brandName.trim() else null
        }.distinctBy { it.lowercase() }.sorted()
    }
    val effectiveBrand = remember(selectedBrand, footwearBrands) {
        if (selectedBrand != "ALL" && footwearBrands.none { it.equals(selectedBrand, ignoreCase = true) }) "ALL" else selectedBrand
    }

    val filteredProducts = remember(db.products, search, effectiveCatId, effectiveBrand, showStock) {
        val q = search.trim().lowercase()
        db.products.filter { p ->
            val hideClothInPos = !showStock && AtelierLogic.isFabricRoll(p)
            val catOk = effectiveCatId == "ALL" || p.categoryId == effectiveCatId
            val brandOk = effectiveBrand == "ALL" || (AtelierLogic.isFootwearProduct(p) && p.brandName.equals(effectiveBrand, ignoreCase = true))
            val qOk = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.sku.lowercase().contains(q) ||
                p.barcode.lowercase().contains(q) ||
                p.brandName.lowercase().contains(q) ||
                p.modelNumber.lowercase().contains(q) ||
                p.footwearSizes.any { it.size.lowercase().contains(q) || it.barcode.lowercase().contains(q) }
            !hideClothInPos && catOk && brandOk && qOk
        }
    }

    fun addToCartWithStatus(p: ProductItem, chosenSize: FootwearSizeVariant? = null): Pair<String, Boolean> {
        if (AtelierLogic.isFabricRoll(p)) {
            val msg = "Cloth roll — select while stitching in Bespoke Orders"
            onShowToast(msg)
            return msg to true
        }
        val isFw = AtelierLogic.isFootwearProduct(p)
        if (isFw && p.footwearSizes.isNotEmpty() && chosenSize == null) {
            val totalPrs = AtelierLogic.totalFootwearPairs(p)
            if (totalPrs <= 0) {
                val msg = "${p.name} is out of stock"
                onShowToast("$msg.")
                return msg to true
            }
            footwearPickerProduct = p
            return "Select size: ${p.name}" to false
        }
        val maxStock = if (chosenSize != null) chosenSize.stockQty else if (isFw) AtelierLogic.totalFootwearPairs(p) else p.stock
        if (maxStock <= 0) {
            val label = if (chosenSize != null) "${p.name} (Size ${chosenSize.size})" else p.name
            val msg = "$label is out of stock"
            onShowToast("$msg.")
            return msg to true
        }
        val variantId = chosenSize?.id.orEmpty()
        val idx = cart.indexOfFirst { it.productId == p.id && it.selectedSizeVariantId == variantId }
        val displayTitle = if (chosenSize != null) "${p.name} · Size ${chosenSize.size}" else p.name
        return if (idx >= 0) {
            val existing = cart[idx]
            if (existing.qty >= maxStock) {
                val msg = "Only $maxStock left: $displayTitle"
                onShowToast(msg)
                msg to true
            } else {
                val nextQty = existing.qty + 1
                cart[idx] = existing.copy(qty = nextQty)
                "$displayTitle (×$nextQty)" to false
            }
        } else {
            cart.add(
                RetailCartLine(
                    productId = p.id,
                    sku = p.sku,
                    name = p.name,
                    price = p.price,
                    qty = 1,
                    selectedSize = chosenSize?.size.orEmpty(),
                    selectedSizeVariantId = variantId,
                    brandName = if (isFw) p.brandName else "",
                    modelNumber = if (isFw) p.modelNumber else ""
                )
            )
            "Added: $displayTitle (×1)" to false
        }
    }

    fun addToCart(p: ProductItem) {
        addToCartWithStatus(p, null)
    }

    fun handleBarcodeLookup(raw: String, fromContinuous: Boolean = false) {
        val savedOpts = AtelierLogic.savedCustomers(db.orders, db.retailSales, db.settings)
        val scannedCust = AtelierLogic.parseScannedCustomerCode(raw, savedOpts, allowPlainPhone = false)
        if (scannedCust != null) {
            customerName = scannedCust.name
            customerPhone = scannedCust.phone
            loyaltyRedeemedPts = 0
            val loy = AtelierLogic.customerLoyaltySummary(scannedCust.phone, scannedCust.name, db.orders, db.retailSales, db.settings)
            val loySuffix = if (db.settings.loyaltyEnabled) " · ★ ${loy.availablePoints} pts = ${AtelierLogic.formatMoney(loy.valueAed, db.settings.currency)}" else ""
            val msg = "Customer loaded: ${scannedCust.name.ifBlank { scannedCust.phone }}$loySuffix"
            lastScanMessage = msg
            lastScanIsError = false
            lastScanNonce++
            onShowToast(msg)
            search = ""
            return
        }
        val q = raw.trim().lowercase()
        var matchedSizeVariant: FootwearSizeVariant? = null
        val sizeBarcodeProd = db.products.find { prod ->
            prod.footwearSizes.any { sz -> sz.barcode.isNotBlank() && sz.barcode.equals(q, ignoreCase = true) }
        }
        if (sizeBarcodeProd != null) {
            matchedSizeVariant = sizeBarcodeProd.footwearSizes.firstOrNull {
                it.barcode.isNotBlank() && it.barcode.equals(q, ignoreCase = true)
            }
        }
        val match = sizeBarcodeProd ?: db.products.find {
            it.barcode.equals(q, ignoreCase = true) ||
                it.sku.equals(q, ignoreCase = true) ||
                it.id.equals(q, ignoreCase = true) ||
                (it.modelNumber.isNotBlank() && it.modelNumber.equals(q, ignoreCase = true))
        } ?: db.products.find {
            it.barcode.lowercase().contains(q) ||
                it.sku.lowercase().contains(q) ||
                it.name.lowercase().contains(q) ||
                (it.modelNumber.isNotBlank() && it.modelNumber.lowercase().contains(q))
        }
        if (match != null) {
            if ((showStock || AtelierLogic.isFabricRoll(match)) && !fromContinuous) {
                detailProductId = match.id
                search = ""
                onShowToast(
                    if (!showStock && AtelierLogic.isFabricRoll(match))
                        "Cloth roll (used in Bespoke Orders): ${match.name}"
                    else
                        "Stock details: ${match.name}"
                )
            } else {
                val (msg, isErr) = addToCartWithStatus(match, matchedSizeVariant)
                lastScanMessage = msg
                lastScanIsError = isErr
                lastScanNonce++
                if (!fromContinuous && !isErr && !(AtelierLogic.isFootwearProduct(match) && match.footwearSizes.isNotEmpty() && matchedSizeVariant == null)) {
                    onShowToast(msg)
                }
                search = ""
            }
        } else {
            val phoneFallback = AtelierLogic.parseScannedCustomerCode(raw, savedOpts, allowPlainPhone = true)
            if (phoneFallback != null) {
                customerName = phoneFallback.name
                customerPhone = phoneFallback.phone
                loyaltyRedeemedPts = 0
                val loy = AtelierLogic.customerLoyaltySummary(phoneFallback.phone, phoneFallback.name, db.orders, db.retailSales, db.settings)
                val loySuffix = if (db.settings.loyaltyEnabled) " · ★ ${loy.availablePoints} pts = ${AtelierLogic.formatMoney(loy.valueAed, db.settings.currency)}" else ""
                val msg = "Customer loaded: ${phoneFallback.name.ifBlank { phoneFallback.phone }}$loySuffix"
                lastScanMessage = msg
                lastScanIsError = false
                lastScanNonce++
                onShowToast(msg)
                search = ""
                return
            }
            val msg = "No match: \"$raw\""
            lastScanMessage = msg
            lastScanIsError = true
            lastScanNonce++
            if (!fromContinuous) {
                search = raw.trim()
                onShowToast("No product matched \"$raw\". Filtered catalog.")
            }
        }
    }

    LaunchedEffect(pendingScanCode) {
        if (!pendingScanCode.isNullOrBlank()) {
            handleBarcodeLookup(pendingScanCode)
            onPendingScanConsumed()
        }
    }

    val cartCount = cart.sumOf { it.qty }
    val subtotal = cart.sumOf { it.price * it.qty }
    val posClientLoyalty = remember(customerPhone, customerName, db.orders, db.retailSales, db.settings.loyaltyEnabled, db.settings.loyaltyEarnPer100Aed, db.settings.loyaltyRedeemValuePerPoint, db.settings.loyaltyMinRedeemPoints) {
        AtelierLogic.customerLoyaltySummary(customerPhone, customerName, db.orders, db.retailSales, db.settings)
    }
    val posMaxRedeemPts = AtelierLogic.maxRedeemablePoints(posClientLoyalty.availablePoints, subtotal, db.settings)
    val effectivePosLoyaltyPts = if (db.settings.loyaltyEnabled) loyaltyRedeemedPts.coerceIn(0, posMaxRedeemPts) else 0
    val effectivePosLoyaltyAed = kotlin.math.round(effectivePosLoyaltyPts * AtelierLogic.loyaltyRedeemValue(db.settings) * 100.0) / 100.0
    val discountAmt = (discountAmtStr.toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal)
    val discountType = when {
        discountAmt <= 0.0 -> ""
        discountLabel == "Percent (%)" -> "percent"
        else -> "fixed"
    }
    val discountValNum = if (discountType == "percent") (discountPctStr.toDoubleOrNull() ?: 0.0) else discountAmt
    val shippingAmt = (shippingStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val afterDiscount = (subtotal - discountAmt).coerceAtLeast(0.0)
    val vat = if (removeTax) 0.0 else AtelierLogic.extractIncludedVat(afterDiscount, db.settings.vatRate)
    val total = (afterDiscount + shippingAmt).coerceAtLeast(0.0)
    val posEstEarnedPts = AtelierLogic.calculateEarnedPoints(total, db.settings)
    val taxableNet = (afterDiscount - vat).coerceAtLeast(0.0)
    val rawPaidInput = paidAmountStr.toDoubleOrNull() ?: total
    val paidAmountVal = rawPaidInput.coerceIn(0.0, total)
    val dueAmountVal = (total - paidAmountVal).coerceAtLeast(0.0)
    val rawCashTendered = cashTenderedStr.toDoubleOrNull() ?: paidAmountVal
    val cashTendered = if (paymentMode == PaymentModes.CASH && rawPaidInput > paidAmountVal) {
        maxOf(rawCashTendered, rawPaidInput)
    } else {
        rawCashTendered
    }
    val changeDue = (cashTendered - paidAmountVal).coerceAtLeast(0.0)

    fun resetCartFields() {
        cart.clear()
        customerName = ""
        customerPhone = ""
        discountLabel = "No Discount"
        discountValStr = ""
        discountPctStr = ""
        discountAmtStr = ""
        loyaltyRedeemedPts = 0
        removeTax = false
        shippingStr = ""
        billNote = ""
        paidAmountStr = ""
        cashTenderedStr = ""
        splitCashStr = ""
        splitCardStr = ""
    }

    fun sendPosInvoiceWhatsApp(sale: RetailSale) {
        val effPaid = if (sale.paidAmount >= 0.0) sale.paidAmount else (sale.totalAmount - sale.dueAmount).coerceAtLeast(0.0)
        val effDue = sale.dueAmount.coerceAtLeast(0.0)
        val lines = buildString {
            append("*${db.settings.name}*\n")
            append("${AtelierLogic.shopNameAr(db.settings)}\n")
            append("Invoice / الفاتورة: ${sale.billNo}\n")
            append("Date / التاريخ: ${sale.dateIso.take(10)}\n")
            append("Customer / العميل: ${sale.customerName.ifBlank { "Walk-In Customer" }}\n")
            append("----------------\n")
            sale.items.forEach { line ->
                val spec = AtelierLogic.formatCartLineSpec(line)
                val specSuffix = if (spec.isNotBlank()) " ($spec)" else ""
                append("${line.qty} x ${line.name}$specSuffix — ${AtelierLogic.formatMoney(line.price * line.qty, db.settings.currency)}\n")
                if (line.note.isNotBlank()) append("  Note / ملاحظة: ${line.note}\n")
            }
            append("----------------\n")
            if (sale.discountAmount > 0.0) append("Discount / الخصم: -${AtelierLogic.formatMoney(sale.discountAmount, db.settings.currency)}\n")
            if (sale.shippingAmount > 0.0) append("Shipping / التوصيل: ${AtelierLogic.formatMoney(sale.shippingAmount, db.settings.currency)}\n")
            append("*Total Amount / الإجمالي: ${AtelierLogic.formatMoney(sale.totalAmount, db.settings.currency)}*\n")
            append("Paid Amount / المدفوع: ${AtelierLogic.formatMoney(effPaid, db.settings.currency)}\n")
            if (sale.paymentMode.equals("Cash", true) && (sale.cashTendered > effPaid + 0.009 || sale.changeDue > 0.009)) {
                val waTender = maxOf(sale.cashTendered, effPaid + sale.changeDue)
                val waChange = maxOf(sale.changeDue, (waTender - effPaid).coerceAtLeast(0.0))
                append("Cash Received / نقداً: ${AtelierLogic.formatMoney(waTender, db.settings.currency)}\n")
                append("*Change Due / الباقي: ${AtelierLogic.formatMoney(waChange, db.settings.currency)}*\n")
            }
            append("Due / المتبقي: ${AtelierLogic.formatMoney(effDue, db.settings.currency)}\n")
            if (db.settings.loyaltyEnabled) {
                val earnedPtsWa = AtelierLogic.calculateEarnedPoints(sale.totalAmount, db.settings)
                val redPtsWa = sale.loyaltyPointsRedeemed.coerceAtLeast(0)
                if (earnedPtsWa > 0 || redPtsWa > 0) {
                    val partsEn = buildList {
                        if (earnedPtsWa > 0) add("+$earnedPtsWa pts earned")
                        if (redPtsWa > 0) add("-$redPtsWa pts redeemed")
                    }.joinToString(" · ")
                    val partsAr = buildList {
                        if (earnedPtsWa > 0) add("+$earnedPtsWa نقطة مكتسبة")
                        if (redPtsWa > 0) add("-$redPtsWa نقطة مستبدلة")
                    }.joinToString(" · ")
                    append("Loyalty / نقاط الولاء: $partsEn | $partsAr\n")
                }
            }
            if (sale.billNote.isNotBlank()) append("Note / ملاحظة: ${sale.billNote}\n")
            append("${AtelierLogic.posPolicyWhatsApp(db.settings)}\n")
            append("Thank you for shopping with us · شكراً لتسوقكم معنا")
        }
        val cleanPhone = sale.customerPhone.filter { it.isDigit() }
        val normalizedPhone = when {
            cleanPhone.startsWith("00") -> cleanPhone.drop(2)
            cleanPhone.startsWith("05") && cleanPhone.length == 10 -> "971${cleanPhone.drop(1)}"
            cleanPhone.startsWith("5") && cleanPhone.length == 9 -> "971$cleanPhone"
            else -> cleanPhone
        }
        val launched = runCatching {
            val intent = if (normalizedPhone.length >= 9) {
                Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$normalizedPhone?text=${Uri.encode(lines)}"))
            } else {
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, lines)
                }
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!launched) onShowToast("Could not open WhatsApp or share menu.")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp)
        ) {
            // Title Header matching screenshot
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = when (posView) {
                            "BILLS" -> "${tr("Retail Bills", "فواتير البيع")} (${db.retailSales.size})"
                            "STOCK" -> "${tr("Stock & Valuation", "المخزون والتقييم")} (${db.products.size})"
                            else -> tr("POS Register", "نقطة البيع")
                        },
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp)
                    )
                    Text(
                        text = when (posView) {
                            "BILLS" -> tr("Completed ready-to-wear & accessory bills", "فواتير الجاهز والإكسسوارات المكتملة")
                            "STOCK" -> tr("Cost, selling price, pieces & total valuation · Scan barcode for QR info", "التكلفة وسعر البيع والكمية والتقييم · امسح الباركود")
                            else -> tr("Ready-made Kandoora, Ghutra, Shemagh, Agal, Bisht & Oud", "كندورة جاهزة وغترة وشماغ وعقال وبشت وعود")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Horizontal action pills row: Scan Barcode | Print Barcodes | + Category | Bills
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { showScanner = true },
                        shape = RoundedCornerShape(12.dp),
                        color = NavyObsidian,
                        modifier = Modifier.height(48.dp).testTag("pos_scan_barcode_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = GoldLight, modifier = Modifier.size(18.dp))
                            Text("Scan QR / Code", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                        }
                    }

                    Surface(
                        onClick = {
                            if (db.products.isEmpty()) {
                                onShowToast("No products to print barcodes for.")
                            } else {
                                PdfPrintEngine.printBarcodesSheet(context, db.products, db.settings)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.height(44.dp).testTag("pos_print_barcodes_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                            Text("Print Barcodes", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                        }
                    }

                    Surface(
                        onClick = { showAddCategory = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.height(48.dp).testTag("pos_categories_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                            Text("Categories", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                        }
                    }

                    Surface(
                        onClick = { posView = if (showStock) "CATALOG" else "STOCK" },
                        shape = RoundedCornerShape(12.dp),
                        color = if (showStock) BurnishedGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, if (showStock) BurnishedGold else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.height(48.dp).testTag("pos_stock_tab_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                if (showStock) Icons.Default.ShoppingBag else Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                if (showStock) "Catalog" else "Stock (${db.products.size})",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }
                    }

                    if (db.heldPosBills.isNotEmpty()) {
                        Surface(
                            onClick = { showHeldBillsDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFEEF2FF),
                            border = BorderStroke(1.dp, Color(0xFF6B63E6)),
                            modifier = Modifier.height(48.dp).testTag("pos_held_bills_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Default.History,
                                    contentDescription = null,
                                    tint = Color(0xFF6B63E6),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "Held (${db.heldPosBills.size})",
                                    color = Color(0xFF4338CA),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (showStock) {
                        Surface(
                            onClick = { editingFabric = null; showFabricEditor = true },
                            shape = RoundedCornerShape(12.dp),
                            color = NavyObsidian,
                            border = BorderStroke(1.dp, BurnishedGold),
                            modifier = Modifier.height(48.dp).testTag("pos_add_fabric_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Default.Layers, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp))
                                Text("+ Fabric", color = GoldLight, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                            }
                        }

                        Surface(
                            onClick = { editingProduct = null; addProductAsFootwear = true; showProductEditor = true },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF4338CA),
                            modifier = Modifier.height(48.dp).testTag("pos_add_footwear_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text("Footwear", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                            }
                        }

                        Surface(
                            onClick = { editingProduct = null; addProductAsFootwear = false; showProductEditor = true },
                            shape = RoundedCornerShape(12.dp),
                            color = BurnishedGold,
                            modifier = Modifier.height(48.dp).testTag("pos_add_product_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text("Add Item", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                            }
                        }
                    }

                    Surface(
                        onClick = { posView = if (showHistory) "CATALOG" else "BILLS" },
                        shape = RoundedCornerShape(12.dp),
                        color = if (showHistory) BurnishedGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, if (showHistory) BurnishedGold else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.height(48.dp).testTag("pos_bills_tab_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                if (showHistory) Icons.Default.ShoppingBag else Icons.Default.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                if (showHistory) "Catalog" else "Bills (${db.retailSales.size})",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (showHistory) {
                items(db.retailSales, key = { it.id }) { sale ->
                    val isClosed = sale.status == "Cancelled" || sale.status == "Refunded"
                    AtelierCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(sale.billNo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${sale.customerName} · ${sale.dateIso.take(10)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                DirhamAmountText(
                                    amount = sale.totalAmount,
                                    currency = db.settings.currency,
                                    fontSize = 14.sp,
                                    color = if (isClosed) CrimsonError else GoldDark,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = JetBrainsMonoFamily
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    StatusPill(
                                        sale.status.ifBlank { "Paid" },
                                        if (isClosed) CrimsonError.copy(alpha = 0.14f) else EmeraldSoft,
                                        if (isClosed) CrimsonError else EmeraldSuccess
                                    )
                                    StatusPill(sale.paymentMode, MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        sale.items.forEach { line ->
                            val spec = AtelierLogic.formatCartLineSpec(line)
                            val specTag = if (spec.isNotBlank()) " · $spec" else ""
                            Text("• ${line.name}$specTag x${line.qty} (${AtelierLogic.formatMoney(line.price * line.qty, db.settings.currency)})", style = MaterialTheme.typography.bodySmall)
                        }
                        if (sale.discountAmount > 0.0) {
                            val dTag = AtelierLogic.formatDiscountTag(sale.discountType, sale.discountValue)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Discount${if (dTag.isNotEmpty()) " ($dTag)" else ""}: -${AtelierLogic.formatMoney(sale.discountAmount, db.settings.currency)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldSuccess
                            )
                        }
                        if (isClosed && !sale.refundReason.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "${sale.status}: ${sale.refundReason}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = CrimsonError
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = { receiptSale = sale },
                                shape = RoundedCornerShape(10.dp),
                                color = NavyObsidian,
                                modifier = Modifier.height(48.dp).testTag("pos_print_${sale.billNo}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Default.Print, contentDescription = "Print POS Invoice", tint = GoldLight, modifier = Modifier.size(16.dp))
                                    Text("Print A4", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                            if (!isClosed) {
                                Surface(
                                    onClick = { posActionSale = sale; posActionType = "CANCEL"; posActionReason = "" },
                                    shape = RoundedCornerShape(10.dp),
                                    color = CrimsonError.copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.45f)),
                                    modifier = Modifier.height(48.dp).testTag("pos_cancel_${sale.billNo}")
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                        Text("Cancel", color = CrimsonError, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                                Surface(
                                    onClick = { posActionSale = sale; posActionType = "REFUND"; posActionReason = "" },
                                    shape = RoundedCornerShape(10.dp),
                                    color = BurnishedGold.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, BurnishedGold),
                                    modifier = Modifier.height(48.dp).testTag("pos_refund_${sale.billNo}")
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                        Text("Refund", color = GoldDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (showStock) {
                item {
                    StockValuationSummaryCard(
                        products = filteredProducts,
                        currency = db.settings.currency
                    )
                }
                item {
                    AtelierCard(padding = 12.dp) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = {
                                Text(
                                    "Search stock or scan barcode for full details...",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 13.sp
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showScanner = true },
                                    modifier = Modifier.testTag("stock_search_scan_button")
                                ) {
                                    Icon(
                                        Icons.Default.QrCodeScanner,
                                        contentDescription = "Scan stock barcode or QR",
                                        tint = GoldDark,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                if (search.isNotBlank()) handleBarcodeLookup(search)
                            }),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("stock_search_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    pendingCsvContent = onExportStockCsv()
                                    val safeBr = db.settings.branchLabel.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "branch" }
                                    exportCsvLauncher.launch("MY_STYLE_Stock_${safeBr}.csv")
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp).testTag("stock_export_csv_button")
                            ) {
                                Text("Export Sheet (.csv)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp).testTag("stock_import_csv_button")
                            ) {
                                Text("Import Sheet (.csv)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    pendingCsvContent = com.example.util.StockSheetCsvHelper.sampleTemplateCsv()
                                    exportCsvLauncher.launch("MY_STYLE_Stock_Template.csv")
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp).testTag("stock_template_csv_button")
                            ) {
                                Text("Template", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PosCategoryChip("All Items", selectedCatId == "ALL") { selectedCatId = "ALL" }
                            db.categories.forEach { cat ->
                                PosCategoryChip(cat.name, selectedCatId == cat.id) { selectedCatId = cat.id }
                            }
                        }
                        if (footwearBrands.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Brands:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4338CA))
                                PosCategoryChip("All Brands", effectiveBrand == "ALL") { selectedBrand = "ALL" }
                                footwearBrands.forEach { b ->
                                    PosCategoryChip(b, effectiveBrand.equals(b, ignoreCase = true)) { selectedBrand = b }
                                }
                            }
                        }
                    }
                }
                items(filteredProducts, key = { "stk_${it.id}" }) { product ->
                    val catName = db.categories.find { it.id == product.categoryId }?.name ?: "Retail"
                    StockValuationItemCard(
                        product = product,
                        categoryName = catName,
                        currency = db.settings.currency,
                        stdMeters = db.settings.fabricMetersStandard,
                        u48Meters = db.settings.fabricMetersUnder48,
                        onOpenDetails = { detailProductId = product.id },
                        onEdit = {
                            if (AtelierLogic.isFabricRoll(product)) {
                                editingFabric = product
                                showFabricEditor = true
                            } else {
                                editingProduct = product
                                addProductAsFootwear = AtelierLogic.isFootwearProduct(product)
                                showProductEditor = true
                            }
                        },
                        onAdjustStock = { delta -> onAdjustStock(product.id, delta) },
                        onAddToCart = {
                            if (AtelierLogic.isFootwearProduct(product) && product.footwearSizes.isNotEmpty()) {
                                footwearPickerProduct = product
                            } else {
                                addToCart(product)
                            }
                        },
                        onDelete = { productPendingDelete = product }
                    )
                }
            } else {
                // Search & Category Pills Card matching screenshot
                item {
                    AtelierCard(padding = 12.dp) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = {
                                Text(
                                    "Scan barcode (press Enter) or search name / SKU",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 13.sp
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showScanner = true },
                                    modifier = Modifier.testTag("pos_search_scan_button")
                                ) {
                                    Icon(
                                        Icons.Default.QrCodeScanner,
                                        contentDescription = "Scan product barcode or QR",
                                        tint = GoldDark,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                if (search.isNotBlank()) handleBarcodeLookup(search)
                            }),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("pos_search_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PosCategoryChip("All Items", effectiveCatId == "ALL") { selectedCatId = "ALL" }
                            posCategories.forEach { cat ->
                                PosCategoryChip(cat.name, effectiveCatId == cat.id) { selectedCatId = cat.id }
                            }
                        }
                        if (footwearBrands.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Brands:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4338CA))
                                PosCategoryChip("All Brands", effectiveBrand == "ALL") { selectedBrand = "ALL" }
                                footwearBrands.forEach { b ->
                                    PosCategoryChip(b, effectiveBrand.equals(b, ignoreCase = true)) { selectedBrand = b }
                                }
                            }
                        }
                    }
                }

                // 2-Column Product Grid matching screenshots #18 & #19
                val rows = filteredProducts.chunked(2)
                items(rows) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { product ->
                            val qtyInCart = cart.filter { it.productId == product.id }.sumOf { it.qty }
                            PosProductGridCard(
                                product = product,
                                currency = db.settings.currency,
                                qtyInCart = qtyInCart,
                                onClick = { addToCart(product) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Sticky Dark Navy POS Cart Bar above dock (matches screenshot #18 & #19)
        if (!showHistory && !showStock) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Surface(
                    onClick = {
                        cashTenderedStr = if (total > 0) total.toInt().toString() else ""
                        splitCashStr = (total / 2).toInt().toString()
                        splitCardStr = (total - (total / 2).toInt()).toInt().toString()
                        showCartModal = true
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = NavyObsidian,
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(8.dp, RoundedCornerShape(18.dp), clip = false)
                        .testTag("pos_cart_floating_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF1E293B)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "$cartCount",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (cartCount > 0) GoldLight else Color.White
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    if (discountAmt > 0.0) {
                                        "POS Cart · Disc -${AtelierLogic.formatCompactMoney(discountAmt, db.settings.currency)}"
                                    } else {
                                        "POS Cart"
                                    },
                                    color = if (discountAmt > 0.0) Color(0xFF6EE7B7) else Color(0xFFCBD5E1),
                                    fontSize = 11.sp
                                )
                                DirhamAmountText(
                                    amount = total,
                                    currency = db.settings.currency,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "View Cart & Pay",
                                color = GoldLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, tint = GoldLight, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    // Full-screen POS Cart & Bill Details matching IMG_1156
    if (showCartModal) {
        Dialog(
            onDismissRequest = { showCartModal = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            PosCartFullScreen(
                cart = cart,
                currency = db.settings.currency,
                vatRate = db.settings.vatRate,
                customerName = customerName,
                customerPhone = customerPhone,
                discountPctStr = discountPctStr,
                discountAmtStr = discountAmtStr,
                removeTax = removeTax,
                shippingStr = shippingStr,
                billNote = billNote,
                heldBillsCount = db.heldPosBills.size,
                onCustomerChange = { name, phone ->
                    customerName = name
                    customerPhone = phone
                },
                onUpdateQty = { idx, delta ->
                    val current = cart.getOrNull(idx) ?: return@PosCartFullScreen
                    if (delta < 0) {
                        if (current.qty <= 1) cart.removeAt(idx)
                        else cart[idx] = current.copy(qty = current.qty - 1)
                    } else {
                        val prod = db.products.find { it.id == current.productId }
                        val maxAllowed = if (prod != null && AtelierLogic.isFootwearProduct(prod) && prod.footwearSizes.isNotEmpty()) {
                            AtelierLogic.findFootwearSize(prod, current.selectedSizeVariantId, current.selectedSize)?.stockQty ?: prod.stock
                        } else {
                            prod?.stock ?: Int.MAX_VALUE
                        }
                        if (prod != null && current.qty >= maxAllowed) {
                            val lbl = if (current.selectedSize.isNotBlank()) "${prod.name} (Size ${current.selectedSize})" else prod.name
                            onShowToast("Only $maxAllowed left: $lbl")
                        } else {
                            cart[idx] = current.copy(qty = current.qty + 1)
                        }
                    }
                },
                onUpdatePrice = { idx, newPrice ->
                    val current = cart.getOrNull(idx) ?: return@PosCartFullScreen
                    cart[idx] = current.copy(price = newPrice)
                },
                onUpdateItemNote = { idx, note ->
                    val current = cart.getOrNull(idx) ?: return@PosCartFullScreen
                    cart[idx] = current.copy(note = note)
                },
                onDiscountPctChange = { rawPct ->
                    loyaltyRedeemedPts = 0
                    discountPctStr = rawPct
                    val pct = (rawPct.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)
                    discountLabel = if (pct > 0.0) "Percent (%)" else "No Discount"
                    discountAmtStr = if (pct > 0.0 && subtotal > 0.0) {
                        val amt = subtotal * (pct / 100.0)
                        String.format(Locale.US, "%.2f", amt).trimEnd('0').trimEnd('.')
                    } else {
                        ""
                    }
                },
                onDiscountAmtChange = { rawAmt ->
                    loyaltyRedeemedPts = 0
                    discountAmtStr = rawAmt
                    val amt = (rawAmt.toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal)
                    discountLabel = if (amt > 0.0) "Fixed (AED)" else "No Discount"
                    discountPctStr = if (amt > 0.0 && subtotal > 0.0) {
                        val pct = (amt / subtotal) * 100.0
                        String.format(Locale.US, "%.2f", pct).trimEnd('0').trimEnd('.')
                    } else {
                        ""
                    }
                },
                onRemoveTaxChange = { removeTax = it },
                onShippingChange = { shippingStr = it },
                onBillNoteChange = { billNote = it },
                onClearCart = { resetCartFields() },
                onHoldBill = {
                    if (cart.isNotEmpty()) {
                        val held = HeldPosBill(
                            id = AtelierLogic.uid("hold"),
                            label = "HOLD-${db.heldPosBills.size + 1}",
                            customerName = customerName,
                            customerPhone = customerPhone,
                            items = cart.toList(),
                            discountType = discountType,
                            discountValue = discountValNum,
                            removeTax = removeTax,
                            shippingAmount = shippingAmt,
                            billNote = billNote,
                            savedAtIso = nowIso()
                        )
                        onSaveHeldBill(held)
                        resetCartFields()
                        showCartModal = false
                    }
                },
                onOpenHeldBills = { showHeldBillsDialog = true },
                onOpenPayment = {
                    val fmtTotal = if (total % 1.0 == 0.0) total.toInt().toString() else String.format(Locale.US, "%.2f", total)
                    paidAmountStr = fmtTotal
                    cashTenderedStr = fmtTotal
                    splitCashStr = String.format(Locale.US, "%.0f", total / 2.0)
                    splitCardStr = String.format(Locale.US, "%.0f", total - kotlin.math.floor(total / 2.0))
                    showPaymentDialog = true
                },
                onBack = { showCartModal = false },
                loyaltyEnabled = db.settings.loyaltyEnabled,
                loyaltyAvailablePoints = posClientLoyalty.availablePoints,
                loyaltyAvailableValueAed = posClientLoyalty.valueAed,
                loyaltyRedeemedPoints = effectivePosLoyaltyPts,
                loyaltyMinRedeem = AtelierLogic.loyaltyMinRedeem(db.settings),
                loyaltyMaxRedeem = posMaxRedeemPts,
                loyaltyMaxRedeemValueAed = AtelierLogic.loyaltyValueAed(posMaxRedeemPts, db.settings),
                loyaltyRedeemUnitValue = AtelierLogic.loyaltyRedeemValue(db.settings),
                loyaltyEstimatedEarned = posEstEarnedPts,
                loyaltyRedeemValueAed = effectivePosLoyaltyAed,
                savedCustomers = remember(db.orders, db.retailSales, db.settings.loyaltyEnabled, db.settings.loyaltyEarnPer100Aed, db.settings.loyaltyRedeemValuePerPoint) {
                    AtelierLogic.savedCustomers(db.orders, db.retailSales, db.settings)
                },
                onRedeemLoyalty = {
                    val amt = AtelierLogic.loyaltyValueAed(posMaxRedeemPts, db.settings)
                    loyaltyRedeemedPts = posMaxRedeemPts
                    discountLabel = "Fixed (AED)"
                    discountAmtStr = if (amt % 1.0 == 0.0) amt.toInt().toString() else amt.toString()
                    discountPctStr = if (subtotal > 0.0) {
                        String.format(Locale.US, "%.2f", (amt / subtotal) * 100.0).trimEnd('0').trimEnd('.')
                    } else ""
                },
                onClearLoyalty = {
                    loyaltyRedeemedPts = 0
                    discountLabel = "No Discount"
                    discountAmtStr = ""
                    discountPctStr = ""
                }
            )
        }
    }

    if (showPaymentDialog) {
        PosPaymentSheetDialog(
            total = total,
            currency = db.settings.currency,
            paymentMode = paymentMode,
            paidAmountStr = paidAmountStr,
            cashTenderedStr = cashTenderedStr,
            splitCashStr = splitCashStr,
            splitCardStr = splitCardStr,
            onPaymentModeChange = { paymentMode = it },
            onPaidAmountChange = { paidAmountStr = it },
            onCashTenderedChange = { cashTenderedStr = it },
            onSplitCashChange = { splitCashStr = it },
            onSplitCardChange = { splitCardStr = it },
            onConfirm = {
                val cAmt = when (paymentMode) {
                    PaymentModes.CASH -> paidAmountVal
                    PaymentModes.SPLIT -> (splitCashStr.toDoubleOrNull() ?: 0.0).coerceAtMost(paidAmountVal)
                    else -> 0.0
                }
                val cardAmt = when (paymentMode) {
                    PaymentModes.CARD -> paidAmountVal
                    PaymentModes.SPLIT -> (splitCardStr.toDoubleOrNull() ?: 0.0).coerceAtMost(paidAmountVal)
                    else -> 0.0
                }
                val trAmt = if (paymentMode == PaymentModes.BANK_TRANSFER) paidAmountVal else 0.0
                val saleStatus = if (dueAmountVal > 0.01) "Due" else "Paid"
                val sale = RetailSale(
                    id = AtelierLogic.uid("ret"),
                    billNo = AtelierLogic.formatBillNo(db.settings.posBillPrefix, db.settings.nextRetailBillNumber, "R-"),
                    customerName = customerName.ifBlank { "Walk-In Customer" },
                    customerPhone = customerPhone,
                    staffName = activeStaffName,
                    dateIso = nowIso(),
                    items = cart.toList(),
                    subtotal = subtotal,
                    discountType = discountType,
                    discountValue = discountValNum,
                    discountAmount = discountAmt,
                    totalAmount = total,
                    vatAmount = vat,
                    paymentMode = paymentMode,
                    cashAmount = cAmt,
                    cardAmount = cardAmt,
                    transferAmount = trAmt,
                    cashTendered = if (paymentMode == PaymentModes.CASH) cashTendered else cAmt,
                    changeDue = if (paymentMode == PaymentModes.CASH) changeDue else 0.0,
                    status = saleStatus,
                    shippingAmount = shippingAmt,
                    taxRemoved = removeTax,
                    billNote = billNote,
                    paidAmount = paidAmountVal,
                    dueAmount = dueAmountVal,
                    loyaltyPointsRedeemed = effectivePosLoyaltyPts
                )
                onCompleteSale(sale)
                resetCartFields()
                showPaymentDialog = false
                showCartModal = false
                successSale = sale
            },
            onDismiss = { showPaymentDialog = false }
        )
    }

    if (showHeldBillsDialog) {
        HeldBillsDialog(
            heldBills = db.heldPosBills,
            currency = db.settings.currency,
            onResume = { bill ->
                cart.clear()
                cart.addAll(bill.items)
                customerName = bill.customerName
                customerPhone = bill.customerPhone
                removeTax = bill.removeTax
                shippingStr = if (bill.shippingAmount > 0.0) bill.shippingAmount.toString().removeSuffix(".0") else ""
                billNote = bill.billNote
                val sub = bill.items.sumOf { it.price * it.qty }
                val discAmt = AtelierLogic.computeDiscount(sub, bill.discountType, bill.discountValue)
                if (discAmt > 0.0 && sub > 0.0) {
                    discountAmtStr = String.format(Locale.US, "%.2f", discAmt).trimEnd('0').trimEnd('.')
                    discountPctStr = String.format(Locale.US, "%.2f", (discAmt / sub) * 100.0).trimEnd('0').trimEnd('.')
                    discountLabel = if (bill.discountType == "percent") "Percent (%)" else "Fixed (AED)"
                } else {
                    discountAmtStr = ""
                    discountPctStr = ""
                    discountLabel = "No Discount"
                }
                onDeleteHeldBill(bill.id)
                showHeldBillsDialog = false
                showCartModal = true
            },
            onDelete = { onDeleteHeldBill(it) },
            onDismiss = { showHeldBillsDialog = false }
        )
    }

    successSale?.let { completed ->
        Dialog(
            onDismissRequest = { successSale = null },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            PosPaymentSuccessScreen(
                sale = completed,
                currency = db.settings.currency,
                onNextSale = { successSale = null },
                onPrintReceipt = { receiptSale = completed },
                onSendInvoice = { sendPosInvoiceWhatsApp(completed) }
            )
        }
    }

    if (showScanner) {
        val isContinuousCheckout = !showStock
        BarcodeScannerDialog(
            title = if (showStock) "Scan Stock Barcode / QR" else "POS Counter Scanner",
            hint = if (showStock) {
                "Scan any item barcode or QR code to view its cost, price, quantity & total stock amount"
            } else {
                "Scan item after item without closing — instant beep on each scan"
            },
            continuous = isContinuousCheckout,
            cartCount = cartCount,
            cartTotalLabel = AtelierLogic.formatMoney(total, db.settings.currency),
            lastScanMessage = lastScanMessage,
            lastScanIsError = lastScanIsError,
            lastScanNonce = lastScanNonce,
            onDone = {
                showScanner = false
                if (cart.isNotEmpty()) showCartModal = true
            },
            onResult = { code ->
                if (isContinuousCheckout) {
                    handleBarcodeLookup(code, fromContinuous = true)
                } else {
                    showScanner = false
                    handleBarcodeLookup(code, fromContinuous = false)
                }
            },
            onDismiss = {
                showScanner = false
                lastScanMessage = ""
                lastScanIsError = false
            }
        )
    }

    var labelProduct by remember { mutableStateOf<ProductItem?>(null) }

    detailProductId?.let { pid ->
        val prod = db.products.find { it.id == pid }
        if (prod != null) {
            val catName = db.categories.find { it.id == prod.categoryId }?.name ?: "Retail"
            StockDetailsDialog(
                product = prod,
                categoryName = catName,
                currency = db.settings.currency,
                stdMeters = db.settings.fabricMetersStandard,
                u48Meters = db.settings.fabricMetersUnder48,
                onAdjustStock = { delta -> onAdjustStock(prod.id, delta) },
                onSetStock = { qty -> onSetStock(prod.id, qty) },
                onAdjustMeters = { delta -> onAdjustMeters(prod.id, delta) },
                onSetMeters = { meters -> onSetMeters(prod.id, meters) },
                onAdjustVariantMeters = { variantId, delta -> onAdjustVariantMeters(prod.id, variantId, delta) },
                onAdjustFootwearSizeQty = { variantId, sizeLabel, delta -> onAdjustFootwearSizeQty(prod.id, variantId, sizeLabel, delta) },
                onEdit = {
                    detailProductId = null
                    if (AtelierLogic.isFabricRoll(prod)) {
                        editingFabric = prod
                        showFabricEditor = true
                    } else {
                        editingProduct = prod
                        addProductAsFootwear = AtelierLogic.isFootwearProduct(prod)
                        showProductEditor = true
                    }
                },
                onAddToCart = {
                    if (AtelierLogic.isFootwearProduct(prod) && prod.footwearSizes.isNotEmpty()) {
                        footwearPickerProduct = prod
                    } else {
                        addToCart(prod)
                    }
                },
                onPrintBarcodeLabel = {
                    labelProduct = prod
                },
                onDelete = {
                    detailProductId = null
                    productPendingDelete = prod
                },
                onDismiss = { detailProductId = null }
            )
        } else {
            detailProductId = null
        }
    }

    labelProduct?.let { prod ->
        val liveProd = db.products.find { it.id == prod.id } ?: prod
        StockBarcodeLabelDialog(
            product = liveProd,
            settings = db.settings,
            onDismiss = { labelProduct = null }
        )
    }

    if (showProductEditor) {
        ProductEditorDialog(
            initial = editingProduct,
            categories = db.categories,
            fabricOptions = db.fabricOptions,
            stdMeters = db.settings.fabricMetersStandard,
            u48Meters = db.settings.fabricMetersUnder48,
            initialIsFootwear = addProductAsFootwear,
            existingBrands = remember(db.products) {
                db.products.mapNotNull { p ->
                    if (AtelierLogic.isFootwearProduct(p) && p.brandName.isNotBlank()) p.brandName.trim() else null
                }.distinctBy { it.lowercase() }.sorted()
            },
            onSave = { saved ->
                if (editingProduct == null) onAddProduct(saved) else onUpdateProduct(saved)
            },
            onSaveAndPrintLabel = { saved ->
                labelProduct = saved
            },
            onDelete = editingProduct?.let { prod ->
                {
                    onDeleteProduct(prod.id)
                    cart.removeAll { it.productId == prod.id }
                }
            },
            onDismiss = {
                showProductEditor = false
                addProductAsFootwear = false
            }
        )
    }

    footwearPickerProduct?.let { fp ->
        val liveFw = db.products.find { it.id == fp.id } ?: fp
        FootwearSizePickerDialog(
            product = liveFw,
            currency = db.settings.currency,
            cartLines = cart,
            onPickSize = { sz ->
                val (msg, _) = addToCartWithStatus(liveFw, sz)
                onShowToast(msg)
                footwearPickerProduct = null
            },
            onDismiss = { footwearPickerProduct = null }
        )
    }

    if (showFabricEditor) {
        AddFabricDialog(
            initial = editingFabric,
            categories = db.categories,
            fabricOptions = db.fabricOptions,
            settings = db.settings,
            onSave = { product, regName, defRate, defPerPc ->
                if (editingFabric == null) onAddProduct(product) else onUpdateProduct(product)
                if (regName.isNotBlank()) onAddFabricOption(regName)
                if (defRate != null || defPerPc != null) {
                    onUpdateSettings { s ->
                        s.copy(
                            fabricPrices = if (defRate != null && defRate > 0.0) s.fabricPrices + (regName to defRate) else s.fabricPrices,
                            fabricMetersMap = if (defPerPc != null && defPerPc > 0.0) s.fabricMetersMap + (regName to defPerPc) else s.fabricMetersMap
                        )
                    }
                }
                onShowToast(
                    if (editingFabric == null) {
                        "Added fabric ${product.name} (${product.variants.size} color(s), ${AtelierLogic.formatMeters(product.stockMeters)})"
                    } else {
                        "Updated fabric ${product.name}"
                    }
                )
            },
            onDismiss = { showFabricEditor = false },
            onDelete = editingFabric?.let { fab -> { onDeleteProduct(fab.id) } }
        )
    }

    productPendingDelete?.let { prod ->
        val isFab = AtelierLogic.isFabricRoll(prod)
        AlertDialog(
            onDismissRequest = { productPendingDelete = null },
            title = { Text(if (isFab) "Delete Fabric Roll?" else "Delete Item?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isFab) "Remove \"${prod.name}\" and all its color variations from Stock?"
                    else "Remove \"${prod.name}\" from POS and Stock?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProduct(prod.id)
                        cart.removeAll { it.productId == prod.id }
                        productPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_stock_fabric_button")
                ) {
                    Text("Delete", color = CrimsonError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { productPendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (showAddCategory) {
        CategoryManagerDialog(
            categories = db.categories,
            products = db.products,
            onAddCategory = onAddCategory,
            onUpdateCategory = onUpdateCategory,
            onMoveCategory = onMoveCategory,
            onDeleteCategory = { catId ->
                onDeleteCategory(catId)
                if (selectedCatId == catId) selectedCatId = "ALL"
            },
            onMoveAllFootwearToCategory = onMoveAllFootwearToCategory,
            onDismiss = { showAddCategory = false }
        )
    }

    posActionSale?.let { target ->
        val isRefund = posActionType == "REFUND"
        AlertDialog(
            onDismissRequest = { posActionSale = null },
            title = { Text("${if (isRefund) "Refund" else "Cancel"} Bill · ${target.billNo}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${AtelierLogic.formatMoney(target.totalAmount, db.settings.currency)} · Stock will be restored automatically.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = posActionReason,
                        onValueChange = { posActionReason = it },
                        label = { Text(if (isRefund) "Refund reason" else "Cancel reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (isRefund) onRefundSale(target.id, posActionReason) else onCancelSale(target.id, posActionReason)
                    posActionSale = null
                }) {
                    Text(
                        if (isRefund) "Confirm Refund" else "Confirm Cancel",
                        color = if (isRefund) GoldDark else CrimsonError,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = { TextButton(onClick = { posActionSale = null }) { Text("Keep Bill") } }
        )
    }

    receiptSale?.let { sale ->
        PosReceiptDialog(
            sale = sale,
            settings = db.settings,
            onDismiss = { receiptSale = null }
        )
    }
}

@Composable
private fun PosReceiptDialog(
    sale: RetailSale,
    settings: ShopSettings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var printMode by remember { mutableStateOf("A4") }
    val isThermal = printMode == "THERMAL_80"
    val isClosed = sale.status.equals("Cancelled", true) || sale.status.equals("Refunded", true)
    val taxableNet = (sale.totalAmount - sale.vatAmount).coerceAtLeast(0.0)
    val qrPayload = remember(sale, settings) { PdfPrintEngine.buildPosQrPayload(sale, settings) }
    val barCode = remember(sale) {
        sale.billNo.filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "R-501" }
    }
    val arName = AtelierLogic.shopNameAr(settings)
    val arAddr = AtelierLogic.shopAddressAr(settings)
    val arPhone = AtelierLogic.shopPhoneAr(settings)
    val arTrn = AtelierLogic.toArabicDigits(settings.trn)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 14.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "POS Tax Invoice · ${sale.billNo}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isThermal) "Thermal Roll · 80 mm Printer" else "ISO A4 PDF · 210 × 297 mm",
                            style = MaterialTheme.typography.labelSmall,
                            color = BurnishedGold,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close POS receipt")
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 2-option printer format switcher: A4 Invoice vs Thermal 80mm
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("A4" to "A4 Invoice", "THERMAL_80" to "Thermal 80mm").forEach { (key, lbl) ->
                        val active = printMode == key
                        Surface(
                            onClick = { printMode = key },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) NavyObsidian else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (active) BurnishedGold else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pos_format_$key")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    lbl,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) GoldLight else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .then(
                            if (isThermal) Modifier.fillMaxWidth(0.84f).align(Alignment.CenterHorizontally)
                            else Modifier.fillMaxWidth()
                        )
                        .clip(RoundedCornerShape(if (isThermal) 8.dp else 12.dp))
                        .background(Color.White)
                        .border(1.5.dp, if (isThermal) Color.Black else NavyObsidian, RoundedCornerShape(if (isThermal) 8.dp else 12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isThermal) 4.dp else 6.dp)
                ) {
                    if (isThermal) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.5.dp)
                        ) {
                            ShopLogoImage(
                                settings = settings,
                                contentDescription = settings.name,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(settings.name, fontSize = 13.sp, color = Color.Black, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                            Text(arName, fontSize = 11.sp, color = Color.Black, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            if (settings.address.isNotBlank()) {
                                Text(settings.address, fontSize = 8.sp, color = Color(0xFF1E293B), textAlign = TextAlign.Center, lineHeight = 10.sp)
                            }
                            Text(arAddr, fontSize = 8.2.sp, color = Color.Black, textAlign = TextAlign.Center, lineHeight = 10.5.sp)
                            Text("TRN: ${settings.trn}", fontSize = 8.5.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                            Text("Tel: ${settings.phone}", fontSize = 8.5.sp, color = Color.Black, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFamily)
                            if (arPhone.isNotBlank()) {
                                Text("هاتف: $arPhone", fontSize = 8.8.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color.Black),
                                modifier = Modifier.padding(top = 3.dp)
                            ) {
                                Text(
                                    if (isClosed) sale.status.uppercase() else "TAX INVOICE · فاتورة ضريبية",
                                    fontSize = 8.sp,
                                    color = Color.Black,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ShopLogoImage(
                                settings = settings,
                                contentDescription = settings.name,
                                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(7.dp))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(settings.name, fontSize = 13.5.sp, color = NavyObsidian, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(arName, fontSize = 10.sp, color = GoldDark, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (settings.address.isNotBlank()) {
                                    Text(settings.address, fontSize = 8.sp, color = Color(0xFF64748B), maxLines = 2, lineHeight = 9.5.sp)
                                }
                                Text(arAddr, fontSize = 8.sp, color = Color(0xFF334155), maxLines = 2, lineHeight = 10.sp)
                                Text("TRN: ${settings.trn} · Tel: ${settings.phone}", fontSize = 8.5.sp, color = NavyObsidian, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (arPhone.isNotBlank()) {
                                    Text("هاتف: $arPhone · الرقم الضريبي: $arTrn", fontSize = 8.5.sp, color = NavyObsidian, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isClosed) CrimsonError else NavyObsidian
                            ) {
                                Text(
                                    if (isClosed) sale.status.uppercase() else "TAX INVOICE",
                                    color = GoldLight,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = if (isThermal) Color.Black else Color(0xFFE2E8F0))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("BILL TO / العميل", fontSize = 7.8.sp, fontWeight = FontWeight.Bold, color = if (isThermal) Color.Black else GoldDark)
                            Text(sale.customerName.ifBlank { "Walk-in Client" }, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isThermal) Color.Black else NavyObsidian, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (sale.customerPhone.isNotBlank()) {
                                Text(sale.customerPhone, fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = Color(0xFF475569))
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Date: ${sale.dateIso.take(10)}", fontSize = 8.8.sp, color = if (isThermal) Color.Black else Color(0xFF475569))
                            Text("Mode: ${sale.paymentMode}", fontSize = 9.2.sp, fontWeight = FontWeight.Bold, color = if (isThermal) Color.Black else NavyObsidian)
                            Text("Cashier: ${sale.staffName}", fontSize = 8.2.sp, color = Color(0xFF64748B))
                        }
                    }

                    HorizontalDivider(color = if (isThermal) Color.Black else NavyObsidian, thickness = 1.dp)

                    sale.items.forEachIndexed { idx, line ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${idx + 1}. ${line.name}", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = if (isThermal) Color.Black else NavyObsidian, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val lineSpec = AtelierLogic.formatCartLineSpec(line)
                                Text(
                                    buildList {
                                        if (lineSpec.isNotBlank()) add(lineSpec)
                                        add(line.sku)
                                        add("Qty ${line.qty}")
                                    }.joinToString(" · "),
                                    fontSize = 8.5.sp,
                                    color = Color(0xFF475569)
                                )
                                if (line.note.isNotBlank()) {
                                    Text("Note: ${line.note}", fontSize = 8.sp, color = Color(0xFFD97706))
                                }
                            }
                            DirhamAmountText(
                                amount = line.price * line.qty,
                                currency = settings.currency,
                                color = if (isThermal) Color.Black else NavyObsidian,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = JetBrainsMonoFamily
                            )
                        }
                    }

                    HorizontalDivider(color = if (isThermal) Color.Black else Color(0xFFE2E8F0))

                    val effPaidPrev = if (sale.paidAmount >= 0.0) sale.paidAmount else (sale.totalAmount - sale.dueAmount).coerceAtLeast(0.0)
                    val effDuePrev = sale.dueAmount.coerceAtLeast(0.0)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(if (isThermal) 4.dp else 8.dp))
                            .background(if (isThermal) Color.White else Color(0xFFFBF6EA))
                            .border(1.dp, if (isThermal) Color.Black else BurnishedGold, RoundedCornerShape(if (isThermal) 4.dp else 8.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        PosReceiptSumRow("Subtotal / الفرعي", sale.subtotal, settings.currency)
                        if (sale.discountAmount > 0.0) {
                            PosReceiptSumRow("Discount", sale.discountAmount, settings.currency, prefix = "-", valueColor = if (isThermal) Color.Black else EmeraldSuccess)
                        }
                        if (sale.taxRemoved) {
                            PosReceiptSumRow("Tax (Removed)", 0.0, settings.currency)
                        } else {
                            PosReceiptSumRow("Taxable Net (Excl. VAT)", taxableNet, settings.currency)
                            PosReceiptSumRow("VAT 5% (incl.) / الضريبة", sale.vatAmount, settings.currency)
                        }
                        if (sale.shippingAmount > 0.0) {
                            PosReceiptSumRow("Shipping / التوصيل", sale.shippingAmount, settings.currency)
                        }
                        HorizontalDivider(color = if (isThermal) Color.Black else BurnishedGold, modifier = Modifier.padding(vertical = 2.dp))
                        PosReceiptSumRow(
                            if (isClosed) sale.status.uppercase() else if (effDuePrev > 0.01) "GRAND TOTAL / الإجمالي" else "TOTAL PAID / الإجمالي",
                            sale.totalAmount,
                            settings.currency,
                            bold = true,
                            valueColor = if (isThermal) Color.Black else (if (isClosed) CrimsonError else NavyObsidian)
                        )
                        if (effDuePrev > 0.01) {
                            PosReceiptSumRow("Paid / المدفوع", effPaidPrev, settings.currency, valueColor = if (isThermal) Color.Black else EmeraldSuccess)
                            PosReceiptSumRow("Due / المتبقي", effDuePrev, settings.currency, bold = true, valueColor = if (isThermal) Color.Black else CrimsonError)
                        }
                        if (sale.paymentMode.equals("Cash", true) && sale.cashTendered > 0.0) {
                            PosReceiptSumRow("Cash Tendered", sale.cashTendered, settings.currency)
                            PosReceiptSumRow("Change Due", sale.changeDue, settings.currency, bold = true, valueColor = if (isThermal) Color.Black else EmeraldSuccess)
                        }
                    }
                    if (sale.billNote.isNotBlank()) {
                        Text(
                            "Note: ${sale.billNote}",
                            fontSize = 8.5.sp,
                            color = if (isThermal) Color.Black else GoldDark,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (settings.loyaltyEnabled) {
                        val recEarned = AtelierLogic.calculateEarnedPoints(sale.totalAmount, settings)
                        val recRed = sale.loyaltyPointsRedeemed.coerceAtLeast(0)
                        if (recEarned > 0 || recRed > 0) {
                            Text(
                                "★ Loyalty / نقاط الولاء: " + listOfNotNull(
                                    if (recEarned > 0) "+$recEarned pts" else null,
                                    if (recRed > 0) "-$recRed pts used" else null
                                ).joinToString(" · "),
                                fontSize = 8.2.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isThermal) Color.Black else GoldDark,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = if (isThermal) Arrangement.Center else Arrangement.End
                    ) {
                        RealQrCodeImage(content = qrPayload, size = 46.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        RealBarcode128Image(
                            code = barCode,
                            height = 26.dp,
                            modifier = Modifier.width(122.dp)
                        )
                    }
                    Text(
                        "Thank you · شكراً لتسوقكم معنا",
                        fontSize = 9.sp,
                        color = if (isThermal) Color.Black else Color(0xFF64748B),
                        fontWeight = if (isThermal) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    if (isThermal) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            AtelierLogic.posThermalPolicyLines(settings).forEachIndexed { idx, line ->
                                Text(
                                    line,
                                    fontSize = if (idx == 0) 7.5.sp else 6.8.sp,
                                    fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal,
                                    color = Color.Black,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFF8FAFC))
                                .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                "EXCHANGE & RETURN POLICY · سياسة الاستبدال والاسترجاع (UAE)",
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = NavyObsidian
                            )
                            AtelierLogic.posPolicyLinesEn(settings).forEach { line ->
                                Text(
                                    "• $line",
                                    fontSize = 6.9.sp,
                                    lineHeight = 9.sp,
                                    color = Color(0xFF334155)
                                )
                            }
                            Text(
                                AtelierLogic.posPolicySummaryAr(settings),
                                fontSize = 6.8.sp,
                                lineHeight = 9.5.sp,
                                color = GoldDark
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (isThermal) PdfPrintEngine.printPosReceiptThermal(context, sale, settings)
                            else PdfPrintEngine.printPosReceiptA4(context, sale, settings)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.25f).height(48.dp).testTag("pos_receipt_print_a4_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, tint = GoldLight, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isThermal) "Print 80mm" else "Print A4 PDF", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { PdfPrintEngine.sharePosReceiptPdf(context, sale, settings, thermal = isThermal) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pos_receipt_share_pdf_button")
                    ) {
                        Text(if (isThermal) "Save 80mm" else "Save PDF", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun PosReceiptSumRow(
    label: String,
    amount: Double,
    currency: String,
    prefix: String = "",
    bold: Boolean = false,
    valueColor: Color = NavyObsidian
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontSize = if (bold) 12.5.sp else 11.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) NavyObsidian else Color(0xFF475569)
        )
        DirhamAmountText(
            amount = amount,
            currency = currency,
            prefix = prefix,
            fontSize = if (bold) 13.5.sp else 11.5.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = valueColor,
            fontFamily = JetBrainsMonoFamily
        )
    }
}

@Composable
private fun PosCategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) NavyObsidian else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.height(38.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PosProductGridCard(
    product: ProductItem,
    currency: String,
    qtyInCart: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(if (qtyInCart > 0) 1.5.dp else 1.dp, if (qtyInCart > 0) BurnishedGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            ) {
                ProductPhotoImage(
                    imageBase64 = product.imageBase64,
                    imageKey = product.imageKey,
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (qtyInCart > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NavyObsidian,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            "×$qtyInCart",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldLight,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val isFwCard = AtelierLogic.isFootwearProduct(product)
                val totalPrsCard = if (isFwCard) AtelierLogic.totalFootwearPairs(product) else product.stock
                val fwTopLabel = if (isFwCard) {
                    buildList {
                        if (product.brandName.isNotBlank()) add(product.brandName.trim())
                        if (product.modelNumber.isNotBlank()) add(product.modelNumber.trim())
                    }.joinToString(" · ").ifBlank { product.sku }
                } else product.sku
                Text(
                    text = fwTopLabel,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = if (isFwCard) Color(0xFF4338CA) else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isFwCard) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = 16.sp),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DirhamAmountText(
                        amount = product.price,
                        currency = currency,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldDark
                    )
                    Text(
                        text = if (isFwCard) "$totalPrsCard prs" else "Stock ${product.stock}",
                        fontSize = 11.sp,
                        color = if (totalPrsCard <= (if (isFwCard) 3 else 5)) CrimsonError else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FootwearSizePickerDialog(
    product: ProductItem,
    currency: String,
    cartLines: List<RetailCartLine>,
    onPickSize: (FootwearSizeVariant) -> Unit,
    onDismiss: () -> Unit
) {
    val totalPairs = AtelierLogic.totalFootwearPairs(product)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(22.dp)),
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            border = BorderStroke(1.5.dp, BurnishedGold)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProductPhotoImage(
                        imageBase64 = product.imageBase64,
                        imageKey = product.imageKey,
                        contentDescription = product.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, BurnishedGold.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        val pickerHeader = buildList {
                            if (product.brandName.isNotBlank()) add(product.brandName.trim().uppercase())
                            if (product.modelNumber.isNotBlank()) add("MODEL ${product.modelNumber.trim()}")
                        }.joinToString(" · ").ifBlank { "SELECT SIZE" }
                        Text(
                            pickerHeader,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = JetBrainsMonoFamily,
                            color = Color(0xFF4338CA),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            product.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = NavyObsidian,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DirhamAmountText(
                                amount = product.price,
                                currency = currency,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldDark,
                                fontFamily = JetBrainsMonoFamily
                            )
                            Text(
                                "· $totalPairs pairs left",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close size picker", tint = NavyObsidian)
                    }
                }
                HorizontalDivider(color = Color(0xFFE2E8F0))
                Text(
                    "Choose Footwear Size",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = NavyObsidian
                )
                product.footwearSizes.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { sz ->
                            val inCart = cartLines
                                .filter { it.productId == product.id && it.selectedSizeVariantId == sz.id }
                                .sumOf { it.qty }
                            val available = (sz.stockQty - inCart).coerceAtLeast(0)
                            val disabled = sz.stockQty <= 0
                            Surface(
                                onClick = { if (!disabled) onPickSize(sz) },
                                enabled = !disabled,
                                shape = RoundedCornerShape(14.dp),
                                color = when {
                                    disabled -> Color(0xFFF1F5F9)
                                    inCart > 0 -> Color(0xFFFAF6EC)
                                    else -> Color.White
                                },
                                border = BorderStroke(
                                    if (inCart > 0) 1.5.dp else 1.dp,
                                    when {
                                        disabled -> Color(0xFFE2E8F0)
                                        inCart > 0 -> BurnishedGold
                                        else -> Color(0xFFCBD5E1)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 68.dp)
                                    .testTag("fw_picker_size_${sz.size}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        sz.size,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = if (disabled) Color(0xFF94A3B8) else NavyObsidian
                                    )
                                    if (sz.color.isNotBlank()) {
                                        Text(
                                            sz.color,
                                            fontSize = 9.5.sp,
                                            color = if (disabled) Color(0xFF94A3B8) else Color(0xFF475569),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        when {
                                            disabled -> "Out"
                                            inCart > 0 -> "$available left (×$inCart)"
                                            else -> "${sz.stockQty} prs"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            disabled -> CrimsonError
                                            sz.stockQty == 1 -> GoldDark
                                            else -> EmeraldSuccess
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Cancel", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PosAmountRow(label: String, amount: Double, currency: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        DirhamAmountText(
            amount = amount,
            currency = currency,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

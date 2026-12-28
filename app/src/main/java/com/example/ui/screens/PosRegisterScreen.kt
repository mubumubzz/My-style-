package com.example.ui.screens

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AtelierConstants
import com.example.data.AtelierDatabase
import com.example.data.AtelierLogic
import com.example.data.Category
import com.example.data.PaymentModes
import com.example.data.ProductItem
import com.example.data.RetailCartLine
import com.example.data.RetailSale
import com.example.data.nowIso
import com.example.data.ShopSettings
import com.example.ui.components.AtelierCard
import com.example.ui.components.AtelierDropdown
import com.example.ui.components.BarcodeScannerDialog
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
    onAddCategory: (Category) -> Unit,
    onAddProduct: (ProductItem) -> Unit = {},
    onUpdateProduct: (ProductItem) -> Unit = {},
    onAdjustStock: (String, Int) -> Unit = { _, _ -> },
    onSetStock: (String, Int) -> Unit = { _, _ -> },
    onAdjustMeters: (String, Double) -> Unit = { _, _ -> },
    onSetMeters: (String, Double) -> Unit = { _, _ -> },
    onAdjustVariantMeters: (String, String, Double) -> Unit = { _, _, _ -> },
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
    var paymentMode by remember { mutableStateOf(PaymentModes.CASH) }
    var cashTenderedStr by remember { mutableStateOf("") }
    var splitCashStr by remember { mutableStateOf("") }
    var splitCardStr by remember { mutableStateOf("") }

    val filteredProducts = remember(db.products, search, selectedCatId) {
        val q = search.trim().lowercase()
        db.products.filter { p ->
            val catOk = selectedCatId == "ALL" || p.categoryId == selectedCatId
            val qOk = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.sku.lowercase().contains(q) ||
                p.barcode.lowercase().contains(q)
            catOk && qOk
        }
    }

    fun addToCartWithStatus(p: ProductItem): Pair<String, Boolean> {
        if (p.stock <= 0) {
            val msg = "${p.name} is out of stock"
            onShowToast("$msg.")
            return msg to true
        }
        val idx = cart.indexOfFirst { it.productId == p.id }
        return if (idx >= 0) {
            val existing = cart[idx]
            if (existing.qty >= p.stock) {
                val msg = "Only ${p.stock} left: ${p.name}"
                onShowToast(msg)
                msg to true
            } else {
                val nextQty = existing.qty + 1
                cart[idx] = existing.copy(qty = nextQty)
                "${p.name} (×$nextQty)" to false
            }
        } else {
            cart.add(RetailCartLine(p.id, p.sku, p.name, p.price, 1))
            "Added: ${p.name} (×1)" to false
        }
    }

    fun addToCart(p: ProductItem) {
        addToCartWithStatus(p)
    }

    fun handleBarcodeLookup(raw: String, fromContinuous: Boolean = false) {
        val q = raw.trim().lowercase()
        val match = db.products.find {
            it.barcode.equals(q, ignoreCase = true) ||
                it.sku.equals(q, ignoreCase = true) ||
                it.id.equals(q, ignoreCase = true)
        } ?: db.products.find {
            it.barcode.lowercase().contains(q) || it.sku.lowercase().contains(q) || it.name.lowercase().contains(q)
        }
        if (match != null) {
            if (showStock && !fromContinuous) {
                detailProductId = match.id
                search = ""
                onShowToast("Stock details: ${match.name}")
            } else {
                val (msg, isErr) = addToCartWithStatus(match)
                lastScanMessage = msg
                lastScanIsError = isErr
                lastScanNonce++
                if (!fromContinuous && !isErr) onShowToast("Added ${match.name} to cart!")
                search = ""
            }
        } else {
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

    val discountType = when (discountLabel) {
        "Percent (%)" -> "percent"
        "Fixed (AED)" -> "fixed"
        else -> ""
    }
    val cartCount = cart.sumOf { it.qty }
    val subtotal = cart.sumOf { it.price * it.qty }
    val discountAmt = AtelierLogic.computeDiscount(subtotal, discountType, discountValStr.toDoubleOrNull() ?: 0.0)
    val total = (subtotal - discountAmt).coerceAtLeast(0.0)
    val vat = AtelierLogic.extractIncludedVat(total, db.settings.vatRate)
    val taxableNet = (total - vat).coerceAtLeast(0.0)
    val cashTendered = cashTenderedStr.toDoubleOrNull() ?: total
    val changeDue = (cashTendered - total).coerceAtLeast(0.0)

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
                        onClick = { newCategoryName = ""; showAddCategory = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                            Text("Category", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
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

                    if (showStock) {
                        Surface(
                            onClick = { editingProduct = null; showProductEditor = true },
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
                            Text("• ${line.name} x${line.qty} (${AtelierLogic.formatMoney(line.price * line.qty, db.settings.currency)})", style = MaterialTheme.typography.bodySmall)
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
                        onEdit = { editingProduct = product; showProductEditor = true },
                        onAdjustStock = { delta -> onAdjustStock(product.id, delta) },
                        onAddToCart = { addToCart(product); onShowToast("Added ${product.name} to cart") }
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
                            PosCategoryChip("All Items", selectedCatId == "ALL") { selectedCatId = "ALL" }
                            db.categories.forEach { cat ->
                                PosCategoryChip(cat.name, selectedCatId == cat.id) { selectedCatId = cat.id }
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
                            val qtyInCart = cart.find { it.productId == product.id }?.qty ?: 0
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

    // POS Cart Modal matching screenshot #4
    if (showCartModal) {
        Dialog(
            onDismissRequest = { showCartModal = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .padding(vertical = 14.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "POS Cart ($cartCount)",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest
                        ) {
                            IconButton(onClick = { showCartModal = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close cart", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    HorizontalDivider()

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            placeholder = { Text("Client Name (opt.)", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = { customerPhone = it },
                            placeholder = { Text("Mobile # (opt.)", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (cart.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Tap any item from the catalog to add to cart",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            cart.forEachIndexed { idx, line ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(line.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            MonoText(AtelierLogic.formatMoney(line.price * line.qty, db.settings.currency), fontSize = 12, color = GoldDark)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = {
                                                if (line.qty <= 1) cart.removeAt(idx)
                                                else cart[idx] = line.copy(qty = line.qty - 1)
                                            }) {
                                                Icon(Icons.Default.Remove, contentDescription = "Decrease qty", modifier = Modifier.size(16.dp))
                                            }
                                            Text("${line.qty}", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                                            IconButton(onClick = {
                                                val prod = db.products.find { it.id == line.productId }
                                                if (prod != null) addToCart(prod)
                                            }) {
                                                Icon(Icons.Default.Add, contentDescription = "Increase qty", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    com.example.ui.components.DiscountControl(
                        discountType = if (discountLabel == "No Discount") "None" else discountLabel,
                        discountValueStr = discountValStr,
                        discountAmount = discountAmt,
                        currency = db.settings.currency,
                        onTypeChange = { next ->
                            discountLabel = if (next == "None") "No Discount" else next
                            if (next == "None") discountValStr = ""
                        },
                        onValueChange = { discountValStr = it },
                        testTagPrefix = "pos_discount"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        PosAmountRow("Subtotal", subtotal, db.settings.currency)
                        if (discountAmt > 0) {
                            val dTag = AtelierLogic.formatDiscountTag(discountType, discountValStr.toDoubleOrNull() ?: 0.0)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Discount${if (dTag.isNotEmpty()) " ($dTag)" else ""}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldSuccess
                                )
                                DirhamAmountText(
                                    amount = discountAmt,
                                    currency = db.settings.currency,
                                    prefix = "-",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldSuccess,
                                    fontFamily = JetBrainsMonoFamily
                                )
                            }
                        }
                        PosAmountRow("Taxable Net (Excl. VAT)", taxableNet, db.settings.currency)
                        PosAmountRow("Included 5% UAE VAT", vat, db.settings.currency)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Total", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            DirhamAmountText(
                                amount = total,
                                currency = db.settings.currency,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Segmented Payment Modes bar: Cash | Card | Bank | Split
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                PaymentModes.CASH to "Cash",
                                PaymentModes.CARD to "Card",
                                PaymentModes.BANK_TRANSFER to "Bank",
                                PaymentModes.SPLIT to "Split"
                            ).forEach { (mode, label) ->
                                val sel = paymentMode == mode
                                Surface(
                                    onClick = { paymentMode = mode },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (sel) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent,
                                    modifier = Modifier.weight(1f).height(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            label,
                                            fontSize = 12.sp,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (sel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (paymentMode == PaymentModes.CASH && cart.isNotEmpty()) {
                        OutlinedTextField(
                            value = cashTenderedStr,
                            onValueChange = { cashTenderedStr = it },
                            label = { Text("Cash Tendered (${db.settings.currency})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Change Due: ${AtelierLogic.formatMoney(changeDue, db.settings.currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccess
                        )
                    } else if (paymentMode == PaymentModes.SPLIT && cart.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = splitCashStr,
                                onValueChange = { splitCashStr = it },
                                label = { Text("Cash") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = splitCardStr,
                                onValueChange = { splitCardStr = it },
                                label = { Text("Card") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val cAmt = when (paymentMode) {
                                PaymentModes.CASH -> total
                                PaymentModes.SPLIT -> splitCashStr.toDoubleOrNull() ?: 0.0
                                else -> 0.0
                            }
                            val cardAmt = when (paymentMode) {
                                PaymentModes.CARD -> total
                                PaymentModes.SPLIT -> splitCardStr.toDoubleOrNull() ?: 0.0
                                else -> 0.0
                            }
                            val trAmt = if (paymentMode == PaymentModes.BANK_TRANSFER) total else 0.0
                            val sale = RetailSale(
                                id = AtelierLogic.uid("ret"),
                                billNo = AtelierLogic.formatBillNo(db.settings.posBillPrefix, db.settings.nextRetailBillNumber, "R-"),
                                customerName = customerName.ifBlank { "Walk-in Client" },
                                customerPhone = customerPhone,
                                staffName = activeStaffName,
                                dateIso = nowIso(),
                                items = cart.toList(),
                                subtotal = subtotal,
                                discountType = discountType,
                                discountValue = discountValStr.toDoubleOrNull() ?: 0.0,
                                discountAmount = discountAmt,
                                totalAmount = total,
                                vatAmount = vat,
                                paymentMode = paymentMode,
                                cashAmount = cAmt,
                                cardAmount = cardAmt,
                                transferAmount = trAmt,
                                cashTendered = if (paymentMode == PaymentModes.CASH) cashTendered else cAmt,
                                changeDue = if (paymentMode == PaymentModes.CASH) changeDue else 0.0
                            )
                            onCompleteSale(sale)
                            cart.clear()
                            customerName = ""
                            customerPhone = ""
                            discountLabel = "No Discount"
                            discountValStr = ""
                            showCartModal = false
                            receiptSale = sale
                        },
                        enabled = cart.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NavyObsidian,
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFF94A3B8),
                            disabledContentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("pos_complete_sale_button")
                    ) {
                        Text(
                            "Complete Sale · ${AtelierLogic.formatMoney(total, db.settings.currency)}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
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
                onEdit = {
                    detailProductId = null
                    editingProduct = prod
                    showProductEditor = true
                },
                onAddToCart = {
                    addToCart(prod)
                    onShowToast("Added ${prod.name} to cart")
                },
                onPrintBarcodeLabel = {
                    labelProduct = prod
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
            onSave = { saved ->
                if (editingProduct == null) onAddProduct(saved) else onUpdateProduct(saved)
            },
            onSaveAndPrintLabel = { saved ->
                labelProduct = saved
            },
            onDismiss = { showProductEditor = false }
        )
    }

    if (showAddCategory) {
        AlertDialog(
            onDismissRequest = { showAddCategory = false },
            title = { Text("Add POS Category") },
            text = {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    label = { Text("Category Name") },
                    placeholder = { Text("e.g., Perfumes & Oud") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newCategoryName.isNotBlank()) {
                        onAddCategory(Category(AtelierLogic.uid("cat"), newCategoryName.trim(), "#C5A059"))
                        showAddCategory = false
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddCategory = false }) { Text("Cancel") } }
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
    val isClosed = sale.status.equals("Cancelled", true) || sale.status.equals("Refunded", true)
    val taxableNet = (sale.totalAmount - sale.vatAmount).coerceAtLeast(0.0)
    val qrPayload = remember(sale, settings) { PdfPrintEngine.buildPosQrPayload(sale, settings) }
    val barCode = remember(sale) {
        sale.billNo.filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "R-501" }
    }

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
                            "ISO A4 PDF · 210 × 297 mm",
                            style = MaterialTheme.typography.labelSmall,
                            color = BurnishedGold,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close POS receipt")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.5.dp, NavyObsidian, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                            Text(settings.name, fontSize = 14.sp, color = NavyObsidian, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val arName = settings.nameAr.ifBlank { "ماي ستايل للملابس الرجالية" }
                            Text(arName, fontSize = 10.sp, color = GoldDark, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("TRN: ${settings.trn} · Tel: ${settings.phone}", fontSize = 9.sp, color = Color(0xFF64748B), maxLines = 1, overflow = TextOverflow.Ellipsis)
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

                    HorizontalDivider(color = Color(0xFFE2E8F0))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("BILL TO", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = GoldDark)
                            Text(sale.customerName.ifBlank { "Walk-in Client" }, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = NavyObsidian, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (sale.customerPhone.isNotBlank()) {
                                Text(sale.customerPhone, fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, color = Color(0xFF475569))
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Date: ${sale.dateIso.take(10)}", fontSize = 9.sp, color = Color(0xFF475569))
                            Text("Mode: ${sale.paymentMode}", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                            Text("Cashier: ${sale.staffName}", fontSize = 8.5.sp, color = Color(0xFF64748B))
                        }
                    }

                    HorizontalDivider(color = NavyObsidian, thickness = 1.dp)

                    sale.items.forEachIndexed { idx, line ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${idx + 1}. ${line.name}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = NavyObsidian, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${line.sku} · Qty ${line.qty}", fontSize = 8.8.sp, color = Color(0xFF64748B))
                            }
                            DirhamAmountText(
                                amount = line.price * line.qty,
                                currency = settings.currency,
                                color = NavyObsidian,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = JetBrainsMonoFamily
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFFE2E8F0))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFBF6EA))
                            .border(1.dp, BurnishedGold, RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        PosReceiptSumRow("Subtotal", sale.subtotal, settings.currency)
                        if (sale.discountAmount > 0.0) {
                            PosReceiptSumRow("Discount", sale.discountAmount, settings.currency, prefix = "-", valueColor = EmeraldSuccess)
                        }
                        PosReceiptSumRow("Taxable Net (Excl. VAT)", taxableNet, settings.currency)
                        PosReceiptSumRow("Included 5% UAE VAT", sale.vatAmount, settings.currency)
                        HorizontalDivider(color = BurnishedGold, modifier = Modifier.padding(vertical = 2.dp))
                        PosReceiptSumRow(
                            if (isClosed) sale.status.uppercase() else "TOTAL PAID",
                            sale.totalAmount,
                            settings.currency,
                            bold = true,
                            valueColor = if (isClosed) CrimsonError else NavyObsidian
                        )
                        if (sale.paymentMode.equals("Cash", true) && sale.cashTendered > 0.0) {
                            PosReceiptSumRow("Cash Tendered", sale.cashTendered, settings.currency)
                            PosReceiptSumRow("Change Due", sale.changeDue, settings.currency, bold = true, valueColor = EmeraldSuccess)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.End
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
                        "Thank you for shopping at ${settings.name}",
                        fontSize = 9.sp,
                        color = Color(0xFF64748B),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { PdfPrintEngine.printPosReceiptA4(context, sale, settings) },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.2f).height(48.dp).testTag("pos_receipt_print_a4_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, tint = GoldLight, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Print A4 PDF", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { PdfPrintEngine.sharePosReceiptPdf(context, sale, settings) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pos_receipt_share_pdf_button")
                    ) {
                        Text("Save PDF", fontWeight = FontWeight.SemiBold, maxLines = 1)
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
                Text(
                    text = product.sku,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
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
                        text = "Stock ${product.stock}",
                        fontSize = 11.sp,
                        color = if (product.stock <= 5) CrimsonError else MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

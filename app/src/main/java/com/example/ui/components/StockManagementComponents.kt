package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AtelierLogic
import com.example.data.Category
import com.example.data.ProductItem
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyObsidian
import com.example.util.LogoHelper
import com.example.util.ProductPhotoImage
import com.example.util.RealBarcode128Image
import com.example.util.RealQrCodeImage

@Composable
fun StockValuationSummaryCard(
    products: List<ProductItem>,
    currency: String,
    modifier: Modifier = Modifier
) {
    val totalSkus = products.size
    val totalPieces = products.sumOf { it.stock }
    val totalCostValue = products.sumOf { it.costPrice * it.stock }
    val totalSellValue = products.sumOf { it.price * it.stock }
    val estProfit = totalSellValue - totalCostValue

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NavyObsidian,
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "STOCK VALUATION SUMMARY",
                    color = GoldLight,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF1E293B)
                ) {
                    Text(
                        "$totalSkus SKUs · $totalPieces pcs",
                        color = Color.White,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StockDarkStatBox(
                    label = "TOTAL COST",
                    amount = totalCostValue,
                    currency = currency,
                    valueColor = Color.White,
                    modifier = Modifier.weight(1f)
                )
                StockDarkStatBox(
                    label = "TOTAL SELLING",
                    amount = totalSellValue,
                    currency = currency,
                    valueColor = GoldLight,
                    modifier = Modifier.weight(1f)
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF12263A),
                border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "EST. STOCK PROFIT (SELL − COST)",
                        color = Color(0xFFCBD5E1),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    DirhamAmountText(
                        amount = estProfit,
                        currency = currency,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (estProfit >= 0) Color(0xFF6EE7B7) else Color(0xFFFCA5A5),
                        fontFamily = JetBrainsMonoFamily
                    )
                }
            }
        }
    }
}

@Composable
private fun StockDarkStatBox(
    label: String,
    amount: Double,
    currency: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF1E293B),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
            DirhamAmountText(
                amount = amount,
                currency = currency,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                fontFamily = JetBrainsMonoFamily
            )
        }
    }
}

@Composable
fun StockValuationItemCard(
    product: ProductItem,
    categoryName: String,
    currency: String,
    onOpenDetails: () -> Unit,
    onEdit: () -> Unit,
    onAdjustStock: (Int) -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val costTotal = product.costPrice * product.stock
    val sellTotal = product.price * product.stock
    val profitTotal = sellTotal - costTotal
    val lowStock = product.stock <= 5

    AtelierCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProductPhotoImage(
                imageBase64 = product.imageBase64,
                imageKey = product.imageKey,
                contentDescription = product.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    product.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "$categoryName · ${product.sku} · Code: ${product.barcode}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                text = "${product.stock} pcs",
                background = if (lowStock) CrimsonError.copy(alpha = 0.14f) else EmeraldSoft,
                foreground = if (lowStock) CrimsonError else EmeraldSuccess
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Per-piece and Total Stock Valuation Grid
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StockMiniMetric("COST / PC", product.costPrice, currency, NavyObsidian, Modifier.weight(1f))
                    StockMiniMetric("SELL / PC", product.price, currency, GoldDark, Modifier.weight(1f))
                    StockMiniMetric(
                        "UNIT PROFIT",
                        product.price - product.costPrice,
                        currency,
                        if (product.price >= product.costPrice) EmeraldSuccess else CrimsonError,
                        Modifier.weight(1f)
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StockMiniMetric("COST AMT (${product.stock}×)", costTotal, currency, NavyObsidian, Modifier.weight(1f))
                    StockMiniMetric("SELL AMT (${product.stock}×)", sellTotal, currency, GoldDark, Modifier.weight(1f))
                    StockMiniMetric(
                        "EST. PROFIT",
                        profitTotal,
                        currency,
                        if (profitTotal >= 0) EmeraldSuccess else CrimsonError,
                        Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { onAdjustStock(-1) },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(48.dp).testTag("stock_dec_${product.sku}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease stock", modifier = Modifier.size(18.dp))
                }
            }
            Surface(
                onClick = { onAdjustStock(1) },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(48.dp).testTag("stock_inc_${product.sku}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Add, contentDescription = "Increase stock", modifier = Modifier.size(18.dp))
                }
            }
            Surface(
                onClick = onOpenDetails,
                shape = RoundedCornerShape(10.dp),
                color = NavyObsidian,
                modifier = Modifier.weight(1f).height(48.dp).testTag("stock_details_${product.sku}")
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    Icon(Icons.Default.QrCode2, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("QR / Info", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, maxLines = 1)
                }
            }
            Surface(
                onClick = onEdit,
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.size(48.dp).testTag("stock_edit_${product.sku}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit product", tint = NavyObsidian, modifier = Modifier.size(17.dp))
                }
            }
            Surface(
                onClick = onAddToCart,
                shape = RoundedCornerShape(10.dp),
                color = BurnishedGold,
                modifier = Modifier.size(48.dp).testTag("stock_cart_${product.sku}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.ShoppingBag, contentDescription = "Add to POS cart", tint = Color.White, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}

@Composable
private fun StockMiniMetric(
    label: String,
    amount: Double,
    currency: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        DirhamAmountText(
            amount = amount,
            currency = currency,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            fontFamily = JetBrainsMonoFamily
        )
    }
}

@Composable
fun StockDetailsDialog(
    product: ProductItem,
    categoryName: String,
    currency: String,
    onAdjustStock: (Int) -> Unit,
    onSetStock: (Int) -> Unit,
    onEdit: () -> Unit,
    onAddToCart: () -> Unit,
    onPrintBarcodeLabel: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var manualStockStr by remember(product.id, product.stock) { mutableStateOf(product.stock.toString()) }
    val costTotal = product.costPrice * product.stock
    val sellTotal = product.price * product.stock
    val unitProfit = product.price - product.costPrice
    val totalProfit = sellTotal - costTotal
    val qrPayload = "SKU:${product.sku}|CODE:${product.barcode}|NAME:${product.name}|COST:${product.costPrice}|SELL:${product.price}|QTY:${product.stock}"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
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
                        Text("STOCK DETAILS", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = GoldDark, letterSpacing = 0.6.sp)
                        Text(product.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                        Text("$categoryName · SKU: ${product.sku}", fontSize = 11.sp, color = Color(0xFF64748B), fontFamily = JetBrainsMonoFamily)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("stock_details_close_button")) {
                        Icon(Icons.Default.Close, contentDescription = "Close stock details", tint = NavyObsidian)
                    }
                }

                // QR + Code-128B Barcode Box
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFAF8F3),
                    border = BorderStroke(1.dp, Color(0xFFD9D1C0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RealQrCodeImage(content = qrPayload, size = 82.dp)
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            RealBarcode128Image(
                                code = product.barcode.ifBlank { product.sku },
                                height = 56.dp,
                                thicknessLevel = 3,
                                showLabel = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Prominent Print Barcode Label button (bold thermal / A4)
                Button(
                    onClick = onPrintBarcodeLabel,
                    colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = GoldLight),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("stock_modal_print_barcode_button")
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Print Bold Barcode Label (${product.stock} pcs)", fontWeight = FontWeight.Bold)
                }

                // Valuation Numbers
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StockDetailRow("Cost Price (per pc)", product.costPrice, currency, NavyObsidian)
                        StockDetailRow("Selling Price (per pc)", product.price, currency, GoldDark, bold = true)
                        StockDetailRow("Unit Profit", unitProfit, currency, if (unitProfit >= 0) EmeraldSuccess else CrimsonError)
                        HorizontalDivider(color = Color(0xFFCBD5E1))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Available Stock", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                            StatusPill(
                                "${product.stock} pcs",
                                if (product.stock <= 5) CrimsonError.copy(alpha = 0.14f) else EmeraldSoft,
                                if (product.stock <= 5) CrimsonError else EmeraldSuccess
                            )
                        }
                        StockDetailRow("Total Cost Amount (${product.stock}×)", costTotal, currency, NavyObsidian, bold = true)
                        StockDetailRow("Total Selling Amount (${product.stock}×)", sellTotal, currency, GoldDark, bold = true)
                        StockDetailRow("Est. Stock Profit", totalProfit, currency, if (totalProfit >= 0) EmeraldSuccess else CrimsonError, bold = true)
                    }
                }

                // Quick Stock Adjust Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { onAdjustStock(-1) },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF1F5F9),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier.size(48.dp).testTag("stock_modal_dec_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease stock", tint = NavyObsidian)
                        }
                    }
                    OutlinedTextField(
                        value = manualStockStr,
                        onValueChange = { manualStockStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Set Qty", fontSize = 11.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val parsed = manualStockStr.toIntOrNull()
                            if (parsed != null) onSetStock(parsed)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = GoldLight),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("stock_modal_set_button")
                    ) {
                        Text("Set", fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        onClick = { onAdjustStock(1) },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF1F5F9),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier.size(48.dp).testTag("stock_modal_inc_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Add, contentDescription = "Increase stock", tint = NavyObsidian)
                        }
                    }
                }

                // Primary Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onEdit,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("stock_modal_edit_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Item", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onAddToCart(); onDismiss() },
                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.1f).height(48.dp).testTag("stock_modal_add_cart_button")
                    ) {
                        Icon(Icons.Default.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add to Cart", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StockDetailRow(
    label: String,
    amount: Double,
    currency: String,
    color: Color,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = if (bold) NavyObsidian else Color(0xFF475569))
        DirhamAmountText(
            amount = amount,
            currency = currency,
            fontSize = if (bold) 13.sp else 12.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = color,
            fontFamily = JetBrainsMonoFamily
        )
    }
}

@Composable
fun ProductEditorDialog(
    initial: ProductItem?,
    categories: List<Category>,
    onSave: (ProductItem) -> Unit,
    onSaveAndPrintLabel: ((ProductItem) -> Unit)? = null,
    branchBadge: String? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isEdit = initial != null
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var sku by remember(initial) { mutableStateOf(initial?.sku ?: "SKU-${(100..999).random()}") }
    var barcode by remember(initial) { mutableStateOf(initial?.barcode ?: "629${(100000..999999).random()}") }
    var costStr by remember(initial) { mutableStateOf(initial?.costPrice?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "") }
    var priceStr by remember(initial) { mutableStateOf(initial?.price?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "") }
    var stockStr by remember(initial) { mutableStateOf(initial?.stock?.toString() ?: "0") }
    var selectedCatId by remember(initial, categories) { mutableStateOf(initial?.categoryId ?: categories.firstOrNull()?.id.orEmpty()) }
    var description by remember(initial) { mutableStateOf(initial?.description ?: "") }
    var imageBase64 by remember(initial) { mutableStateOf(initial?.imageBase64 ?: "") }
    var photoError by remember(initial) { mutableStateOf<String?>(null) }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    var scannedBarcodeNote by remember(initial) { mutableStateOf<String?>(null) }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = LogoHelper.encodePickedProductPhotoToDataUrl(context, uri)
            if (encoded != null) {
                imageBase64 = encoded
                photoError = null
            } else {
                photoError = "Could not load selected image. Try another photo."
            }
        }
    }

    val selectedCatName = categories.find { it.id == selectedCatId }?.name ?: "Select category"
    val previewCost = costStr.toDoubleOrNull() ?: 0.0
    val previewPrice = priceStr.toDoubleOrNull() ?: 0.0
    val previewStock = stockStr.toIntOrNull() ?: 0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(22.dp)),
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            border = BorderStroke(1.5.dp, NavyObsidian)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isEdit) "Edit Stock Item" else "Add New Stock Item",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = NavyObsidian
                        )
                        if (!branchBadge.isNullOrBlank()) {
                            Text(
                                "Branch: $branchBadge",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldDark
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close editor")
                    }
                }
                // Product Photo Upload & Preview Row (Zero-permission Android Photo Picker)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFAF8F3),
                    border = BorderStroke(1.dp, Color(0xFFD9D1C0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .border(1.dp, if (imageBase64.isNotBlank()) BurnishedGold else Color(0xFFCBD5E1), RoundedCornerShape(12.dp))
                                .clickable {
                                    pickPhotoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("product_editor_photo_preview")
                        ) {
                            ProductPhotoImage(
                                imageBase64 = imageBase64,
                                imageKey = initial?.imageKey ?: "accessories_bisht",
                                contentDescription = "Product photo preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (imageBase64.isNotBlank()) "Custom Product Photo" else "Product Photo",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = NavyObsidian
                            )
                            Text(
                                text = photoError ?: if (imageBase64.isNotBlank()) "Ready — synced to POS & Stock" else "Upload an image for POS & Stock",
                                fontSize = 10.5.sp,
                                color = if (photoError != null) CrimsonError else Color(0xFF64748B),
                                maxLines = 2
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = {
                                        pickPhotoLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = Color.White),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp).testTag("product_editor_upload_photo_button")
                                ) {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (imageBase64.isNotBlank()) "Change" else "Upload Photo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                if (imageBase64.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { imageBase64 = ""; photoError = null },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(48.dp).testTag("product_editor_remove_photo_button")
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove photo", tint = CrimsonError, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("product_editor_name")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = sku,
                        onValueChange = { sku = it },
                        label = { Text("SKU") },
                        singleLine = true,
                        modifier = Modifier.weight(0.95f).testTag("product_editor_sku")
                    )
                    OutlinedTextField(
                        value = barcode,
                        onValueChange = {
                            barcode = it
                            scannedBarcodeNote = null
                        },
                        label = { Text("Barcode") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(
                                onClick = { showBarcodeScanner = true },
                                modifier = Modifier.testTag("product_editor_scan_barcode_icon")
                            ) {
                                Icon(
                                    Icons.Default.QrCodeScanner,
                                    contentDescription = "Scan barcode or QR",
                                    tint = GoldDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        modifier = Modifier.weight(1.35f).testTag("product_editor_barcode")
                    )
                }
                OutlinedButton(
                    onClick = { showBarcodeScanner = true },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BurnishedGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("product_editor_scan_barcode_button")
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = GoldDark, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = scannedBarcodeNote ?: "Scan Product Barcode / QR",
                        color = if (scannedBarcodeNote != null) EmeraldSuccess else NavyObsidian,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (categories.isNotEmpty()) {
                    AtelierDropdown(
                        value = selectedCatName,
                        options = categories.map { it.name },
                        onSelect = { lbl ->
                            categories.find { it.name == lbl }?.let { selectedCatId = it.id }
                        },
                        prefix = "Category: "
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = costStr,
                        onValueChange = { costStr = it },
                        label = { Text("Cost Price") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("product_editor_cost")
                    )
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it },
                        label = { Text("Sell Price *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("product_editor_price")
                    )
                    OutlinedTextField(
                        value = stockStr,
                        onValueChange = { stockStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Qty (pcs)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f).testTag("product_editor_stock")
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFAF8F3),
                    border = BorderStroke(1.dp, Color(0xFFD9D1C0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("TOTAL COST", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            DirhamAmountText(amount = previewCost * previewStock, currency = "AED", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NavyObsidian, fontFamily = JetBrainsMonoFamily)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("TOTAL SELLING", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            DirhamAmountText(amount = previewPrice * previewStock, currency = "AED", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GoldDark, fontFamily = JetBrainsMonoFamily)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("EST. PROFIT", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            DirhamAmountText(amount = (previewPrice - previewCost) * previewStock, currency = "AED", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EmeraldSuccess, fontFamily = JetBrainsMonoFamily)
                        }
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (name.isBlank()) return@Button
                            val saved = ProductItem(
                                id = initial?.id ?: AtelierLogic.uid("pr"),
                                sku = sku.trim().ifBlank { "SKU-${System.currentTimeMillis() % 10000}" },
                                barcode = barcode.trim().ifBlank { sku.trim().ifBlank { "629${System.currentTimeMillis() % 1000000}" } },
                                name = name.trim(),
                                categoryId = selectedCatId,
                                kind = initial?.kind ?: "retail",
                                style = initial?.style,
                                fabric = initial?.fabric,
                                price = (priceStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                costPrice = (costStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                stock = (stockStr.toIntOrNull() ?: 0).coerceAtLeast(0),
                                imageKey = initial?.imageKey ?: "accessories_bisht",
                                description = description.trim(),
                                imageBase64 = imageBase64
                            )
                            onSave(saved)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = GoldLight),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.2f).height(48.dp).testTag("product_editor_save_button")
                    ) {
                        Text(if (isEdit) "Save Changes" else "Add to Stock", fontWeight = FontWeight.Bold)
                    }
                }
                if (onSaveAndPrintLabel != null) {
                    OutlinedButton(
                        onClick = {
                            if (name.isBlank()) return@OutlinedButton
                            val saved = ProductItem(
                                id = initial?.id ?: AtelierLogic.uid("pr"),
                                sku = sku.trim().ifBlank { "SKU-${System.currentTimeMillis() % 10000}" },
                                barcode = barcode.trim().ifBlank { sku.trim().ifBlank { "629${System.currentTimeMillis() % 1000000}" } },
                                name = name.trim(),
                                categoryId = selectedCatId,
                                kind = initial?.kind ?: "retail",
                                style = initial?.style,
                                fabric = initial?.fabric,
                                price = (priceStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                costPrice = (costStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                stock = (stockStr.toIntOrNull() ?: 0).coerceAtLeast(0),
                                imageKey = initial?.imageKey ?: "accessories_bisht",
                                description = description.trim(),
                                imageBase64 = imageBase64
                            )
                            onSave(saved)
                            onDismiss()
                            onSaveAndPrintLabel(saved)
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BurnishedGold),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("product_editor_save_print_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldDark)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save & Print Bold Barcode Label", fontWeight = FontWeight.Bold, color = NavyObsidian)
                    }
                }
            }
        }
    }

    if (showBarcodeScanner) {
        BarcodeScannerDialog(
            title = "Scan Product Barcode / QR",
            hint = "Point camera at the item's barcode (EAN-13, UPC, Code 128, QR) or enter manually.",
            onResult = { raw ->
                showBarcodeScanner = false
                val cleaned = raw.trim()
                if (cleaned.isNotBlank()) {
                    val kv = mutableMapOf<String, String>()
                    if (cleaned.contains("|") && cleaned.contains(":")) {
                        cleaned.split("|").forEach { seg ->
                            val idx = seg.indexOf(':')
                            if (idx > 0) {
                                kv[seg.substring(0, idx).trim().uppercase()] = seg.substring(idx + 1).trim()
                            }
                        }
                    }
                    val extractedCode = kv["CODE"]?.takeIf { it.isNotBlank() }
                        ?: kv["SKU"]?.takeIf { it.isNotBlank() }
                        ?: cleaned
                    barcode = extractedCode
                    if (name.isBlank() && !kv["NAME"].isNullOrBlank()) name = kv["NAME"].orEmpty()
                    if (costStr.isBlank() && !kv["COST"].isNullOrBlank()) costStr = kv["COST"].orEmpty()
                    if (priceStr.isBlank() && !kv["SELL"].isNullOrBlank()) priceStr = kv["SELL"].orEmpty()
                    scannedBarcodeNote = "Scanned: $extractedCode"
                }
            },
            onDismiss = { showBarcodeScanner = false }
        )
    }
}

package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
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
import com.example.data.AtelierConstants
import com.example.data.AtelierLogic
import com.example.data.Category
import com.example.data.FabricVariant
import com.example.data.FootwearSizeVariant
import com.example.data.ProductItem
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyObsidian
import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.material.icons.filled.CameraAlt
import androidx.core.content.ContextCompat
import com.example.util.FabricVariantIcon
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
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    stdMeters: Double = 3.5,
    u48Meters: Double = 3.0
) {
    val isFabric = AtelierLogic.isFabricRoll(product)
    val isFootwear = AtelierLogic.isFootwearProduct(product)
    val totalM = AtelierLogic.totalFabricMeters(product)
    val totalPairs = if (isFootwear) AtelierLogic.totalFootwearPairs(product) else product.stock
    val effectiveQty = if (isFabric) totalM else totalPairs.toDouble()
    val costTotal = product.costPrice * effectiveQty
    val sellTotal = product.price * effectiveQty
    val profitTotal = sellTotal - costTotal
    val stdPcs = if (isFabric) AtelierLogic.stitchablePiecesForProduct(product, stdMeters) else totalPairs
    val u48Pcs = if (isFabric) AtelierLogic.stitchablePiecesForProduct(product, u48Meters) else 0
    val lowStock = if (isFabric) stdPcs <= 2 else if (isFootwear) totalPairs <= 3 else totalPairs <= 5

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
                    when {
                        isFabric -> {
                            val vTag = if (product.variants.isNotEmpty()) " · ${product.variants.size} colors" else ""
                            "Fabric · ${product.fabric?.takeIf { it.isNotBlank() } ?: product.sku}$vTag"
                        }
                        isFootwear -> {
                            val parts = buildList {
                                if (product.brandName.isNotBlank()) add(product.brandName.trim())
                                if (product.modelNumber.isNotBlank()) add("Model ${product.modelNumber.trim()}")
                                if (isEmpty()) add(product.sku)
                                if (product.footwearSizes.isNotEmpty()) add("${product.footwearSizes.size} sizes")
                            }
                            "Footwear · ${parts.joinToString(" · ")}"
                        }
                        else -> "$categoryName · ${product.sku} · Code: ${product.barcode}"
                    },
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isFabric) {
                    val rollPerPc = if (product.perPieceMeters > 0.0) product.perPieceMeters else stdMeters
                    Text(
                        "Can stitch: ~$stdPcs pcs (${AtelierLogic.formatMeters(rollPerPc)}) · ~$u48Pcs pcs (<48\", ${AtelierLogic.formatMeters(u48Meters)})",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (lowStock) CrimsonError else GoldDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (product.bespokeRate > 0.0) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Order Rate:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                            DirhamAmountText(
                                amount = product.bespokeRate,
                                currency = currency,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = GoldDark
                            )
                            Text("/ pc", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                StatusPill(
                    text = when {
                        isFabric -> AtelierLogic.formatMeters(totalM)
                        isFootwear -> "$totalPairs prs"
                        else -> "${product.stock} pcs"
                    },
                    background = if (lowStock) CrimsonError.copy(alpha = 0.14f) else if (isFabric) Color(0xFFFAF6EC) else if (isFootwear) Color(0xFFEEF2FF) else EmeraldSoft,
                    foreground = if (lowStock) CrimsonError else if (isFabric) GoldDark else if (isFootwear) Color(0xFF4338CA) else EmeraldSuccess
                )
                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("stock_delete_${product.sku}")
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Delete ${product.name}",
                            tint = CrimsonError,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
        if (isFabric && product.variants.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                product.variants.forEach { v ->
                    val vPcs = AtelierLogic.stitchablePieces(v.stockMeters, stdMeters)
                    val vLow = v.stockMeters + 1e-6 < stdMeters
                    val dotCol = runCatching { Color(android.graphics.Color.parseColor(v.colorHex)) }.getOrDefault(Color.White)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (vLow) Color(0xFFFEF2F2) else Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, if (vLow) CrimsonError.copy(alpha = 0.45f) else Color(0xFFCBD5E1))
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 4.dp, end = 8.dp, top = 3.dp, bottom = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            FabricVariantIcon(
                                imageBase64 = v.imageBase64,
                                colorHex = v.colorHex,
                                contentDescription = "Color #${v.number} ${v.colorName}",
                                shape = CircleShape,
                                borderColor = Color(0xFF94A3B8),
                                borderWidth = 1.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                "#${v.number}${if (v.colorName.isNotBlank()) " ${v.colorName.substringAfterLast(" ")}" else ""} · ${AtelierLogic.formatMeters(v.stockMeters)} (${vPcs}p)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (vLow) CrimsonError else NavyObsidian,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        if (isFootwear && product.footwearSizes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                product.footwearSizes.forEach { sz ->
                    val szOut = sz.stockQty <= 0
                    val szLow = sz.stockQty == 1
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = when {
                            szOut -> Color(0xFFFEF2F2)
                            szLow -> Color(0xFFFFFBEB)
                            else -> Color(0xFFF8FAFC)
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                szOut -> CrimsonError.copy(alpha = 0.5f)
                                szLow -> GoldDark.copy(alpha = 0.55f)
                                else -> Color(0xFFCBD5E1)
                            }
                        )
                    ) {
                        Text(
                            "${sz.size}: ${sz.stockQty}${if (sz.color.isNotBlank()) " · ${sz.color.take(8)}" else ""}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFamily,
                            color = if (szOut) CrimsonError else if (szLow) GoldDark else NavyObsidian,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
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
                    StockMiniMetric(if (isFootwear) "COST / PR" else "COST / PC", product.costPrice, currency, NavyObsidian, Modifier.weight(1f))
                    StockMiniMetric(if (isFootwear) "SELL / PR" else "SELL / PC", product.price, currency, GoldDark, Modifier.weight(1f))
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
                    val qtyBadge = if (isFabric) AtelierLogic.formatMeters(totalM) else if (isFootwear) "$totalPairs prs" else "${product.stock}×"
                    StockMiniMetric("COST AMT ($qtyBadge)", costTotal, currency, NavyObsidian, Modifier.weight(1f))
                    StockMiniMetric("SELL AMT ($qtyBadge)", sellTotal, currency, GoldDark, Modifier.weight(1f))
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
            if (!isFootwear) {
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
            if (!isFabric) {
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
    stdMeters: Double = 3.5,
    u48Meters: Double = 3.0,
    onAdjustMeters: (Double) -> Unit = {},
    onSetMeters: (Double) -> Unit = {},
    onAdjustVariantMeters: (String, Double) -> Unit = { _, _ -> },
    onAdjustFootwearSizeQty: (String, String, Int) -> Unit = { _, _, _ -> },
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isFabric = AtelierLogic.isFabricRoll(product)
    val isFootwear = AtelierLogic.isFootwearProduct(product)
    val hasVariants = isFabric && product.variants.isNotEmpty()
    val hasFootwearSizes = isFootwear && product.footwearSizes.isNotEmpty()
    val totalM = AtelierLogic.totalFabricMeters(product)
    val totalPairs = if (isFootwear) AtelierLogic.totalFootwearPairs(product) else product.stock
    var manualStockStr by remember(product.id, product.stock) { mutableStateOf(product.stock.toString()) }
    var manualMetersStr by remember(product.id, totalM) {
        mutableStateOf(
            if (totalM % 1.0 == 0.0) totalM.toInt().toString()
            else totalM.toString()
        )
    }
    val stdPcs = if (isFabric) AtelierLogic.stitchablePiecesForProduct(product, stdMeters) else totalPairs
    val u48Pcs = if (isFabric) AtelierLogic.stitchablePiecesForProduct(product, u48Meters) else 0
    val effectiveQty = if (isFabric) totalM else totalPairs.toDouble()
    val costTotal = product.costPrice * effectiveQty
    val sellTotal = product.price * effectiveQty
    val unitProfit = product.price - product.costPrice
    val totalProfit = sellTotal - costTotal
    val qrPayload = "SKU:${product.sku}|CODE:${product.barcode}|${if (product.brandName.isNotBlank()) "BRAND:${product.brandName}|" else ""}${if (product.modelNumber.isNotBlank()) "MODEL:${product.modelNumber}|" else ""}NAME:${product.name}|COST:${product.costPrice}|SELL:${product.price}|QTY:${if (isFabric) AtelierLogic.formatMeters(totalM) else totalPairs}"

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
                        Text(
                            if (isFootwear) "FOOTWEAR STOCK DETAILS" else "STOCK DETAILS",
                            fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = GoldDark, letterSpacing = 0.6.sp
                        )
                        Text(product.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                        Text(
                            buildList {
                                add(categoryName)
                                if (product.brandName.isNotBlank()) add("Brand: ${product.brandName}")
                                if (product.modelNumber.isNotBlank()) add("Model: ${product.modelNumber}")
                                add("SKU: ${product.sku}")
                            }.joinToString(" · "),
                            fontSize = 11.sp, color = Color(0xFF64748B), fontFamily = JetBrainsMonoFamily
                        )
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
                            Text(if (isFabric) "Available Fabric" else if (isFootwear) "Available Footwear" else "Available Stock", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                            StatusPill(
                                if (isFabric) AtelierLogic.formatMeters(totalM) else if (isFootwear) "$totalPairs prs" else "${product.stock} pcs",
                                if ((isFabric && stdPcs <= 2) || (isFootwear && totalPairs <= 3) || (!isFabric && !isFootwear && product.stock <= 5)) CrimsonError.copy(alpha = 0.14f) else EmeraldSoft,
                                if ((isFabric && stdPcs <= 2) || (isFootwear && totalPairs <= 3) || (!isFabric && !isFootwear && product.stock <= 5)) CrimsonError else EmeraldSuccess
                            )
                        }
                        if (isFabric) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFAF6EC),
                                border = BorderStroke(1.dp, Color(0xFFE7CFA0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Can stitch ~$stdPcs pcs (${AtelierLogic.formatMeters(stdMeters)}/pc) · ~$u48Pcs pcs (<48\", ${AtelierLogic.formatMeters(u48Meters)}/pc)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GoldDark,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                        StockDetailRow(if (isFabric) "Total Cost (${AtelierLogic.formatMeters(totalM)})" else "Total Cost Amount (${product.stock}×)", costTotal, currency, NavyObsidian, bold = true)
                        StockDetailRow(if (isFabric) "Total Sell Value" else "Total Selling Amount (${product.stock}×)", sellTotal, currency, GoldDark, bold = true)
                        StockDetailRow("Est. Stock Profit", totalProfit, currency, if (totalProfit >= 0) EmeraldSuccess else CrimsonError, bold = true)
                    }
                }

                if (hasVariants) {
                    Text(
                        "COLOR VARIANTS (${product.variants.size})",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GoldDark
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        product.variants.forEach { v ->
                            val effPerPc = if (v.perPieceMeters > 0.0) v.perPieceMeters else if (product.perPieceMeters > 0.0) product.perPieceMeters else stdMeters
                            val vStd = AtelierLogic.stitchablePieces(v.stockMeters, effPerPc)
                            val vU48 = AtelierLogic.stitchablePieces(v.stockMeters, u48Meters)
                            val vLow = v.stockMeters + 1e-6 < effPerPc
                            val dotCol = runCatching { Color(android.graphics.Color.parseColor(v.colorHex)) }.getOrDefault(Color.White)
                            val effRate = if (v.orderRate > 0.0) v.orderRate else product.bespokeRate
                            var addIncomingStr by remember(v.id) { mutableStateOf("") }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (vLow) Color(0xFFFEF2F2) else Color.White,
                                border = BorderStroke(1.dp, if (vLow) CrimsonError.copy(alpha = 0.45f) else Color(0xFFCBD5E1)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                            FabricVariantIcon(
                                                imageBase64 = v.imageBase64,
                                                colorHex = v.colorHex,
                                                contentDescription = "Color #${v.number} ${v.colorName} fabric photo",
                                                shape = RoundedCornerShape(10.dp),
                                                borderColor = if (v.imageBase64.isNotBlank()) BurnishedGold else Color(0xFF64748B),
                                                borderWidth = 1.2.dp,
                                                modifier = Modifier.size(42.dp)
                                            )
                                            Column {
                                                Text(
                                                    "#${v.number}${if (v.colorName.isNotBlank()) " · ${v.colorName}" else ""}${if (v.widthLabel.isNotBlank()) " (${v.widthLabel})" else ""}",
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = NavyObsidian
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(
                                                        "~$vStd pcs (${AtelierLogic.formatMeters(effPerPc)}/pc) · ~$vU48 (<48\")",
                                                        fontSize = 10.sp,
                                                        color = if (vLow) CrimsonError else Color(0xFF64748B)
                                                    )
                                                    if (effRate > 0.0) {
                                                        DirhamAmountText(
                                                            amount = effRate,
                                                            currency = currency,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = GoldDark
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        StatusPill(
                                            AtelierLogic.formatMeters(v.stockMeters),
                                            if (vLow) CrimsonError.copy(alpha = 0.14f) else EmeraldSoft,
                                            if (vLow) CrimsonError else EmeraldSuccess
                                        )
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(-effPerPc to "-${AtelierLogic.formatMeters(effPerPc)}", effPerPc to "+${AtelierLogic.formatMeters(effPerPc)}", 10.0 to "+10m", 25.0 to "+25m").forEach { (delta, lbl) ->
                                            OutlinedButton(
                                                onClick = { onAdjustVariantMeters(v.id, delta) },
                                                shape = RoundedCornerShape(9.dp),
                                                contentPadding = PaddingValues(horizontal = 4.dp),
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Text(lbl, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = if (delta < 0) CrimsonError else EmeraldSuccess, maxLines = 1)
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = addIncomingStr,
                                            onValueChange = { addIncomingStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                            label = { Text("Add incoming stock (m)", fontSize = 10.sp) },
                                            placeholder = { Text("e.g. 22.5", fontSize = 11.sp) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Button(
                                            onClick = {
                                                val addM = addIncomingStr.toDoubleOrNull() ?: 0.0
                                                if (addM > 0.0) {
                                                    onAdjustVariantMeters(v.id, addM)
                                                    addIncomingStr = ""
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = GoldLight),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(48.dp).testTag("variant_add_stock_${v.number}")
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Add (m)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (isFabric) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(-stdMeters to "-${AtelierLogic.formatMeters(stdMeters)}", -u48Meters to "-${AtelierLogic.formatMeters(u48Meters)}", stdMeters to "+${AtelierLogic.formatMeters(stdMeters)}", 10.0 to "+10m").forEach { (delta, lbl) ->
                            OutlinedButton(
                                onClick = { onAdjustMeters(delta) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (delta < 0) CrimsonError else EmeraldSuccess, maxLines = 1)
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = manualMetersStr,
                            onValueChange = { manualMetersStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Set Meters (m)", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val parsed = manualMetersStr.toDoubleOrNull()
                                if (parsed != null) onSetMeters(parsed)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = GoldLight),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp).testTag("stock_modal_set_meters_button")
                        ) { Text("Set (m)", fontWeight = FontWeight.Bold) }
                    }
                } else if (hasFootwearSizes) {
                    Text(
                        "FOOTWEAR SIZE STOCK MATRIX (${product.footwearSizes.size} sizes · $totalPairs pairs)",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GoldDark
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        product.footwearSizes.forEach { sz ->
                            val szOut = sz.stockQty <= 0
                            val szLow = sz.stockQty == 1
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    szOut -> Color(0xFFFEF2F2)
                                    szLow -> Color(0xFFFFFBEB)
                                    else -> Color.White
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        szOut -> CrimsonError.copy(alpha = 0.5f)
                                        szLow -> BurnishedGold
                                        else -> Color(0xFFCBD5E1)
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (szOut) CrimsonError.copy(alpha = 0.14f) else NavyObsidian,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                sz.size,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = JetBrainsMonoFamily,
                                                color = if (szOut) CrimsonError else GoldLight
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            buildList {
                                                add("Size ${sz.size}")
                                                if (sz.color.isNotBlank()) add(sz.color)
                                            }.joinToString(" · "),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = NavyObsidian,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            when {
                                                sz.barcode.isNotBlank() -> "Code: ${sz.barcode}"
                                                szOut -> "Out of stock"
                                                szLow -> "Low stock (1 pair)"
                                                else -> "In stock"
                                            },
                                            fontSize = 10.sp,
                                            fontFamily = if (sz.barcode.isNotBlank()) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                            color = if (szOut) CrimsonError else if (szLow) GoldDark else Color(0xFF64748B),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        onClick = { onAdjustFootwearSizeQty(sz.id, sz.size, -1) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFF1F5F9),
                                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                        modifier = Modifier.size(48.dp).testTag("fw_sz_dec_${sz.size}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Remove, contentDescription = "Decrease size ${sz.size}", tint = NavyObsidian, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Text(
                                        "${sz.stockQty}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = if (szOut) CrimsonError else NavyObsidian,
                                        modifier = Modifier.padding(horizontal = 2.dp)
                                    )
                                    Surface(
                                        onClick = { onAdjustFootwearSizeQty(sz.id, sz.size, 1) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFF1F5F9),
                                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                        modifier = Modifier.size(48.dp).testTag("fw_sz_inc_${sz.size}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Add, contentDescription = "Increase size ${sz.size}", tint = NavyObsidian, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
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
                        Text(if (isFabric) "Edit Fabric & Photos" else "Edit Item", fontWeight = FontWeight.Bold)
                    }
                    if (!isFabric) {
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
                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        border = BorderStroke(1.dp, CrimsonError),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("stock_modal_delete_button")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isFabric) "Delete Fabric Roll" else "Delete Item", color = CrimsonError, fontWeight = FontWeight.Bold)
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
    onDelete: (() -> Unit)? = null,
    branchBadge: String? = null,
    fabricOptions: List<String> = emptyList(),
    stdMeters: Double = 3.5,
    u48Meters: Double = 3.0,
    initialIsFootwear: Boolean = false,
    existingBrands: List<String> = emptyList(),
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isEdit = initial != null
    var confirmDeleteItem by remember { mutableStateOf(false) }
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var brandName by remember(initial) { mutableStateOf(initial?.brandName ?: "") }
    var modelNumber by remember(initial) { mutableStateOf(initial?.modelNumber ?: "") }
    var sku by remember(initial) { mutableStateOf(initial?.sku ?: "SKU-${(100..999).random()}") }
    var barcode by remember(initial) { mutableStateOf(initial?.barcode ?: "629${(100000..999999).random()}") }
    var costStr by remember(initial) { mutableStateOf(initial?.costPrice?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "") }
    var priceStr by remember(initial) { mutableStateOf(initial?.price?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "") }
    var stockStr by remember(initial) { mutableStateOf(initial?.stock?.toString() ?: "0") }
    var isFabricMeters by remember(initial) { mutableStateOf(initial?.let { AtelierLogic.isFabricRoll(it) } ?: false) }
    var isFootwearMode by remember(initial, initialIsFootwear) {
        mutableStateOf(
            initial?.let { AtelierLogic.isFootwearProduct(it) } ?: initialIsFootwear
        )
    }
    var footwearSizesState by remember(initial, initialIsFootwear) {
        mutableStateOf(
            initial?.footwearSizes?.map { sz ->
                EditableFootwearSize(
                    id = sz.id.ifBlank { AtelierLogic.uid("fs") },
                    size = sz.size,
                    color = sz.color,
                    qtyText = sz.stockQty.coerceAtLeast(0).toString(),
                    barcode = sz.barcode
                )
            } ?: emptyList()
        )
    }
    var customSizeInput by remember(initial) { mutableStateOf("") }
    var metersStr by remember(initial) {
        mutableStateOf(
            initial?.stockMeters?.takeIf { it > 0.0 }?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "35"
        )
    }
    var variantsState by remember(initial) {
        mutableStateOf(
            initial?.variants?.map { v ->
                EditableFabricVariant(
                    id = v.id.ifBlank { AtelierLogic.uid("fv") },
                    number = v.number,
                    colorName = v.colorName,
                    colorHex = v.colorHex.ifBlank { "#FFFFFF" },
                    metersText = if (v.stockMeters % 1.0 == 0.0) v.stockMeters.toInt().toString() else v.stockMeters.toString(),
                    orderRateText = if (v.orderRate <= 0.0) "" else if (v.orderRate % 1.0 == 0.0) v.orderRate.toInt().toString() else v.orderRate.toString(),
                    perPieceMetersText = if (v.perPieceMeters <= 0.0) "" else if (v.perPieceMeters % 1.0 == 0.0) v.perPieceMeters.toInt().toString() else v.perPieceMeters.toString(),
                    widthLabel = v.widthLabel,
                    imageBase64 = v.imageBase64
                )
            } ?: emptyList()
        )
    }
    var bespokeRateStr by remember(initial) {
        mutableStateOf(
            initial?.bespokeRate?.takeIf { it > 0.0 }?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: ""
        )
    }
    var perPieceMetersStr by remember(initial) {
        mutableStateOf(
            initial?.perPieceMeters?.takeIf { it > 0.0 }?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: ""
        )
    }
    var linkedFabric by remember(initial, fabricOptions) { mutableStateOf(initial?.fabric.orEmpty()) }
    var selectedCatId by remember(initial, categories, initialIsFootwear) {
        mutableStateOf(
            initial?.categoryId
                ?: (if (initialIsFootwear) AtelierLogic.findFootwearCategory(categories)?.id else null)
                ?: categories.firstOrNull()?.id.orEmpty()
        )
    }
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
                            when {
                                isEdit && isFootwearMode -> "Edit Footwear Item"
                                isEdit -> "Edit Stock Item"
                                isFootwearMode -> "Add Footwear / Sandal"
                                else -> "Add New Stock Item"
                            },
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
                // 3-Way Item Type Toggle: Retail (pcs) | Footwear | Cloth Roll (m)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    SelectChip(
                        label = "Retail (pcs)",
                        selected = !isFabricMeters && !isFootwearMode,
                        onClick = { isFabricMeters = false; isFootwearMode = false },
                        modifier = Modifier.weight(1f).testTag("product_editor_mode_retail")
                    )
                    SelectChip(
                        label = "Footwear",
                        selected = !isFabricMeters && isFootwearMode,
                        onClick = {
                            isFabricMeters = false
                            isFootwearMode = true
                            val currName = categories.find { it.id == selectedCatId }?.name.orEmpty()
                            if (!AtelierLogic.isFootwearCategoryName(currName)) {
                                AtelierLogic.findFootwearCategory(categories)?.let { selectedCatId = it.id }
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("product_editor_mode_footwear")
                    )
                    SelectChip(
                        label = "Cloth (m)",
                        selected = isFabricMeters,
                        onClick = { isFabricMeters = true; isFootwearMode = false },
                        modifier = Modifier.weight(1f).testTag("product_editor_mode_fabric")
                    )
                }
                if (!isFabricMeters && isFootwearMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = brandName,
                            onValueChange = { brandName = it },
                            label = { Text("Brand Name") },
                            placeholder = { Text("e.g. Tamima / Clarks") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("product_editor_brand_name")
                        )
                        OutlinedTextField(
                            value = modelNumber,
                            onValueChange = { modelNumber = it },
                            label = { Text("Model Number") },
                            placeholder = { Text("e.g. MS-402") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("product_editor_model_number")
                        )
                    }
                    if (existingBrands.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            existingBrands.forEach { b ->
                                val active = brandName.equals(b, ignoreCase = true)
                                Surface(
                                    onClick = { brandName = b },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) NavyObsidian else Color(0xFFF1F5F9),
                                    border = BorderStroke(1.dp, if (active) BurnishedGold else Color(0xFFCBD5E1)),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            b,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) GoldLight else NavyObsidian,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (isFabricMeters && fabricOptions.isNotEmpty()) {
                    AtelierDropdown(
                        value = linkedFabric.ifBlank { name.ifBlank { fabricOptions.first() } },
                        options = fabricOptions,
                        onSelect = { picked ->
                            linkedFabric = picked
                            if (name.isBlank()) name = picked
                            if (bespokeRateStr.isBlank()) {
                                AtelierConstants.DEFAULT_FABRIC_PRICES[picked]?.let { r ->
                                    bespokeRateStr = if (r % 1.0 == 0.0) r.toInt().toString() else r.toString()
                                }
                            }
                        },
                        prefix = "Link Fabric: "
                    )
                }
                if (isFabricMeters) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = bespokeRateStr,
                            onValueChange = { bespokeRateStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Order Rate / Pc (AED)", fontSize = 10.sp) },
                            placeholder = { Text("e.g. 800", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1.2f).testTag("product_editor_bespoke_rate")
                        )
                        OutlinedTextField(
                            value = perPieceMetersStr,
                            onValueChange = { perPieceMetersStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Cloth / Pc (m)", fontSize = 10.sp) },
                            placeholder = { Text("e.g. 3.5", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("product_editor_per_piece_meters")
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = costStr,
                        onValueChange = { costStr = it },
                        label = { Text(if (isFabricMeters) "Cost / m" else "Cost Price") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("product_editor_cost")
                    )
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it },
                        label = { Text(if (isFabricMeters) "Sell / m *" else "Sell Price *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("product_editor_price")
                    )
                    if (isFabricMeters) {
                        val totalVarM = if (variantsState.isNotEmpty()) {
                            AtelierLogic.roundMeters(variantsState.sumOf { (it.metersText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) })
                        } else {
                            (metersStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                        }
                        OutlinedTextField(
                            value = if (variantsState.isNotEmpty()) {
                                if (totalVarM % 1.0 == 0.0) totalVarM.toInt().toString() else totalVarM.toString()
                            } else metersStr,
                            onValueChange = { if (variantsState.isEmpty()) metersStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            readOnly = variantsState.isNotEmpty(),
                            label = { Text(if (variantsState.isNotEmpty()) "Total (m)" else "Meters (m)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(0.95f).testTag("product_editor_meters")
                        )
                    } else if (isFootwearMode && footwearSizesState.isNotEmpty()) {
                        val totalPairsEdit = footwearSizesState.sumOf { (it.qtyText.toIntOrNull() ?: 0).coerceAtLeast(0) }
                        OutlinedTextField(
                            value = "$totalPairsEdit",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Total prs") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f).testTag("product_editor_total_pairs")
                        )
                    } else {
                        OutlinedTextField(
                            value = stockStr,
                            onValueChange = { stockStr = it.filter { ch -> ch.isDigit() } },
                            label = { Text(if (isFootwearMode) "Qty (prs)" else "Qty (pcs)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.9f).testTag("product_editor_stock")
                        )
                    }
                }
                if (!isFabricMeters && isFootwearMode) {
                    val totalPairsPreview = footwearSizesState.sumOf { (it.qtyText.toIntOrNull() ?: 0).coerceAtLeast(0) }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Footwear Sizes & Pairs",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyObsidian
                                    )
                                    Text(
                                        "${footwearSizesState.size} sizes · $totalPairsPreview total pairs",
                                        fontSize = 10.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        val existing = footwearSizesState.map { it.size.lowercase() }.toSet()
                                        val toAdd = AtelierConstants.FOOTWEAR_RUN_PRESET.filter { it.lowercase() !in existing }
                                            .map { sz ->
                                                EditableFootwearSize(
                                                    id = AtelierLogic.uid("fs"),
                                                    size = sz,
                                                    color = "",
                                                    qtyText = "1",
                                                    barcode = ""
                                                )
                                            }
                                        if (toAdd.isNotEmpty()) {
                                            footwearSizesState = (footwearSizesState + toAdd).sortedBy { it.size.toDoubleOrNull() ?: 999.0 }
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.height(48.dp).testTag("product_editor_quick_run_button")
                                ) {
                                    Text("Quick Run 39–44", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AtelierConstants.FOOTWEAR_SIZES.forEach { sz ->
                                    val exists = footwearSizesState.any { it.size.equals(sz, ignoreCase = true) }
                                    Surface(
                                        onClick = {
                                            if (exists) {
                                                footwearSizesState = footwearSizesState.filterNot { it.size.equals(sz, ignoreCase = true) }
                                            } else {
                                                footwearSizesState = (footwearSizesState + EditableFootwearSize(
                                                    id = AtelierLogic.uid("fs"),
                                                    size = sz,
                                                    color = "",
                                                    qtyText = "1",
                                                    barcode = ""
                                                )).sortedBy { it.size.toDoubleOrNull() ?: 999.0 }
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (exists) NavyObsidian else Color.White,
                                        border = BorderStroke(1.dp, if (exists) BurnishedGold else Color(0xFFCBD5E1)),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 13.dp)
                                        ) {
                                            Text(
                                                sz,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = JetBrainsMonoFamily,
                                                color = if (exists) GoldLight else NavyObsidian
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = customSizeInput,
                                    onValueChange = { customSizeInput = it.take(10) },
                                    label = { Text("Custom Size (e.g. 47, UK 9)", fontSize = 10.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("product_editor_custom_size_input")
                                )
                                Button(
                                    onClick = {
                                        val clean = customSizeInput.trim()
                                        if (clean.isNotEmpty() && footwearSizesState.none { it.size.equals(clean, true) }) {
                                            footwearSizesState = footwearSizesState + EditableFootwearSize(
                                                id = AtelierLogic.uid("fs"),
                                                size = clean,
                                                color = "",
                                                qtyText = "1",
                                                barcode = ""
                                            )
                                            customSizeInput = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = GoldLight),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp).testTag("product_editor_add_custom_size_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (footwearSizesState.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    footwearSizesState.forEachIndexed { idx, row ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    OutlinedTextField(
                                                        value = row.size,
                                                        onValueChange = { nv ->
                                                            footwearSizesState = footwearSizesState.mapIndexed { i, it ->
                                                                if (i == idx) it.copy(size = nv.take(10)) else it
                                                            }
                                                        },
                                                        label = { Text("Size", fontSize = 10.sp) },
                                                        singleLine = true,
                                                        modifier = Modifier.width(74.dp)
                                                    )
                                                    OutlinedTextField(
                                                        value = row.qtyText,
                                                        onValueChange = { nq ->
                                                            val filtered = nq.filter { ch -> ch.isDigit() }
                                                            footwearSizesState = footwearSizesState.mapIndexed { i, it ->
                                                                if (i == idx) it.copy(qtyText = filtered) else it
                                                            }
                                                        },
                                                        label = { Text("Pairs", fontSize = 10.sp) },
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                        singleLine = true,
                                                        modifier = Modifier.width(78.dp)
                                                    )
                                                    OutlinedTextField(
                                                        value = row.color,
                                                        onValueChange = { nc ->
                                                            footwearSizesState = footwearSizesState.mapIndexed { i, it ->
                                                                if (i == idx) it.copy(color = nc.take(24)) else it
                                                            }
                                                        },
                                                        label = { Text("Color (opt)", fontSize = 10.sp) },
                                                        singleLine = true,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    IconButton(
                                                        onClick = {
                                                            footwearSizesState = footwearSizesState.filterIndexed { i, _ -> i != idx }
                                                        },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove size ${row.size}", tint = CrimsonError, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                                OutlinedTextField(
                                                    value = row.barcode,
                                                    onValueChange = { nb ->
                                                        footwearSizesState = footwearSizesState.mapIndexed { i, it ->
                                                            if (i == idx) it.copy(barcode = nb.take(36)) else it
                                                        }
                                                    },
                                                    label = { Text("Size Barcode (opt — auto-selects this size on scan)", fontSize = 10.sp) },
                                                    singleLine = true,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    "Tap size chips above or \"Quick Run 39–44\" to track stock per size.",
                                    fontSize = 10.5.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }
                    }
                }
                if (isFabricMeters) {
                    val mPreview = if (variantsState.isNotEmpty()) {
                        AtelierLogic.roundMeters(variantsState.sumOf { (it.metersText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) })
                    } else {
                        (metersStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    }
                    val pcsStd = if (variantsState.isNotEmpty()) {
                        variantsState.sumOf { AtelierLogic.stitchablePieces((it.metersText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0), stdMeters) }
                    } else {
                        AtelierLogic.stitchablePieces(mPreview, stdMeters)
                    }
                    val pcsU48 = if (variantsState.isNotEmpty()) {
                        variantsState.sumOf { AtelierLogic.stitchablePieces((it.metersText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0), u48Meters) }
                    } else {
                        AtelierLogic.stitchablePieces(mPreview, u48Meters)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Color Variants (#1, #2, #3...)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                                    Text("Track separate meters for each color number", fontSize = 10.sp, color = Color(0xFF64748B))
                                }
                                OutlinedButton(
                                    onClick = {
                                        val nextNum = (variantsState.size + 1).toString()
                                        val sw = AtelierConstants.FABRIC_SWATCHES[variantsState.size % AtelierConstants.FABRIC_SWATCHES.size]
                                        val seedM = if (variantsState.isEmpty() && (metersStr.toDoubleOrNull() ?: 0.0) > 0.0) metersStr else "35"
                                        variantsState = variantsState + EditableFabricVariant(
                                            id = AtelierLogic.uid("fv"),
                                            number = nextNum,
                                            colorName = sw.name,
                                            colorHex = sw.hex,
                                            metersText = seedM
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.height(48.dp).testTag("product_editor_add_variant_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Add Color", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (variantsState.isNotEmpty()) {
                                variantsState.forEachIndexed { idx, vr ->
                                    val dotCol = runCatching { Color(android.graphics.Color.parseColor(vr.colorHex)) }.getOrDefault(Color.White)
                                    val vM = (vr.metersText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                                    val vPcs = AtelierLogic.stitchablePieces(vM, stdMeters)
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // Tappable color icon shows photo if set, cycles preset swatches when no photo
                                                Box(
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clickable {
                                                            val curIdx = AtelierConstants.FABRIC_SWATCHES.indexOfFirst { it.hex.equals(vr.colorHex, true) }
                                                            val nextSw = AtelierConstants.FABRIC_SWATCHES[(curIdx + 1) % AtelierConstants.FABRIC_SWATCHES.size]
                                                            variantsState = variantsState.mapIndexed { i, item ->
                                                                if (i == idx) item.copy(colorHex = nextSw.hex, colorName = nextSw.name) else item
                                                            }
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    FabricVariantIcon(
                                                        imageBase64 = vr.imageBase64,
                                                        colorHex = vr.colorHex,
                                                        contentDescription = "Color #${vr.number} icon",
                                                        shape = RoundedCornerShape(10.dp),
                                                        borderColor = if (vr.imageBase64.isNotBlank()) BurnishedGold else Color(0xFF475569),
                                                        borderWidth = 1.5.dp,
                                                        modifier = Modifier.size(36.dp)
                                                    )
                                                }
                                                OutlinedTextField(
                                                    value = vr.number,
                                                    onValueChange = { nv ->
                                                        variantsState = variantsState.mapIndexed { i, item ->
                                                            if (i == idx) item.copy(number = nv.take(6)) else item
                                                        }
                                                    },
                                                    label = { Text("No.", fontSize = 10.sp) },
                                                    singleLine = true,
                                                    modifier = Modifier.width(60.dp)
                                                )
                                                OutlinedTextField(
                                                    value = vr.colorName,
                                                    onValueChange = { nc ->
                                                        variantsState = variantsState.mapIndexed { i, item ->
                                                            if (i == idx) item.copy(colorName = nc) else item
                                                        }
                                                    },
                                                    label = { Text("Color", fontSize = 10.sp) },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = { variantsState = variantsState.filterIndexed { i, _ -> i != idx } },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove variant", tint = CrimsonError, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                OutlinedTextField(
                                                    value = vr.metersText,
                                                    onValueChange = { nm ->
                                                        val filtered = nm.filter { ch -> ch.isDigit() || ch == '.' }
                                                        variantsState = variantsState.mapIndexed { i, item ->
                                                            if (i == idx) item.copy(metersText = filtered) else item
                                                        }
                                                    },
                                                    label = { Text("Stock (m)", fontSize = 10.sp) },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                OutlinedTextField(
                                                    value = vr.orderRateText,
                                                    onValueChange = { nr ->
                                                        val filtered = nr.filter { ch -> ch.isDigit() || ch == '.' }
                                                        variantsState = variantsState.mapIndexed { i, item ->
                                                            if (i == idx) item.copy(orderRateText = filtered) else item
                                                        }
                                                    },
                                                    label = { Text("Rate (opt)", fontSize = 10.sp) },
                                                    placeholder = { Text(bespokeRateStr.ifBlank { "auto" }, fontSize = 10.sp) },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    singleLine = true,
                                                    modifier = Modifier.weight(0.95f)
                                                )
                                                Text(
                                                    "~$vPcs p",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = GoldDark
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                OutlinedTextField(
                                                    value = vr.perPieceMetersText,
                                                    onValueChange = { np ->
                                                        val filtered = np.filter { ch -> ch.isDigit() || ch == '.' }
                                                        variantsState = variantsState.mapIndexed { i, item ->
                                                            if (i == idx) item.copy(perPieceMetersText = filtered) else item
                                                        }
                                                    },
                                                    label = { Text("m / pc (opt)", fontSize = 10.sp) },
                                                    placeholder = { Text(perPieceMetersStr.ifBlank { AtelierLogic.formatMeters(stdMeters).replace(" ", "") }, fontSize = 10.sp) },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                OutlinedTextField(
                                                    value = vr.widthLabel,
                                                    onValueChange = { nw ->
                                                        variantsState = variantsState.mapIndexed { i, item ->
                                                            if (i == idx) item.copy(widthLabel = nw.take(16)) else item
                                                        }
                                                    },
                                                    label = { Text("Width / Note", fontSize = 10.sp) },
                                                    placeholder = { Text("58\" Wide", fontSize = 10.sp) },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    "Optional: Tap \"Add Color\" to track #1, #2, #3... color rolls separately inside this cloth.",
                                    fontSize = 10.5.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "${AtelierLogic.formatMeters(mPreview)} total → Can stitch ~$pcsStd pcs (${AtelierLogic.formatMeters(stdMeters)}/pc) · ~$pcsU48 pcs (<48\", ${AtelierLogic.formatMeters(u48Meters)}/pc). Auto-deducts on every bespoke order!",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldSuccess,
                            modifier = Modifier.padding(9.dp)
                        )
                    }
                }
                val valMult = when {
                    isFabricMeters -> if (variantsState.isNotEmpty()) {
                        AtelierLogic.roundMeters(variantsState.sumOf { (it.metersText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) })
                    } else (metersStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    isFootwearMode && footwearSizesState.isNotEmpty() ->
                        footwearSizesState.sumOf { (it.qtyText.toIntOrNull() ?: 0).coerceAtLeast(0) }.toDouble()
                    else -> previewStock.toDouble()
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
                            DirhamAmountText(amount = previewCost * valMult, currency = "AED", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NavyObsidian, fontFamily = JetBrainsMonoFamily)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("TOTAL SELLING", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            DirhamAmountText(amount = previewPrice * valMult, currency = "AED", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GoldDark, fontFamily = JetBrainsMonoFamily)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("EST. PROFIT", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            DirhamAmountText(amount = (previewPrice - previewCost) * valMult, currency = "AED", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EmeraldSuccess, fontFamily = JetBrainsMonoFamily)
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
                fun buildSavedItem(): ProductItem {
                    val savedVariants = if (isFabricMeters) {
                        variantsState.mapIndexed { idx, vr ->
                            FabricVariant(
                                id = vr.id.ifBlank { AtelierLogic.uid("fv") },
                                number = vr.number.trim().removePrefix("#").ifBlank { (idx + 1).toString() },
                                colorName = vr.colorName.trim().ifBlank { "Color ${idx + 1}" },
                                colorHex = vr.colorHex.ifBlank { "#FFFFFF" },
                                stockMeters = AtelierLogic.roundMeters((vr.metersText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)),
                                orderRate = (vr.orderRateText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                perPieceMeters = AtelierLogic.roundMeters((vr.perPieceMetersText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)),
                                widthLabel = vr.widthLabel.trim(),
                                imageBase64 = vr.imageBase64
                            )
                        }
                    } else emptyList()
                    val savedFootwearSizes = if (!isFabricMeters && isFootwearMode) {
                        footwearSizesState
                            .filter { it.size.isNotBlank() }
                            .map { row ->
                                FootwearSizeVariant(
                                    id = row.id.ifBlank { AtelierLogic.uid("fs") },
                                    size = row.size.trim(),
                                    color = row.color.trim(),
                                    stockQty = (row.qtyText.toIntOrNull() ?: 0).coerceAtLeast(0),
                                    barcode = row.barcode.trim()
                                )
                            }
                    } else emptyList()
                    val safeM = if (isFabricMeters) {
                        if (savedVariants.isNotEmpty()) AtelierLogic.roundMeters(savedVariants.sumOf { it.stockMeters })
                        else AtelierLogic.roundMeters((metersStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0))
                    } else 0.0
                    val safeStock = when {
                        isFabricMeters -> {
                            if (savedVariants.isNotEmpty()) savedVariants.sumOf { AtelierLogic.stitchablePieces(it.stockMeters, if (it.perPieceMeters > 0.0) it.perPieceMeters else stdMeters) }
                            else AtelierLogic.stitchablePieces(safeM, perPieceMetersStr.toDoubleOrNull()?.takeIf { it > 0.0 } ?: stdMeters)
                        }
                        isFootwearMode && savedFootwearSizes.isNotEmpty() ->
                            savedFootwearSizes.sumOf { it.stockQty.coerceAtLeast(0) }
                        else -> (stockStr.toIntOrNull() ?: 0).coerceAtLeast(0)
                    }
                    val savedKind = when {
                        isFabricMeters -> "fabric"
                        isFootwearMode -> "footwear"
                        else -> initial?.kind?.takeIf { it != "fabric" && it != "footwear" } ?: "retail"
                    }
                    return ProductItem(
                        id = initial?.id ?: AtelierLogic.uid("pr"),
                        sku = sku.trim().ifBlank { "SKU-${System.currentTimeMillis() % 10000}" },
                        barcode = barcode.trim().ifBlank { sku.trim().ifBlank { "629${System.currentTimeMillis() % 1000000}" } },
                        name = name.trim(),
                        categoryId = selectedCatId,
                        kind = savedKind,
                        style = initial?.style,
                        fabric = if (isFabricMeters) linkedFabric.trim().ifBlank { name.trim() } else initial?.fabric,
                        price = (priceStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                        costPrice = (costStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                        stock = safeStock,
                        imageKey = initial?.imageKey ?: if (isFabricMeters) "fabric_roll" else "accessories_bisht",
                        description = description.trim(),
                        imageBase64 = imageBase64,
                        isFabricMeters = isFabricMeters,
                        stockMeters = safeM,
                        variants = savedVariants,
                        bespokeRate = if (isFabricMeters) (bespokeRateStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) else 0.0,
                        perPieceMeters = if (isFabricMeters) AtelierLogic.roundMeters((perPieceMetersStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)) else 0.0,
                        brandName = if (!isFabricMeters && isFootwearMode) brandName.trim() else "",
                        modelNumber = if (!isFabricMeters && isFootwearMode) modelNumber.trim() else "",
                        isFootwear = !isFabricMeters && isFootwearMode,
                        footwearSizes = savedFootwearSizes
                    )
                }
                if (isEdit && onDelete != null) {
                    OutlinedButton(
                        onClick = { confirmDeleteItem = true },
                        border = BorderStroke(1.dp, CrimsonError),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("product_editor_delete_button")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete This Item", color = CrimsonError, fontWeight = FontWeight.Bold)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (name.isBlank()) return@Button
                            onSave(buildSavedItem())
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
                            val saved = buildSavedItem()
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

    if (confirmDeleteItem && onDelete != null && initial != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteItem = false },
            title = { Text("Delete Item?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${initial.name}\" from POS and Stock?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteItem = false
                        onDelete()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("confirm_delete_product_editor_button")
                ) {
                    Text("Delete", color = CrimsonError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteItem = false }) { Text("Cancel") }
            }
        )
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

private data class EditableFabricVariant(
    val id: String,
    val number: String,
    val colorName: String,
    val colorHex: String,
    val metersText: String,
    val orderRateText: String = "",
    val perPieceMetersText: String = "",
    val widthLabel: String = "",
    val imageBase64: String = ""
)

private data class EditableFootwearSize(
    val id: String,
    val size: String,
    val color: String = "",
    val qtyText: String = "1",
    val barcode: String = ""
)

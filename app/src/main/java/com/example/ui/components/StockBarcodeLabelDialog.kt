package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AtelierLogic
import com.example.data.ProductItem
import com.example.data.ShopSettings
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyObsidian
import com.example.util.LogoHelper
import com.example.util.PdfPrintEngine
import com.example.util.RealBarcode128Image

@Composable
fun StockBarcodeLabelDialog(
    product: ProductItem,
    settings: ShopSettings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var labelMode by remember(product.id) { mutableStateOf("THERMAL_50X30") }
    var thicknessLevel by remember(product.id) { mutableIntStateOf(3) } // Extra Bold Thermal default
    var copies by remember(product.id) { mutableIntStateOf(product.stock.coerceIn(1, 50)) }
    var showStockQty by remember(product.id) { mutableStateOf(true) }
    var showPrice by remember(product.id) { mutableStateOf(true) }
    var showCostCode by remember(product.id, settings.showCostCodeOnLabels) { mutableStateOf(settings.showCostCodeOnLabels) }
    var showLogo by remember(product.id) { mutableStateOf(true) }
    val logoBmp = remember(context, settings.logoBase64) { LogoHelper.loadShopLogoBitmap(context, settings) }

    val code = product.barcode.ifBlank { product.sku }.ifBlank { "629000001" }
    val costCodeTxt = remember(product.costPrice, product.costCode, settings.costCipherKey) {
        AtelierLogic.effectiveCostCode(product, settings)
    }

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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("PRINT BARCODE LABEL", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = GoldDark, letterSpacing = 0.6.sp)
                        Text(product.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = NavyObsidian, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("barcode_label_close_button")) {
                        Icon(Icons.Default.Close, contentDescription = "Close barcode label dialog", tint = NavyObsidian)
                    }
                }

                // Live crisp thermal preview
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, Color.Black),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (showLogo && logoBmp != null) {
                                Image(
                                    bitmap = logoBmp.asImageBitmap(),
                                    contentDescription = "Shop logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                settings.name.take(28),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            product.name.take(28),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.Black,
                            textAlign = TextAlign.Center
                        )
                        if (showPrice) {
                            DirhamAmountText(
                                amount = product.price,
                                currency = settings.currency,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.Black
                            )
                        }
                        val subMeta = buildList {
                            if (showStockQty) add("STK: ${product.stock} PCS")
                            if (showCostCode && costCodeTxt.isNotEmpty()) add(costCodeTxt)
                            if (!showPrice && isEmpty()) add("SKU: ${product.sku}")
                        }.joinToString(" · ")
                        if (subMeta.isNotEmpty()) {
                            Text(
                                subMeta,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        RealBarcode128Image(
                            code = code,
                            height = when (thicknessLevel) {
                                3 -> 72.dp
                                2 -> 62.dp
                                else -> 50.dp
                            },
                            showLabel = true,
                            thicknessLevel = thicknessLevel,
                            modifier = Modifier.fillMaxWidth().background(Color.White)
                        )
                    }
                }

                // Logo option: With Logo / Without Logo
                Text("Shop Logo on Barcode Label", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(true to "With Logo", false to "Without Logo").forEach { (flag, lbl) ->
                        val active = showLogo == flag
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) NavyObsidian else Color(0xFFF1F5F9),
                            border = BorderStroke(1.dp, if (active) BurnishedGold else Color(0xFFCBD5E1)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { showLogo = flag }
                                .testTag(if (flag) "label_logo_with" else "label_logo_without")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                Text(lbl, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (active) GoldLight else NavyObsidian)
                            }
                        }
                    }
                }

                // Label size selector
                Text("Label Paper Size", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "THERMAL_50X30" to "50×30mm",
                        "THERMAL_58" to "58mm Roll",
                        "A4_SHEET" to "A4 (3×6)"
                    ).forEach { (key, lbl) ->
                        val active = labelMode == key
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) NavyObsidian else Color(0xFFF1F5F9),
                            border = BorderStroke(1.dp, if (active) BurnishedGold else Color(0xFFCBD5E1)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { labelMode = key }
                                .testTag("label_size_$key")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (active) GoldLight else NavyObsidian)
                            }
                        }
                    }
                }

                // Barcode Thickness / Darkness selector
                Text("Barcode Thickness (Thermal Darkness)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        1 to "Standard",
                        2 to "Bold",
                        3 to "Extra Bold"
                    ).forEach { (lvl, lbl) ->
                        val active = thicknessLevel == lvl
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) Color.Black else Color(0xFFF1F5F9),
                            border = BorderStroke(1.dp, if (active) BurnishedGold else Color(0xFFCBD5E1)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { thicknessLevel = lvl }
                                .testTag("label_thickness_$lvl")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (active) Color.White else NavyObsidian)
                            }
                        }
                    }
                }

                // Copies & Stock Shortcut
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Label Copies", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                        Text("Current stock: ${product.stock} pcs", fontSize = 10.5.sp, color = EmeraldSuccess, fontWeight = FontWeight.SemiBold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(
                            onClick = { copies = (copies - 1).coerceAtLeast(1) },
                            modifier = Modifier.size(48.dp).testTag("label_copies_minus"),
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("−", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                        Text("$copies", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, modifier = Modifier.padding(horizontal = 8.dp))
                        OutlinedButton(
                            onClick = { copies = (copies + 1).coerceAtMost(200) },
                            modifier = Modifier.size(48.dp).testTag("label_copies_plus"),
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("+", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val quickList = buildList {
                        add(1 to "1 pc")
                        add(5 to "5 pcs")
                        add(10 to "10 pcs")
                        if (product.stock > 0) add(product.stock.coerceAtMost(200) to "All (${product.stock})")
                    }
                    quickList.forEach { (qty, lbl) ->
                        val active = copies == qty
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) EmeraldSoft else Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, if (active) EmeraldSuccess else Color(0xFFCBD5E1)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { copies = qty }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(lbl, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = if (active) EmeraldSuccess else NavyObsidian)
                            }
                        }
                    }
                }

                // Toggles
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show Stock Qty (${product.stock} pcs) on label", fontSize = 12.sp, color = NavyObsidian, fontWeight = FontWeight.SemiBold)
                    Switch(checked = showStockQty, onCheckedChange = { showStockQty = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show Selling Price on label", fontSize = 12.sp, color = NavyObsidian, fontWeight = FontWeight.SemiBold)
                    Switch(checked = showPrice, onCheckedChange = { showPrice = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Show Cost Code (${costCodeTxt.ifBlank { "No cost" }})",
                            fontSize = 12.sp,
                            color = NavyObsidian,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Cipher: ${AtelierLogic.normalizeCostCipherKey(settings.costCipherKey)}",
                            fontSize = 10.sp,
                            fontFamily = JetBrainsMonoFamily,
                            color = Color(0xFF64748B)
                        )
                    }
                    Switch(
                        checked = showCostCode,
                        onCheckedChange = { showCostCode = it },
                        modifier = Modifier.testTag("barcode_label_cost_code_switch")
                    )
                }

                // Print Button
                Button(
                    onClick = {
                        PdfPrintEngine.printStockBarcodeLabels(
                            context = context,
                            product = product,
                            settings = settings,
                            labelMode = labelMode,
                            thicknessLevel = thicknessLevel,
                            copies = copies,
                            showStockQty = showStockQty,
                            showPrice = showPrice,
                            showCostCode = showCostCode,
                            showLogo = showLogo
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = GoldLight),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("barcode_label_print_button")
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Print $copies Bold Label${if (copies > 1) "s" else ""}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}

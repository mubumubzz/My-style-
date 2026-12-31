package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AtelierConstants
import com.example.data.AtelierLogic
import com.example.data.BespokeOrder
import com.example.data.ShopSettings
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyObsidian
import com.example.util.ContactsHelper
import com.example.util.PdfPrintEngine
import com.example.util.RealBarcode128Image
import com.example.util.RealQrCodeImage
import com.example.util.ShopLogoImage
import com.example.util.isArabicLang
import com.example.util.tr

@Composable
fun SlipPreviewDialog(
    order: BespokeOrder,
    settings: ShopSettings,
    initialTab: String = "ALL",
    showTailorWages: Boolean = true,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val normalizedInit = when (initialTab.uppercase()) {
        "TAG", "DELIVERY" -> "DELIVERY"
        "INVOICE" -> "INVOICE"
        "KOT" -> "KOT"
        else -> "ALL"
    }
    var tab by remember { mutableStateOf(normalizedInit) }
    val lang = settings.appLanguage
    val isAr = isArabicLang(lang)
    val tabs = listOf(
        "ALL" to tr(lang, "All 3", "الكل 3"),
        "INVOICE" to tr(lang, "Invoice A4", "فاتورة A4"),
        "DELIVERY" to tr(lang, "Delivery A4", "تسليم A4"),
        "KOT" to tr(lang, "Tailor A3", "الخياط A3")
    )
    val paperSizeLabel = when (tab) {
        "KOT" -> tr(lang, "ISO A3 PDF · 297 × 420 mm (Tailor Workshop)", "PDF A3 · ورشة الخياطة")
        "ALL" -> tr(lang, "A4 Invoice + A4 Delivery + A3 Tailor KOT", "فاتورة A4 + تسليم A4 + أمر خياطة A3")
        else -> tr(lang, "ISO A4 PDF · 210 × 297 mm", "ISO A4 PDF · 210 × 297 ملم")
    }
    val qrPayload = remember(order, settings) { PdfPrintEngine.buildOrderQrPayload(order, settings) }
    val primaryBarcode = remember(order) {
        order.items.firstOrNull()?.spec?.barcode?.ifBlank { order.invoiceNo } ?: order.invoiceNo
    }.filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "K-1001" }
    val totalPcs = order.items.sumOf { it.spec.quantity }
    val balanceDue = AtelierLogic.orderBalanceDue(order)
    val isPaid = balanceDue <= 0.01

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
                            "3-in-1 Print · ${order.invoiceNo}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            paperSizeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = BurnishedGold,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close print preview")
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tabs.forEach { (key, label) ->
                        SelectChip(
                            label = label,
                            selected = tab == key,
                            onClick = { tab = key }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Brand Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ShopLogoImage(
                            settings = settings,
                            contentDescription = settings.name,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(settings.name, style = MaterialTheme.typography.titleMedium, color = NavyObsidian, fontWeight = FontWeight.Bold)
                            Text(AtelierLogic.shopNameAr(settings), style = MaterialTheme.typography.labelSmall, color = GoldDark, fontWeight = FontWeight.SemiBold)
                            if (settings.address.isNotBlank()) {
                                Text(settings.address, style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B), maxLines = 2)
                            }
                            Text(AtelierLogic.shopAddressAr(settings), style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569), maxLines = 2)
                            Text(
                                "TRN: ${settings.trn} · Tel: ${settings.phone}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF64748B)
                            )
                            val phAr = AtelierLogic.shopPhoneAr(settings)
                            if (phAr.isNotBlank()) {
                                Text(
                                    "هاتف: $phAr · الرقم الضريبي: ${AtelierLogic.toArabicDigits(settings.trn)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NavyObsidian,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0xFFE2E8F0))

                    // 1. CUSTOMER TAX INVOICE (A4)
                    if (tab == "ALL" || tab == "INVOICE") {
                        SlipSectionTitle(tr(lang, "1. CUSTOMER TAX INVOICE · A4 PDF", "1. الفاتورة الضريبية · A4 PDF"))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${tr(lang, "Client", "العميل")}: ${order.customerName}", style = MaterialTheme.typography.bodyMedium, color = NavyObsidian, fontWeight = FontWeight.Bold)
                                Text(order.customerPhone, style = MaterialTheme.typography.bodySmall, color = Color(0xFF475569))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${tr(lang, "Order", "الطلب")}: ${order.createdAtIso.take(10)}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF475569))
                                Text("${tr(lang, "Due", "التسليم")}: ${order.deliveryDate}", style = MaterialTheme.typography.bodySmall, color = if (order.isUrgent) CrimsonError else NavyObsidian, fontWeight = FontWeight.Bold)
                            }
                        }
                        order.items.forEachIndexed { idx, item ->
                            val s = item.spec
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${idx + 1}. ${s.selectedModelLabel} (${s.style})", style = MaterialTheme.typography.bodyMedium, color = NavyObsidian, fontWeight = FontWeight.SemiBold)
                                    Text("${s.fabric} · ${s.fabricColorName} (#${s.fabricColorNumber}) · x${s.quantity}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
                                }
                                DirhamAmountText(
                                    amount = s.price * s.quantity,
                                    currency = settings.currency,
                                    color = NavyObsidian,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = JetBrainsMonoFamily
                                )
                            }
                            if (AtelierLogic.shouldShowChestPocket(s)) {
                                SelectedChestPocketCard(
                                    chestPocketValue = s.chestPocketModel,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        HorizontalDivider(color = Color(0xFFE2E8F0))
                        SlipAmountRow(tr(lang, "Subtotal", "المجموع الفرعي"), order.subtotal, settings.currency)
                        if (order.discountAmount > 0) {
                            val dTag = AtelierLogic.formatDiscountTag(order.discountType, order.discountValue)
                            SlipAmountRow(
                                "${tr(lang, "Discount", "الخصم")}${if (dTag.isNotEmpty()) " ($dTag)" else ""}",
                                order.discountAmount,
                                settings.currency,
                                prefix = "-",
                                valueColor = EmeraldSuccess
                            )
                        }
                        SlipAmountRow(tr(lang, "Total (incl. 5% VAT)", "الإجمالي (شامل الضريبة 5%)"), order.totalAmount, settings.currency, bold = true)
                        SlipAmountRow(tr(lang, "VAT Included (5%)", "الضريبة المضافة (5%)"), order.vatAmount, settings.currency)
                        SlipAmountRow("${tr(lang, "Paid", "المدفوع")} (${order.advancePaymentMode})", order.advancePaid + order.balancePaid, settings.currency, valueColor = EmeraldSuccess)
                        SlipAmountRow(tr(lang, "Balance Due", "المبلغ المتبقي"), balanceDue, settings.currency, bold = true, valueColor = if (balanceDue > 0.01) CrimsonError else EmeraldSuccess)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.End
                        ) {
                            RealQrCodeImage(content = qrPayload, size = 50.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            RealBarcode128Image(
                                code = primaryBarcode,
                                height = 30.dp,
                                modifier = Modifier.width(126.dp)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFF8FAFC))
                                .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                "TAILORING & KANDOORA POLICY · سياسة التفصيل والكندورة (UAE)",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = NavyObsidian
                            )
                            AtelierLogic.tailoringPolicyLinesEn(settings).forEach { line ->
                                Text(
                                    "• $line",
                                    fontSize = 7.5.sp,
                                    lineHeight = 10.sp,
                                    color = Color(0xFF334155)
                                )
                            }
                            Text(
                                AtelierLogic.tailoringPolicySummaryAr(settings),
                                fontSize = 7.3.sp,
                                lineHeight = 10.5.sp,
                                color = GoldDark
                            )
                        }
                    }

                    // 2. DELIVERY PRINT (A4) — Pieces, Name, Phone, Balance, QR Code, Barcode
                    if (tab == "ALL" || tab == "DELIVERY") {
                        SlipSectionTitle(tr(lang, "2. DELIVERY PRINT / PICKUP SLIP · A4 PDF", "2. إيصال التسليم · A4 PDF"))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .border(2.dp, NavyObsidian, RoundedCornerShape(14.dp))
                                .background(Color(0xFFFAF8F5))
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    order.invoiceNo,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyObsidian
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = NavyObsidian
                                ) {
                                    Text(
                                        "$totalPcs PCS",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldLight,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = Color(0xFFE2E8F0))

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text("NAME / الاسم", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GoldDark)
                                Text(order.customerName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("PHONE / رقم الهاتف", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                                Text(
                                    order.customerPhone,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyObsidian
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFFBF4E4))
                                        .border(1.5.dp, BurnishedGold, RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("PIECES / عدد القطع", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = GoldDark, textAlign = TextAlign.Center)
                                        Text(
                                            "$totalPcs PCS",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = NavyObsidian
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isPaid) EmeraldSoft else Color(0xFFFEF2F2))
                                        .border(1.5.dp, if (isPaid) EmeraldSuccess else CrimsonError, RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "BALANCE / المتبقي",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isPaid) EmeraldSuccess else CrimsonError,
                                            textAlign = TextAlign.Center
                                        )
                                        if (isPaid) {
                                            Text(
                                                "PAID",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldSuccess,
                                                textAlign = TextAlign.Center
                                            )
                                        } else {
                                            DirhamAmountText(
                                                amount = balanceDue,
                                                currency = settings.currency,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = CrimsonError
                                            )
                                        }
                                    }
                                }
                            }

                            order.items.forEachIndexed { idx, delItem ->
                                val delSpec = delItem.spec
                                if (AtelierLogic.shouldShowChestPocket(delSpec)) {
                                    SelectedChestPocketCard(
                                        chestPocketValue = delSpec.chestPocketModel,
                                        labelPrefix = if (order.items.size > 1) "Item ${idx + 1} · " else "",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (AtelierLogic.supportsChestPocket(delSpec.style) && delSpec.pocketSketchStrokes.isNotEmpty()) {
                                    KandooraSketchCanvas(
                                        guide = "POCKET_ONLY",
                                        strokes = delSpec.pocketSketchStrokes,
                                        onGuideChange = {},
                                        onStrokesChange = {},
                                        readOnly = true,
                                        canvasHeightDp = 120
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Due: ${order.deliveryDate}\n${order.status}",
                                    fontSize = 10.sp,
                                    color = Color(0xFF475569),
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RealQrCodeImage(content = qrPayload, size = 50.dp)
                                    RealBarcode128Image(
                                        code = primaryBarcode,
                                        height = 30.dp,
                                        modifier = Modifier.width(126.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 3. TAILOR WORKSHOP KOT (A3)
                    if (tab == "ALL" || tab == "KOT") {
                        SlipSectionTitle("3. TAILOR WORKSHOP KOT · A3 SIZE PDF (297×420 mm)")
                        order.items.forEachIndexed { idx, item ->
                            val s = item.spec
                            val m = item.measurements
                            val conv = AtelierLogic.computeCutConversion(s.style, s.measurementSystem, m.length)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFF8FAFC))
                                    .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val itemQty = s.quantity.coerceAtLeast(1)
                                val itemDone = AtelierLogic.effectiveCompletedQty(s)
                                Text(
                                    "Piece #${idx + 1}: ${s.style} · ${s.finishStyle} · $itemQty PCS · Done: $itemDone/$itemQty",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NavyObsidian,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    AtelierLogic.buildKotBreadcrumb(s),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldDark
                                )
                                val unitWage = AtelierLogic.calculateTailorPieceRate(item, settings.tailorPricing).total
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFFFFBF0),
                                    border = BorderStroke(1.2.dp, BurnishedGold),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("FABRIC / CLOTH", fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, color = GoldDark)
                                            Text(
                                                "${s.fabric.ifBlank { "Cloth" }}${if (s.fabricColorName.isNotBlank()) " — ${s.fabricColorName}" else ""}${if (s.fabricColorNumber.isNotBlank()) " (#${s.fabricColorNumber})" else ""}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = NavyObsidian
                                            )
                                            Text("${s.fabricMeters} · ${s.fabricSource} · Inner: ${s.innerCloth}", fontSize = 9.5.sp, color = Color(0xFF475569))
                                        }
                                        if (showTailorWages) {
                                            Surface(shape = RoundedCornerShape(8.dp), color = NavyObsidian) {
                                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), horizontalAlignment = Alignment.End) {
                                                    Text("TAILOR PRICE", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = GoldLight)
                                                    Text("${settings.currency} ${unitWage.toInt()}/pc", fontFamily = JetBrainsMonoFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                                }
                                            }
                                        }
                                    }
                                }
                                val showKotPocket = AtelierLogic.shouldShowChestPocket(s)
                                val pHighlights = buildList {
                                    if (showKotPocket) add("Chest: M${AtelierConstants.chestPocketModelNumber(s.chestPocketModel)} ${s.chestPocketModel}")
                                    if (s.mobilePocket.isNotBlank()) add("Mobile: ${s.mobilePocket}")
                                    if (s.penPocket.isNotBlank()) add("Pen: ${s.penPocket}")
                                    if (s.pockets.isNotEmpty()) add("Side: ${s.pockets.joinToString(", ")}")
                                }
                                val eHighlights = buildList {
                                    if (s.outStitch) add("Out Stitch")
                                    if (s.handCuff) add("Hand Cuff")
                                    if (s.handKuwaiti) add("Hand Kuwaiti")
                                    if (s.includeKuwaitiTag) add("& Kuwaiti")
                                    addAll(s.emiratiWorks)
                                    addAll(s.workTags)
                                }.distinct()
                                Text(
                                    "Collar: ${s.collarType} | Placket: ${s.placketType} | Opening: ${AtelierLogic.kotOpeningCode(s)}${AtelierLogic.kotTarbooshaCode(s).takeIf { it.isNotEmpty() }?.let { " | Tarboosha: $it" } ?: ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF475569)
                                )
                                if (showKotPocket) {
                                    Text(
                                        "TAILOR POCKET DIAGRAM · جيب الصدر",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldDark
                                    )
                                    SelectedChestPocketCard(
                                        chestPocketValue = s.chestPocketModel,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                TailorKotMeasureBlock(
                                    spec = s,
                                    measurements = m,
                                    conversion = conv
                                )
                                if (pHighlights.isNotEmpty()) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFEEF2FF), border = BorderStroke(1.dp, Color(0xFF818CF8)), modifier = Modifier.fillMaxWidth()) {
                                        Text("POCKETS: ${pHighlights.joinToString(" · ")}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF3730A3), modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                                    }
                                }
                                if (eHighlights.isNotEmpty()) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFFEF3C7), border = BorderStroke(1.dp, Color(0xFFD97706)), modifier = Modifier.fillMaxWidth()) {
                                        Text("WORK & EXTRAS: ${eHighlights.joinToString(" · ")}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF92400E), modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                                    }
                                }
                                if (conv.needed) {
                                    Text("⚠ CUT CONVERSION: ${conv.summaryText}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFB45309), fontWeight = FontWeight.Bold)
                                }
                                if (s.notes.isNotBlank()) {
                                    Text("Note: ${s.notes}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Tailor: ${s.assignedTailor.ifEmpty { "Unassigned" }}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                                    Surface(shape = RoundedCornerShape(6.dp), color = NavyObsidian, border = BorderStroke(1.dp, BurnishedGold)) {
                                        Text("$itemQty PCS", fontFamily = JetBrainsMonoFamily, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = GoldLight, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                    }
                                }
                                if (s.sketchStrokes.isNotEmpty()) {
                                    KandooraSketchCanvas(
                                        guide = s.sketchGuide,
                                        strokes = s.sketchStrokes,
                                        onGuideChange = {},
                                        onStrokesChange = {},
                                        readOnly = true
                                    )
                                }
                                if (AtelierLogic.supportsChestPocket(s.style) && s.pocketSketchStrokes.isNotEmpty()) {
                                    Text("Extra Pocket Drawing:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GoldDark)
                                    KandooraSketchCanvas(
                                        guide = "POCKET_ONLY",
                                        strokes = s.pocketSketchStrokes,
                                        onGuideChange = {},
                                        onStrokesChange = {},
                                        readOnly = true,
                                        canvasHeightDp = 140
                                    )
                                    if (s.pocketSketchNote.isNotBlank()) {
                                        Text("Pocket Note: ${s.pocketSketchNote}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569))
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Real PDF Print & Save/Share Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { PdfPrintEngine.printOrder(context, order, settings, tab, showTailorWages) },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .testTag("print_pdf_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp), tint = GoldLight)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (tab == "KOT") tr(lang, "Print A3 PDF", "طباعة A3 PDF") else tr(lang, "Print A4 PDF", "طباعة A4 PDF"),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = { PdfPrintEngine.shareOrderPdf(context, order, settings, tab, showTailorWages) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_pdf_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp), tint = CrimsonError)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr(lang, "Save PDF", "حفظ PDF"), fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, GoldDark)
                    ) {
                        IconButton(
                            onClick = {
                                ContactsHelper.saveCustomerToContacts(
                                    context = context,
                                    name = order.customerName,
                                    phone = order.customerPhone,
                                    lastInvoiceNo = order.invoiceNo,
                                    shopName = settings.name,
                                    note = order.status
                                )
                            },
                            modifier = Modifier.testTag("slip_save_contact_button")
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = "Save customer and bill to Phone Contacts", tint = GoldDark)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        IconButton(
                            onClick = {
                                val txt = AtelierLogic.buildOrderSlipText(order, settings, tab)
                                shareText(context, "${order.invoiceNo} - $tab", txt)
                            },
                            modifier = Modifier.testTag("share_text_slip_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share text slip", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlipSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = Color(0xFF9A742E),
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF7F0E0), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp)
    )
}

@Composable
private fun SlipAmountRow(
    label: String,
    amount: Double,
    currency: String,
    prefix: String = "",
    bold: Boolean = false,
    valueColor: Color? = null
) {
    val resolvedColor = valueColor ?: if (bold) NavyObsidian else Color(0xFF334155)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal),
            color = if (bold) NavyObsidian else Color(0xFF475569)
        )
        DirhamAmountText(
            amount = amount,
            currency = currency,
            prefix = prefix,
            color = resolvedColor,
            fontSize = if (bold) 14.sp else 12.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontFamily = JetBrainsMonoFamily
        )
    }
}

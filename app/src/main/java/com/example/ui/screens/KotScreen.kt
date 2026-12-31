package com.example.ui.screens

import com.example.util.tr

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AtelierConstants
import com.example.data.AtelierDatabase
import com.example.data.AtelierLogic
import com.example.data.BespokeKandooraItemWithMeasurements
import com.example.data.BespokeOrder
import com.example.data.DeliveryScheduler
import com.example.data.OrderStatuses
import com.example.ui.components.AtelierDropdown
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.KandooraSketchCanvas
import com.example.ui.components.MonoText
import com.example.ui.components.SelectedChestPocketCard
import com.example.ui.components.TailorKotMeasureBlock
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.NavySlate

private data class KotItemEntry(
    val order: BespokeOrder,
    val item: BespokeKandooraItemWithMeasurements
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KotScreen(
    db: AtelierDatabase,
    lockedTailorName: String? = null,
    onUpdateItemStatus: (String, String, String) -> Unit,
    onOpenKotSlip: (BespokeOrder, String) -> Unit,
    onTogglePieceCompleted: (String, String, Int) -> Unit = { _, _, _ -> },
    onStepCompletedQty: (String, String, Int) -> Unit = { _, _, _ -> },
    showTailorStatsAndWages: Boolean = true
) {
    var stageFilter by remember { mutableStateOf("All Active") }
    var tailorFilter by remember { mutableStateOf("All Master Tailors") }
    var kotSearch by remember { mutableStateOf("") }
    var showScanner by remember { mutableStateOf(false) }

    val effectiveTailorFilter = lockedTailorName?.takeIf { it.isNotBlank() } ?: tailorFilter
    val isTailorLocked = !lockedTailorName.isNullOrBlank()

    val tailorStats = remember(db.orders, db.tailors, db.settings.tailorPricing) {
        AtelierLogic.buildMonthlyTailorReport(db.orders, db.tailors, db.settings.tailorPricing, "ALL")
    }
    val lockedTailorStat = remember(tailorStats, lockedTailorName) {
        if (lockedTailorName.isNullOrBlank()) null
        else {
            val prefix = lockedTailorName.substringBefore(" (")
            tailorStats.find {
                it.tailorName.equals(lockedTailorName, ignoreCase = true) ||
                    it.tailorName.contains(prefix, ignoreCase = true)
            }
        }
    }

    val tickets = remember(db.orders, stageFilter, effectiveTailorFilter, kotSearch) {
        val q = kotSearch.trim().lowercase()
        val list = mutableListOf<KotItemEntry>()
        db.orders.filter {
            it.status == OrderStatuses.IN_CUTTING ||
                it.status == OrderStatuses.CUTTING_DONE ||
                it.status == OrderStatuses.IN_STITCHING ||
                it.status == OrderStatuses.READY
        }.sortedByDescending { it.isUrgent }.forEach { o ->
            o.items.forEach { it ->
                val stOk = stageFilter == "All Active" || it.spec.itemStatus == stageFilter
                val tOk = effectiveTailorFilter == "All Master Tailors" ||
                    it.spec.assignedTailor.equals(effectiveTailorFilter, ignoreCase = true) ||
                    (isTailorLocked && it.spec.assignedTailor.contains(effectiveTailorFilter.substringBefore(" ("), ignoreCase = true))
                val qOk = q.isEmpty() ||
                    o.invoiceNo.lowercase().contains(q) ||
                    o.customerName.lowercase().contains(q) ||
                    o.customerPhone.lowercase().contains(q) ||
                    it.spec.assignedTailor.lowercase().contains(q) ||
                    it.spec.barcode.lowercase().contains(q) ||
                    it.spec.style.lowercase().contains(q)
                if (stOk && tOk && qOk) list.add(KotItemEntry(o, it))
            }
        }
        list
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp)
    ) {
        item {
            Column {
                Text(
                    if (isTailorLocked) "${tr("My Assigned Jobs", "مهامي المعينة")} (${tickets.size})" else "${tr("Cutting & Master KOT", "أوامر القص والخياطة")} (${tickets.size})",
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp)
                )
                Text(
                    if (isTailorLocked) {
                        tr(
                            "Private Tailor View · Only pieces assigned to ${lockedTailorName!!.substringBefore(" (")} are visible",
                            "عرض الخياط الخاص · القطع المعينة لـ ${lockedTailorName!!.substringBefore(" (")} فقط"
                        )
                    } else {
                        tr(
                            "Live workshop tickets showing Kandoora collar, placket, cuff, tarboosha & 12-point chart",
                            "تذاكر الورشة المباشرة مع تفاصيل الياقة والجيب والطربوش والمقاسات"
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isTailorLocked) GoldDark else MutedSlate
                )
            }
        }

        if (!isTailorLocked) {
            item {
                val sched = remember(
                    db.orders,
                    db.tailors,
                    db.settings.piecesPerTailorPerDay,
                    db.settings.deliveryLeadDays
                ) {
                    DeliveryScheduler.computeSchedule(
                        orders = db.orders,
                        tailors = db.tailors,
                        settings = db.settings,
                        requestedQty = 1
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("kot_capacity_card")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Daily Capacity: ${sched.effectiveTailors} × ${sched.piecesPerTailor} = ${sched.dailyCapacity} pcs/day",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = NavyObsidian
                            )
                            Text(
                                "Next: ${sched.date}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccess
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            sched.upcomingDays.forEach { slot ->
                                val bg = when {
                                    slot.isFull -> Color(0xFFFEE2E2)
                                    slot.bookedPieces >= (slot.capacity * 0.7f) -> AmberSoft
                                    else -> Color(0xFFECFDF5)
                                }
                                val fg = when {
                                    slot.isFull -> CrimsonError
                                    slot.bookedPieces >= (slot.capacity * 0.7f) -> AmberHighlight
                                    else -> EmeraldSuccess
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = bg,
                                    border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(slot.shortLabel, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                                        Text(
                                            "${slot.bookedPieces}/${slot.capacity}",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = fg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isTailorLocked) {
            item {
                val donePcs = lockedTailorStat?.completedPieces ?: 0
                val pendPcs = lockedTailorStat?.pendingPieces ?: 0
                val totPcs = lockedTailorStat?.totalPieces ?: 0
                val earned = lockedTailorStat?.completedWages ?: 0.0
                val pct = if (totPcs > 0) (donePcs.toFloat() / totPcs.toFloat()).coerceIn(0f, 1f) else 0f
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NavyObsidian,
                    border = BorderStroke(1.dp, BurnishedGold)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "My Stitching Count · ${lockedTailorName!!.substringBefore(" (")}",
                            color = BurnishedGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TailorMiniStat("DONE", "$donePcs pcs", Color(0xFF6EE7B7), Modifier.weight(1f))
                            TailorMiniStat("PENDING", "$pendPcs pcs", Color(0xFFFCD34D), Modifier.weight(1f))
                            TailorMiniStat("TOTAL", "$totPcs pcs", Color.White, Modifier.weight(1f))
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)).background(NavySlate)) {
                            Box(modifier = Modifier.fillMaxWidth(pct).height(6.dp).clip(RoundedCornerShape(4.dp)).background(EmeraldSuccess))
                        }
                        Text(
                            "Earned (Done pcs): ${AtelierLogic.formatMoney(earned, db.settings.currency)} · Private view active",
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AtelierDropdown(
                        value = tailorFilter,
                        options = listOf("All Master Tailors") + db.tailors.map { it.name },
                        onSelect = { tailorFilter = it }
                    )
                    if (showTailorStatsAndWages && tailorStats.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tailorStats.forEach { st ->
                                val selected = tailorFilter == st.tailorName
                                val pct = if (st.totalPieces > 0) (st.completedPieces.toFloat() / st.totalPieces.toFloat()).coerceIn(0f, 1f) else 0f
                                Surface(
                                    onClick = {
                                        tailorFilter = if (selected) "All Master Tailors" else st.tailorName
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) NavyObsidian else Color.White,
                                    border = BorderStroke(1.dp, if (selected) BurnishedGold else Color(0xFFDDE3EC)),
                                    modifier = Modifier.width(156.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            st.tailorName.substringBefore(" ("),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Color.White else NavyObsidian,
                                            maxLines = 1
                                        )
                                        Text(
                                            "Done ${st.completedPieces} / ${st.totalPieces} pcs",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Color(0xFF6EE7B7) else EmeraldSuccess
                                        )
                                        Text(
                                            "Pending: ${st.pendingPieces} pcs",
                                            fontSize = 10.sp,
                                            color = if (selected) Color(0xFFCBD5E1) else MutedSlate
                                        )
                                        Box(modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(if (selected) NavySlate else Color(0xFFE2E8F0))) {
                                            Box(modifier = Modifier.fillMaxWidth(pct).height(5.dp).clip(RoundedCornerShape(3.dp)).background(if (st.pendingPieces == 0 && st.totalPieces > 0) EmeraldSuccess else BurnishedGold))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = kotSearch,
                onValueChange = { kotSearch = it },
                placeholder = { Text("Search ticket #, client, tailor, or scan barcode...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    IconButton(
                        onClick = { showScanner = true },
                        modifier = Modifier.testTag("kot_search_scan_button")
                    ) {
                        Icon(
                            Icons.Default.QrCodeScanner,
                            contentDescription = "Scan KOT QR or barcode",
                            tint = GoldDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Color(0xFFDDE3EC),
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().testTag("kot_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All Active", "In Cutting", "Cutting Done", "In Stitching", "Ready").forEach { st ->
                    val active = stageFilter == st
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) NavyObsidian else Color.White,
                        border = BorderStroke(1.dp, if (active) NavyObsidian else Color(0xFFDDE3EC)),
                        modifier = Modifier.clickable { stageFilter = st }
                    ) {
                        Text(
                            st,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) Color.White else NavyObsidian,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        if (tickets.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFDDE3EC))
                ) {
                    Text(
                        if (isTailorLocked) "No active pieces are currently assigned to you." else "No workshop tickets match this filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        }

        items(tickets, key = { "${it.order.id}_${it.item.spec.id}" }) { entry ->
            val o = entry.order
            val s = entry.item.spec
            val m = entry.item.measurements
            val conv = AtelierLogic.computeCutConversion(s.style, s.measurementSystem, m.length)
            val rateBd = AtelierLogic.calculateTailorPieceRate(entry.item, db.settings.tailorPricing)
            val unitWage = rateBd.total
            val kotBreadcrumb = AtelierLogic.buildKotBreadcrumb(s)

            val (nextStage, nextLabel, btnColor) = when (s.itemStatus) {
                "In Cutting" -> Triple("Cutting Done", "Mark Cutting Done →", NavyObsidian)
                "Cutting Done" -> Triple("In Stitching", "Start Stitching →", Color(0xFF1D4ED8))
                "In Stitching" -> Triple("Ready", "Mark Ready for Dispatch →", EmeraldSuccess)
                else -> Triple("", "", EmeraldSuccess)
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFDDE3EC))
            ) {
                Column {
                    // Dark Navy Ticket Header (Matches Screenshots 7 & 9)
                    Row(
                        modifier = Modifier.fillMaxWidth().background(NavyObsidian).padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MonoText("#${o.invoiceNo}", color = BurnishedGold, fontSize = 15, fontWeight = FontWeight.Bold)
                                Text("· ${o.customerName}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            val hdrQty = s.quantity.coerceAtLeast(1)
                            val hdrDone = AtelierLogic.effectiveCompletedPieceNumbers(s).size
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(shape = RoundedCornerShape(6.dp), color = BurnishedGold) {
                                    Text("$hdrQty PCS", color = NavyObsidian, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (hdrDone >= hdrQty) EmeraldSuccess else Color(0xFF1E293B)
                                ) {
                                    Text(
                                        "$hdrDone/$hdrQty DONE",
                                        fontFamily = JetBrainsMonoFamily,
                                        color = if (hdrDone >= hdrQty) Color.White else Color(0xFF6EE7B7),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                if (o.isUrgent) {
                                    Text("URGENT", color = Color(0xFFFCA5A5), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Due: ${o.deliveryDate} · Stage: ${s.itemStatus}", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NavySlate,
                            border = BorderStroke(1.dp, Color(0xFF334155)),
                            modifier = Modifier.clickable { onOpenKotSlip(o, "KOT") }
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.Print, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text("Print KOT", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Bold Summary Pill Strip (Matches Screenshot 7: AR · SADA · TH #3   2 PCS)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = BorderStroke(1.5.dp, NavyObsidian)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(kotBreadcrumb, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = NavyObsidian)
                                Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFFAF2DE)) {
                                    Text("${s.quantity} PCS", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = GoldDark, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                            }
                        }

                        // Highlighted Fabric / Cloth & Tailor Price Card
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFFBF0),
                            border = BorderStroke(1.5.dp, BurnishedGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val isReady = s.itemStatus == "Ready"
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (isReady) EmeraldSuccess else Color.White)
                                        .border(1.5.dp, if (isReady) EmeraldSuccess else Color(0xFF94A3B8), CircleShape)
                                        .clickable { if (nextStage.isNotEmpty()) onUpdateItemStatus(o.id, s.id, nextStage) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isReady) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "FABRIC / CLOTH",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = GoldDark,
                                        letterSpacing = 0.5.sp
                                    )
                                    Text(
                                        "${s.fabric.ifBlank { "Cloth" }}${if (s.fabricColorName.isNotBlank()) " — ${s.fabricColorName}" else ""}${if (s.fabricColorNumber.isNotBlank()) " (#${s.fabricColorNumber})" else ""}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = NavyObsidian
                                    )
                                    Text(
                                        "${s.fabricMeters} · ${s.fabricSource} · Inner: ${s.innerCloth}",
                                        fontSize = 10.5.sp,
                                        color = Color(0xFF475569)
                                    )
                                }
                                if (showTailorStatsAndWages || isTailorLocked) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = NavyObsidian
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalAlignment = Alignment.End
                                        ) {
                                            Text("TAILOR PRICE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE7CFA0))
                                            Text(
                                                "${db.settings.currency} ${unitWage.toInt()}/pc",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White
                                            )
                                            if (s.quantity > 1) {
                                                Text(
                                                    "Tot ${db.settings.currency} ${(unitWage * s.quantity).toInt()}",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF6EE7B7)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Specs Box (Matches Screenshot 7 & 9)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF4F7FB),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                SpecLine("Finish:", s.finishStyle)
                                SpecLine("Size Type:", s.measurementSystem)
                                SpecLine("Pieces:", "${s.quantity} PCS")
                                SpecLine("Fit:", s.fit)
                                SpecLine("Button / Zip:", s.emiratiButtonType)
                                SpecLine("Collar / Work:", "${s.collarType}${if (s.collarShape.isNotBlank() && AtelierLogic.getStyleSkillCategory(s.style) == "kuwaiti") " (${s.collarShape.substringBefore(" (")})" else ""}")
                                if (AtelierLogic.getStyleSkillCategory(s.style) == "kuwaiti") {
                                    SpecLine("Placket / Chain:", s.placketType)
                                    SpecLine("Chest Pocket:", "Model ${AtelierConstants.chestPocketModelNumber(s.chestPocketModel)} · ${s.chestPocketModel}")
                                }
                                if (AtelierLogic.supportsTarboosha(s.style) && s.tarbooshaModelNumber.isNotEmpty()) SpecLine("Tarboosha Model:", "#${s.tarbooshaModelNumber}")
                                SpecLine("Hand Kuwaiti:", if (s.handKuwaiti) "Yes" else "None")
                                SpecLine("Stitch:", s.stitchingType)
                                SpecLine("Mobile Pocket:", s.mobilePocket)
                                if (s.pockets.isNotEmpty()) SpecLine("Side / Inner Pockets:", s.pockets.joinToString(", "))
                            }
                        }
                        if (AtelierLogic.getStyleSkillCategory(s.style) == "kuwaiti") {
                            SelectedChestPocketCard(
                                chestPocketValue = s.chestPocketModel,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (conv.needed) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(AmberSoft).padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = AmberHighlight, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(conv.summaryText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AmberHighlight)
                            }
                        }

                        // Row 1: Length | Shoulder | Hand Len | Open/Righal | N <Neck>
                        // Row 2: Body | Hip | Bottom
                        // Row 3: SADA / PRESS / CHAIN  ·  TH SP / TH SADA
                        TailorKotMeasureBlock(
                            spec = s,
                            measurements = m,
                            conversion = conv
                        )

                        // Highlighted Extra Details: Pockets | Work Tags | Stitch Extras | Special Notes
                        val pocketHighlights = buildList {
                            if (AtelierLogic.shouldShowChestPocket(s)) add("Chest: M${AtelierConstants.chestPocketModelNumber(s.chestPocketModel)} ${s.chestPocketModel}")
                            if (s.mobilePocket.isNotBlank()) add("Mobile: ${s.mobilePocket}")
                            if (s.penPocket.isNotBlank()) add("Pen: ${s.penPocket}")
                            if (s.pockets.isNotEmpty()) add("Side/Inner: ${s.pockets.joinToString(", ")}")
                        }
                        val extraHighlights = buildList {
                            if (s.outStitch) add("Out Stitch")
                            if (s.handCuff) add("Hand Cuff")
                            if (s.handKuwaiti) add("Hand Kuwaiti")
                            if (s.includeKuwaitiTag) add("& Kuwaiti")
                            addAll(s.emiratiWorks)
                            addAll(s.workTags)
                        }.distinct()
                        if (pocketHighlights.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFEEF2FF),
                                border = BorderStroke(1.dp, Color(0xFF818CF8)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                    Text("POCKETS / جيب", fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF4338CA))
                                    Text(pocketHighlights.joinToString("  ·  "), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                                }
                            }
                        }
                        if (extraHighlights.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFEF3C7),
                                border = BorderStroke(1.dp, Color(0xFFD97706)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                    Text("WORK & EXTRAS", fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF92400E))
                                    Text(extraHighlights.joinToString("  ·  "), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                                }
                            }
                        }
                        if (AtelierLogic.supportsTarboosha(s.style) && s.tarbooshaNote.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFDF2F8),
                                border = BorderStroke(1.dp, Color(0xFFDB2777)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("TARBOOSHA: ${s.tarbooshaNote}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = NavyObsidian, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                            }
                        }
                        if (s.notes.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFAF6EC),
                                border = BorderStroke(1.dp, BurnishedGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("NOTE: ${s.notes}", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = NavyObsidian, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                            }
                        }
                        // Bottom Tailor (left) & PCS Corner Badge (right)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("TAILOR", fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, color = MutedSlate)
                                    Text(
                                        s.assignedTailor.ifBlank { "Unassigned" }.substringBefore(" ("),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyObsidian,
                                        maxLines = 1
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = NavyObsidian,
                                    border = BorderStroke(1.2.dp, BurnishedGold)
                                ) {
                                    Text(
                                        "${s.quantity.coerceAtLeast(1)} PCS",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = GoldLight,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        if (s.sketchStrokes.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Collar / Custom Sketch:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldDark)
                                KandooraSketchCanvas(
                                    guide = s.sketchGuide,
                                    strokes = s.sketchStrokes,
                                    onGuideChange = {},
                                    onStrokesChange = {},
                                    readOnly = true,
                                    canvasHeightDp = 135
                                )
                                if (s.drawingNotes.isNotBlank()) {
                                    Text("Sketch Note: ${s.drawingNotes}", fontSize = 11.sp, color = NavyObsidian)
                                }
                            }
                        }
                        if (s.pocketSketchStrokes.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Extra Pocket Drawing:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldDark)
                                KandooraSketchCanvas(
                                    guide = "POCKET_ONLY",
                                    strokes = s.pocketSketchStrokes,
                                    onGuideChange = {},
                                    onStrokesChange = {},
                                    readOnly = true,
                                    canvasHeightDp = 135
                                )
                                if (s.pocketSketchNote.isNotBlank()) {
                                    Text("Pocket Note: ${s.pocketSketchNote}", fontSize = 11.sp, color = NavyObsidian)
                                }
                            }
                        }

                        // Per-Piece Completion Tracker (P1, P2, ... PN) + quick +1 Done
                        val totalQty = s.quantity.coerceAtLeast(1)
                        val doneSet = AtelierLogic.effectiveCompletedPieceNumbers(s)
                        val doneCount = doneSet.size
                        val doneFrac = (doneCount.toFloat() / totalQty.toFloat()).coerceIn(0f, 1f)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, if (doneCount >= totalQty) EmeraldSuccess.copy(alpha = 0.6f) else Color(0xFFE2E8F0))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Completed Pieces: $doneCount / $totalQty",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (doneCount >= totalQty) EmeraldSuccess else NavyObsidian
                                    )
                                    if (doneCount < totalQty) {
                                        Surface(
                                            onClick = { onStepCompletedQty(o.id, s.id, 1) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = EmeraldSuccess,
                                            modifier = Modifier.height(32.dp).testTag("kot_plus_one_${o.id}_${s.id}")
                                        ) {
                                            Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                                Text("+1 Done", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    } else {
                                        Text("All Finished ✓", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = EmeraldSuccess)
                                    }
                                }
                                Box(modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFE2E8F0))) {
                                    Box(modifier = Modifier.fillMaxWidth(doneFrac).height(5.dp).clip(RoundedCornerShape(3.dp)).background(EmeraldSuccess))
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    (1..totalQty).forEach { pNum ->
                                        val isDone = doneSet.contains(pNum)
                                        Surface(
                                            onClick = { onTogglePieceCompleted(o.id, s.id, pNum) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isDone) EmeraldSuccess else Color.White,
                                            border = BorderStroke(1.dp, if (isDone) EmeraldSuccess else Color(0xFFCBD5E1)),
                                            modifier = Modifier.height(34.dp).testTag("kot_piece_${o.id}_${s.id}_$pNum")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                if (isDone) {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                                }
                                                Text(
                                                    "P$pNum",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDone) Color.White else NavyObsidian
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Stage Breadcrumb (Matches Screenshot 9)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.ContentCut, contentDescription = null, modifier = Modifier.size(14.dp), tint = MutedSlate)
                            Text("1. Cut Done ${if (s.itemStatus != "In Cutting") "✓" else ""}", fontSize = 11.sp, color = if (s.itemStatus != "In Cutting") EmeraldSuccess else MutedSlate, fontWeight = FontWeight.SemiBold)
                            Text("→", fontSize = 11.sp, color = MutedSlate)
                            Text("2. Stitching", fontSize = 11.sp, color = if (s.itemStatus == "In Stitching") Color(0xFF1D4ED8) else MutedSlate, fontWeight = FontWeight.SemiBold)
                            Text("→", fontSize = 11.sp, color = MutedSlate)
                            Text("3. Ready", fontSize = 11.sp, color = if (s.itemStatus == "Ready") EmeraldSuccess else MutedSlate, fontWeight = FontWeight.SemiBold)
                        }

                        if (nextStage.isNotEmpty()) {
                            Button(
                                onClick = { onUpdateItemStatus(o.id, s.id, nextStage) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = btnColor, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Text(nextLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showScanner) {
        BarcodeScannerDialog(
            title = "Scan KOT / Invoice Code",
            hint = "Scan order QR code or garment barcode to jump straight to its cutting ticket",
            onResult = { raw ->
                showScanner = false
                val kv = raw.split("|").mapNotNull { seg ->
                    val idx = seg.indexOf(':')
                    if (idx > 0) seg.substring(0, idx).trim().uppercase() to seg.substring(idx + 1).trim() else null
                }.toMap()
                val needle = (kv["INV"] ?: raw.trim()).removePrefix("#")
                kotSearch = needle
            },
            onDismiss = { showScanner = false }
        )
    }
}

@Composable
private fun TailorMiniStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = NavySlate
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
            Text(value, fontFamily = JetBrainsMonoFamily, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun SpecLine(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
        Text(value, fontSize = 11.5.sp, color = Color(0xFF334155))
    }
}

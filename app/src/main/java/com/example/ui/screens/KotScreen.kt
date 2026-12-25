package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AtelierDatabase
import com.example.data.AtelierLogic
import com.example.data.BespokeKandooraItemWithMeasurements
import com.example.data.BespokeOrder
import com.example.data.OrderStatuses
import com.example.ui.components.AtelierDropdown
import com.example.ui.components.MonoText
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

@Composable
fun KotScreen(
    db: AtelierDatabase,
    lockedTailorName: String? = null,
    onUpdateItemStatus: (String, String, String) -> Unit,
    onOpenKotSlip: (BespokeOrder, String) -> Unit
) {
    var stageFilter by remember { mutableStateOf("All Active") }
    var tailorFilter by remember { mutableStateOf("All Master Tailors") }

    val effectiveTailorFilter = lockedTailorName?.takeIf { it.isNotBlank() } ?: tailorFilter
    val isTailorLocked = !lockedTailorName.isNullOrBlank()

    val tickets = remember(db.orders, stageFilter, effectiveTailorFilter) {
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
                if (stOk && tOk) list.add(KotItemEntry(o, it))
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
                    if (isTailorLocked) "My Assigned Jobs (${tickets.size})" else "Cutting & Master KOT (${tickets.size})",
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp)
                )
                Text(
                    if (isTailorLocked) {
                        "Private Tailor View · Only pieces assigned to ${lockedTailorName!!.substringBefore(" (")} are visible"
                    } else {
                        "Live workshop tickets showing Kandoora collar, placket, cuff, tarboosha & 12-point chart"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isTailorLocked) GoldDark else MutedSlate
                )
            }
        }

        if (isTailorLocked) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFAF2DE),
                    border = BorderStroke(1.dp, BurnishedGold)
                ) {
                    Text(
                        "🔒 Locked to $lockedTailorName — Other tailors' orders, measurements, and shop totals are hidden.",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = GoldDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        } else {
            item {
                AtelierDropdown(
                    value = tailorFilter,
                    options = listOf("All Master Tailors") + db.tailors.map { it.name },
                    onSelect = { tailorFilter = it }
                )
            }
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
            val unitWage = if (s.tailorPieceRate > 0) s.tailorPieceRate else rateBd.total
            val prefixCode = if (AtelierLogic.getStyleSkillCategory(s.style) == "kuwaiti") "KW" else "AR"
            val finCode = s.finishStyle.substringBefore(" ").uppercase()
            val thCode = if (s.tarbooshaModelNumber.isNotEmpty()) " · TH #${s.tarbooshaModelNumber}" else ""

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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(shape = RoundedCornerShape(6.dp), color = BurnishedGold) {
                                    Text("${s.quantity} PCS", color = NavyObsidian, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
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
                                Text("$prefixCode · $finCode$thCode", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = NavyObsidian)
                                Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFFAF2DE)) {
                                    Text("${s.quantity} PCS", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = GoldDark, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                            }
                        }

                        // Fabric & Tailor Row
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val isReady = s.itemStatus == "Ready"
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (isReady) EmeraldSuccess else Color.Transparent)
                                    .border(1.5.dp, if (isReady) EmeraldSuccess else Color(0xFF94A3B8), CircleShape)
                                    .clickable { if (nextStage.isNotEmpty()) onUpdateItemStatus(o.id, s.id, nextStage) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isReady) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${s.fabric} — ${s.fabricColorName} (#${s.fabricColorNumber})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    "${s.fabricMeters} · ${s.fabricSource} · Tailor: ${s.assignedTailor.ifEmpty { "Unassigned" }} (AED ${unitWage.toInt()}/pc × ${s.quantity} = Total AED ${(unitWage * s.quantity).toInt()})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSlate
                                )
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
                                SpecLine("Collar / Work:", s.collarType)
                                if (s.tarbooshaModelNumber.isNotEmpty()) SpecLine("Tarboosha Model:", "#${s.tarbooshaModelNumber}")
                                SpecLine("Hand Kuwaiti:", if (s.handKuwaiti) "Yes" else "None")
                                SpecLine("Stitch:", s.stitchingType)
                                SpecLine("Mobile Pocket:", s.mobilePocket)
                                if (s.pockets.isNotEmpty()) SpecLine("Side / Inner Pockets:", s.pockets.joinToString(", "))
                            }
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

                        // 4x3 Measurement Grid (Matches Screenshot 9 EXACTLY!)
                        // Tailor KOT shows converted cutting length ONLY here when Size Type != Model System
                        val kotCutLen = if (conv.needed && conv.cutLength != null) {
                            val cl = conv.cutLength
                            if (cl % 1.0 == 0.0) cl.toInt().toString() else "%.2f".format(cl).trimEnd('0').trimEnd('.')
                        } else {
                            m.length
                        }
                        val cells = listOf(
                            "Length" to kotCutLen, "Shoulder" to m.shoulder, "Chest" to m.chest, "Waist" to m.waist,
                            "Hip" to m.hip, "Bottom" to m.bottomFlare, "Sleeve" to m.sleeve, "Armhole" to m.armhole,
                            "Mid-Sleeve" to m.elbow, "Cuff" to m.cuff, "Neck" to m.neck, "Placket" to m.placketLength
                        )
                        cells.chunked(4).forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { (lbl, value) ->
                                    val isConvertedLen = lbl == "Length" && conv.needed && conv.cutLength != null
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isConvertedLen) AmberSoft else Color(0xFFF6F9FC),
                                        border = BorderStroke(if (isConvertedLen) 1.5.dp else 1.dp, if (isConvertedLen) AmberHighlight else Color(0xFFE2E8F0))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(if (isConvertedLen) "Cut Len" else lbl, fontSize = 9.5.sp, color = if (isConvertedLen) AmberHighlight else MutedSlate, maxLines = 1)
                                            Text(value.ifEmpty { "—" }, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (isConvertedLen) Color(0xFF92400E) else NavyObsidian)
                                            if (isConvertedLen) {
                                                Text("Orig ${m.length}\"", fontSize = 8.5.sp, color = AmberHighlight, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (s.workTags.isNotEmpty()) {
                            Text("Work: ${s.workTags.joinToString(" · ")}", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = GoldDark)
                        }
                        if (s.tarbooshaNote.isNotBlank()) {
                            Text("Tarboosha: ${s.tarbooshaNote}", fontSize = 11.5.sp, color = NavyObsidian)
                        }
                        if (s.notes.isNotBlank()) {
                            Text("Note: ${s.notes}", fontSize = 11.5.sp, color = MutedSlate)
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
}

@Composable
private fun SpecLine(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
        Text(value, fontSize = 11.5.sp, color = Color(0xFF334155))
    }
}

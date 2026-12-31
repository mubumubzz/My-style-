package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AtelierConstants
import com.example.data.AtelierDatabase
import com.example.data.AtelierLogic
import com.example.data.CashSessionRecord
import com.example.data.ExpenseRecord
import com.example.data.OrderStatuses
import com.example.data.PaymentModes
import com.example.data.displayTimestamp
import com.example.data.todayDateStr
import com.example.ui.components.DirhamAmountText
import com.example.ui.components.MonoText
import com.example.ui.components.SelectChip
import com.example.ui.components.shareText
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NavyObsidian
import com.example.util.PdfReportType
import com.example.util.tr
import com.example.util.PdfReportsEngine
import com.example.util.ProductPhotoImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import com.example.ui.theme.GoldLight

@Composable
fun DashboardScreen(
    db: AtelierDatabase,
    activeStaffName: String,
    onAddExpense: (ExpenseRecord) -> Unit,
    onAddCashSession: (CashSessionRecord) -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf("Sales & Cash") }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var expTitle by remember { mutableStateOf("") }
    var expAmountStr by remember { mutableStateOf("") }
    var expMode by remember { mutableStateOf(PaymentModes.CASH) }

    var showCashDialog by remember { mutableStateOf(false) }
    var cashType by remember { mutableStateOf("Opening") }
    var cashAmtStr by remember { mutableStateOf("") }
    var cashNote by remember { mutableStateOf("") }

    val validOrders = remember(db.orders) {
        db.orders.filter { it.status != OrderStatuses.REFUNDED && it.status != OrderStatuses.CANCELLED }
    }
    val validRetailSales = remember(db.retailSales) {
        db.retailSales.filter { it.status != "Refunded" && it.status != "Cancelled" }
    }
    val bespokeRevenue = validOrders.sumOf { it.totalAmount }
    val retailRevenue = validRetailSales.sumOf { it.totalAmount }
    val totalRevenue = bespokeRevenue + retailRevenue
    val bespokePieces = validOrders.sumOf { o -> o.items.sumOf { it.spec.quantity } }
    val totalVat = validOrders.sumOf { it.vatAmount } + validRetailSales.sumOf { it.vatAmount }
    val totalExpenses = db.expenses.sumOf { it.amount }
    val expenseVat = db.expenses.sumOf { it.vatAmount }
    val netVatPayable = (totalVat - expenseVat).coerceAtLeast(0.0)
    val outstandingBalance = validOrders.sumOf { AtelierLogic.orderBalanceDue(it) }

    val cashCollected = validOrders.sumOf {
        (if (it.advancePaymentMode == PaymentModes.CASH) it.advancePaid else 0.0) +
            (if (it.balancePaymentMode == PaymentModes.CASH) it.balancePaid else 0.0)
    } + validRetailSales.sumOf { it.cashAmount }
    val cardCollected = validOrders.sumOf {
        (if (it.advancePaymentMode == PaymentModes.CARD) it.advancePaid else 0.0) +
            (if (it.balancePaymentMode == PaymentModes.CARD) it.balancePaid else 0.0)
    } + validRetailSales.sumOf { it.cardAmount }
    val transferCollected = validOrders.sumOf {
        (if (it.advancePaymentMode == PaymentModes.BANK_TRANSFER) it.advancePaid else 0.0) +
            (if (it.balancePaymentMode == PaymentModes.BANK_TRANSFER) it.balancePaid else 0.0)
    } + validRetailSales.sumOf { it.transferAmount }

    val topStyles = remember(validOrders) {
        val qtyMap = mutableMapOf<String, Int>()
        val revMap = mutableMapOf<String, Double>()
        validOrders.forEach { o ->
            o.items.forEach { it ->
                qtyMap[it.spec.style] = (qtyMap[it.spec.style] ?: 0) + it.spec.quantity
                revMap[it.spec.style] = (revMap[it.spec.style] ?: 0.0) + (it.spec.price * it.spec.quantity)
            }
        }
        qtyMap.keys.map { Triple(it, qtyMap[it] ?: 0, revMap[it] ?: 0.0) }.sortedByDescending { it.third }
    }
    val styleTotalRev = topStyles.sumOf { it.third }.coerceAtLeast(1.0)
    var selectedMonth by remember { mutableStateOf("ALL") }
    val monthOptions = remember(db.orders, db.retailSales, db.expenses) {
        PdfReportsEngine.availableMonths(db)
    }
    val tailorReport = remember(db.orders, db.tailors, db.settings.tailorPricing, selectedMonth) {
        AtelierLogic.buildMonthlyTailorReport(db.orders, db.tailors, db.settings.tailorPricing, selectedMonth)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp)
    ) {
        // Header (Matches Screenshot 8)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Sales & Atelier Dashboard", "لوحة المبيعات والتقارير"), style = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp))
                Text(tr("Bespoke Kandoora performance, cash register, UAE 5% VAT & expenses", "أداء التفصيل والصندوق والضريبة 5% والمصروفات"), style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showCashDialog = true }, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Cash Drawer", "درج النقد"))
                    }
                    Button(
                        onClick = { showExpenseDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = Color.White)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Expense")
                    }
                }
            }
        }

        // 2x2 KPI Grid (Matches Screenshot 8 EXACTLY)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashKpiCard("Total Revenue (Incl. VAT)", AtelierLogic.formatMoney(totalRevenue, db.settings.currency), "${validOrders.size} bespoke · ${db.retailSales.size} retail", Modifier.weight(1f))
                    DashKpiCard("Bespoke Kandoora Sales", AtelierLogic.formatMoney(bespokeRevenue, db.settings.currency), "$bespokePieces pieces ordered", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashKpiCard("Pending Balances", AtelierLogic.formatMoney(outstandingBalance, db.settings.currency), "${validOrders.count { AtelierLogic.orderBalanceDue(it) > 0 }} unpaid order(s)", Modifier.weight(1f))
                    DashKpiCard("Net VAT Payable (5%)", AtelierLogic.formatMoney(netVatPayable, db.settings.currency), "Expenses: ${AtelierLogic.formatMoney(totalExpenses, db.settings.currency)}", Modifier.weight(1f))
                }
            }
        }

        // PDF Reports Download Card (Expenses, VAT, Monthly, Tailor — all A4 PDF)
        item {
            DashGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
                        Text("Download PDF Reports (A4)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SelectChip("All Months", selectedMonth == "ALL", onClick = { selectedMonth = "ALL" })
                    monthOptions.forEach { mk ->
                        SelectChip(mk, selectedMonth == mk, onClick = { selectedMonth = mk })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PdfReportTile("Expense PDF", { PdfReportsEngine.shareReportPdf(context, db, PdfReportType.EXPENSES, selectedMonth) }, { PdfReportsEngine.printReportPdf(context, db, PdfReportType.EXPENSES, selectedMonth) }, Modifier.weight(1f))
                        PdfReportTile("VAT Report PDF", { PdfReportsEngine.shareReportPdf(context, db, PdfReportType.VAT, selectedMonth) }, { PdfReportsEngine.printReportPdf(context, db, PdfReportType.VAT, selectedMonth) }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PdfReportTile("Monthly PDF", { PdfReportsEngine.shareReportPdf(context, db, PdfReportType.MONTHLY, selectedMonth) }, { PdfReportsEngine.printReportPdf(context, db, PdfReportType.MONTHLY, selectedMonth) }, Modifier.weight(1f))
                        PdfReportTile("Tailor PDF", { PdfReportsEngine.shareReportPdf(context, db, PdfReportType.TAILOR, selectedMonth) }, { PdfReportsEngine.printReportPdf(context, db, PdfReportType.TAILOR, selectedMonth) }, Modifier.weight(1f))
                    }
                }
            }
        }

        // Sub-Tabs Pill Bar (Matches Screenshot 8)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFDDE3EC))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Sales & Cash", "Tailor Report", "VAT & Expenses", "Stock (${db.products.size})", "Call Log").forEach { t ->
                        val active = activeTab == t
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = if (active) NavyObsidian else Color.Transparent,
                            modifier = Modifier.clickable { activeTab = t }
                        ) {
                            Text(
                                t,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) Color.White else NavyObsidian,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        when {
            activeTab == "Sales & Cash" -> {
                // Top Kandoora Styles Card (Matches Screenshots 6 & 8)
                item {
                    DashGlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.TrendingUp, contentDescription = null, tint = GoldDark, modifier = Modifier.size(18.dp))
                            Text("Top Kandoora Styles", style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        topStyles.forEach { (style, count, rev) ->
                            val pct = ((rev / styleTotalRev) * 100).toInt()
                            Column(modifier = Modifier.padding(vertical = 5.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("$style · $count pcs", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                    MonoText("${AtelierLogic.formatMoney(rev, db.settings.currency)} ($pct%)", fontSize = 12)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFFEDF2F7))) {
                                    Box(modifier = Modifier.fillMaxWidth((rev / styleTotalRev).toFloat().coerceIn(0.05f, 1f)).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(BurnishedGold))
                                }
                            }
                        }
                    }
                }

                // Cash vs Card & Bank Collected (Matches Screenshot 6 EXACTLY!)
                item {
                    DashGlassCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Cash vs Card & Bank Collected", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                            Text("Log Closing →", color = GoldDark, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { cashType = "Closing"; showCashDialog = true })
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniCollectTile("Cash", AtelierLogic.formatMoney(cashCollected, db.settings.currency), Modifier.weight(1f))
                            MiniCollectTile("Card", AtelierLogic.formatMoney(cardCollected, db.settings.currency), Modifier.weight(1f))
                            MiniCollectTile("Bank Transfer", AtelierLogic.formatMoney(transferCollected, db.settings.currency), Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Recent Cash Drawer Logs", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                        Spacer(modifier = Modifier.height(6.dp))
                        db.cashSessions.take(4).forEach { cs ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${cs.type} · ${cs.staffName} (${cs.timestampDisplay})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                MonoText(AtelierLogic.formatMoney(cs.amount, db.settings.currency), fontSize = 12)
                            }
                        }
                    }
                }

                // Tailor Fair-Queue & Piece Wages (Matches Screenshot 6 EXACTLY!)
                item {
                    DashGlassCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Tailor Fair-Queue & Piece Wages", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                            Text("Open Monthly Report →", color = GoldDark, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { activeTab = "Tailor Report" })
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        tailorReport.forEach { r ->
                            val pct = if (r.totalPieces > 0) (r.completedPieces.toFloat() / r.totalPieces.toFloat()).coerceIn(0f, 1f) else 0f
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE6ECF4))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(r.tailorName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            Text(
                                                "Done: ${r.completedPieces} / ${r.totalPieces} pcs · Pending: ${r.pendingPieces}",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (r.pendingPieces == 0 && r.totalPieces > 0) EmeraldSuccess else GoldDark
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            MonoText(AtelierLogic.formatMoney(r.totalWages, db.settings.currency), fontSize = 13, fontWeight = FontWeight.Bold)
                                            Text(
                                                "Earned: ${AtelierLogic.formatCompactMoney(r.completedWages, db.settings.currency)}",
                                                fontSize = 10.sp,
                                                color = EmeraldSuccess
                                            )
                                        }
                                    }
                                    Box(modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFEDF2F7))) {
                                        Box(modifier = Modifier.fillMaxWidth(pct).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(if (r.pendingPieces == 0 && r.totalPieces > 0) EmeraldSuccess else BurnishedGold))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            activeTab == "Tailor Report" -> {
                item {
                    DashGlassCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Monthly Tailor Report", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { PdfReportsEngine.shareReportPdf(context, db, PdfReportType.TAILOR, selectedMonth) },
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = CrimsonError)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("PDF", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val csv = AtelierLogic.buildTailorReportCsv(tailorReport, selectedMonth, db.settings.currency)
                                        shareText(context, "Tailor Wages CSV", csv)
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("CSV", fontSize = 12.sp)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        tailorReport.forEach { r ->
                            val pct = if (r.totalPieces > 0) (r.completedPieces.toFloat() / r.totalPieces.toFloat()).coerceIn(0f, 1f) else 0f
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE6ECF4))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(r.tailorName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text(
                                                "Stitched: ${r.completedPieces} / ${r.totalPieces} pcs · Pending: ${r.pendingPieces}",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (r.pendingPieces == 0 && r.totalPieces > 0) EmeraldSuccess else GoldDark
                                            )
                                            Text(
                                                "AR:${r.arabicPieces} · KW:${r.kuwaitiPieces} · <48\":${r.under48Count} · 48+\":${r.over48Count} · Bath:${r.bathCount}",
                                                fontSize = 10.5.sp,
                                                color = MutedSlate
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            MonoText(AtelierLogic.formatMoney(r.totalWages, db.settings.currency), fontSize = 13, color = NavyObsidian, fontWeight = FontWeight.Bold)
                                            Text(
                                                "Done: ${AtelierLogic.formatCompactMoney(r.completedWages, db.settings.currency)}",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = EmeraldSuccess
                                            )
                                        }
                                    }
                                    Box(modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFEDF2F7))) {
                                        Box(modifier = Modifier.fillMaxWidth(pct).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(if (r.pendingPieces == 0 && r.totalPieces > 0) EmeraldSuccess else BurnishedGold))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            activeTab == "VAT & Expenses" -> {
                item {
                    DashGlassCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("UAE 5% VAT Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { PdfReportsEngine.shareReportPdf(context, db, PdfReportType.VAT, selectedMonth) },
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp), tint = CrimsonError)
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("VAT PDF", fontSize = 11.sp)
                                }
                                OutlinedButton(
                                    onClick = { PdfReportsEngine.shareReportPdf(context, db, PdfReportType.EXPENSES, selectedMonth) },
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp), tint = CrimsonError)
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Exp PDF", fontSize = 11.sp)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Output VAT: ${AtelierLogic.formatMoney(totalVat, db.settings.currency)}  ·  Input VAT: ${AtelierLogic.formatMoney(expenseVat, db.settings.currency)}  ·  Net Payable: ${AtelierLogic.formatMoney(netVatPayable, db.settings.currency)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                }
                items(db.expenses, key = { it.id }) { e ->
                    DashGlassCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(e.title, style = MaterialTheme.typography.titleSmall)
                                Text("${e.category} · ${e.paymentMode} · ${e.dateIso}", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                            }
                            MonoText(AtelierLogic.formatMoney(e.amount, db.settings.currency), fontSize = 14, color = CrimsonError)
                        }
                    }
                }
            }

            activeTab.startsWith("Stock") -> {
                val totalPcs = db.products.sumOf { it.stock }
                val totalCostVal = db.products.sumOf { it.costPrice * it.stock }
                val totalSellVal = db.products.sumOf { it.price * it.stock }
                val estProfitVal = totalSellVal - totalCostVal
                item {
                    DashGlassCard {
                        Text("Stock Valuation Summary", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("TOTAL PCS", fontSize = 9.sp, color = MutedSlate, fontWeight = FontWeight.Bold)
                                MonoText("$totalPcs pcs", fontSize = 14)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("COST VALUE", fontSize = 9.sp, color = MutedSlate, fontWeight = FontWeight.Bold)
                                DirhamAmountText(amount = totalCostVal, currency = db.settings.currency, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NavyObsidian, fontFamily = JetBrainsMonoFamily)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("SELLING VALUE", fontSize = 9.sp, color = MutedSlate, fontWeight = FontWeight.Bold)
                                DirhamAmountText(amount = totalSellVal, currency = db.settings.currency, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GoldDark, fontFamily = JetBrainsMonoFamily)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Est. Stock Profit (${db.products.size} SKUs)", fontSize = 11.sp, color = MutedSlate)
                            DirhamAmountText(amount = estProfitVal, currency = db.settings.currency, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = EmeraldSuccess, fontFamily = JetBrainsMonoFamily)
                        }
                    }
                }
                items(db.products, key = { it.id }) { p ->
                    val costAmt = p.costPrice * p.stock
                    val sellAmt = p.price * p.stock
                    val profAmt = sellAmt - costAmt
                    DashGlassCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            ProductPhotoImage(
                                imageBase64 = p.imageBase64,
                                imageKey = p.imageKey,
                                contentDescription = p.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${p.sku} · Code: ${p.barcode}", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                            }
                            MonoText("${p.stock} pcs", fontSize = 13, color = if (p.stock <= 5) CrimsonError else EmeraldSuccess)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("COST / PC", fontSize = 8.5.sp, color = MutedSlate, fontWeight = FontWeight.Bold)
                                DirhamAmountText(amount = p.costPrice, currency = db.settings.currency, fontSize = 11.5.sp, color = NavyObsidian, fontFamily = JetBrainsMonoFamily)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("SELL / PC", fontSize = 8.5.sp, color = MutedSlate, fontWeight = FontWeight.Bold)
                                DirhamAmountText(amount = p.price, currency = db.settings.currency, fontSize = 11.5.sp, color = GoldDark, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFamily)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("COST AMT", fontSize = 8.5.sp, color = MutedSlate, fontWeight = FontWeight.Bold)
                                DirhamAmountText(amount = costAmt, currency = db.settings.currency, fontSize = 11.5.sp, color = NavyObsidian, fontFamily = JetBrainsMonoFamily)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("SELL AMT", fontSize = 8.5.sp, color = MutedSlate, fontWeight = FontWeight.Bold)
                                DirhamAmountText(amount = sellAmt, currency = db.settings.currency, fontSize = 11.5.sp, color = EmeraldSuccess, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFamily)
                            }
                        }
                        if (profAmt > 0.0 || p.stock > 0) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Est. Profit:", fontSize = 10.sp, color = MutedSlate)
                                DirhamAmountText(amount = profAmt, currency = db.settings.currency, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = if (profAmt >= 0) EmeraldSuccess else CrimsonError, fontFamily = JetBrainsMonoFamily)
                            }
                        }
                    }
                }
            }

            else -> {
                items(db.callLogs, key = { it.id }) { cl ->
                    DashGlassCard {
                        Text("${cl.type}: ${cl.customerName} (${cl.customerPhone})", style = MaterialTheme.typography.titleSmall)
                        Text("${cl.dateTimeDisplay} by ${cl.calledBy} · ${cl.note}", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    }
                }
            }
        }
    }

    if (showExpenseDialog) {
        AlertDialog(
            onDismissRequest = { showExpenseDialog = false },
            title = { Text("Add Atelier Expense") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = expTitle, onValueChange = { expTitle = it }, label = { Text("Expense title") }, singleLine = true)
                    OutlinedTextField(value = expAmountStr, onValueChange = { expAmountStr = it }, label = { Text("Amount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentModes.SIMPLE.forEach { m -> SelectChip(m, expMode == m, onClick = { expMode = m }) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = expAmountStr.toDoubleOrNull() ?: 0.0
                    if (expTitle.isNotBlank() && amt > 0) {
                        onAddExpense(ExpenseRecord(AtelierLogic.uid("exp"), expTitle.trim(), AtelierConstants.EXPENSE_CATEGORIES.first(), amt, true, AtelierLogic.extractIncludedVat(amt, db.settings.vatRate), expMode, "", activeStaffName, todayDateStr()))
                        expTitle = ""; expAmountStr = ""; showExpenseDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showExpenseDialog = false }) { Text("Cancel") } }
        )
    }

    if (showCashDialog) {
        AlertDialog(
            onDismissRequest = { showCashDialog = false },
            title = { Text("Cash Drawer Log") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Opening", "Cash In", "Cash Out", "Closing").forEach { t -> SelectChip(t, cashType == t, onClick = { cashType = t }) }
                    }
                    OutlinedTextField(value = cashAmtStr, onValueChange = { cashAmtStr = it }, label = { Text("Amount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(value = cashNote, onValueChange = { cashNote = it }, label = { Text("Note") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = cashAmtStr.toDoubleOrNull() ?: 0.0
                    if (amt > 0) {
                        onAddCashSession(CashSessionRecord(AtelierLogic.uid("cs"), todayDateStr(), activeStaffName, cashType, amt, cashNote, displayTimestamp()))
                        cashAmtStr = ""; cashNote = ""; showCashDialog = false
                    }
                }) { Text("Record") }
            },
            dismissButton = { TextButton(onClick = { showCashDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun DashKpiCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, Color(0xFFDDE3EC))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MutedSlate, maxLines = 1)
            MonoText(value, fontSize = 17, fontWeight = FontWeight.Bold, color = NavyObsidian)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MutedSlate, maxLines = 1)
        }
    }
}

@Composable
private fun DashGlassCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.82f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) { content() }
    }
}

@Composable
private fun MiniCollectTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE6ECF4))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSlate, maxLines = 1)
            MonoText(value, fontSize = 12, fontWeight = FontWeight.Bold, color = NavyObsidian)
        }
    }
}

@Composable
private fun PdfReportTile(
    title: String,
    onSavePdf: () -> Unit,
    onPrintPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFDDE3EC))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = NavyObsidian, maxLines = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onSavePdf,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = Color.White),
                    modifier = Modifier.weight(1f).height(40.dp).testTag("save_${title.lowercase().replace(" ", "_")}")
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = GoldLight, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPrintPdf,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Print", fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

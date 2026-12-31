package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AtelierDatabase
import com.example.data.AtelierLogic
import com.example.data.BespokeOrder
import com.example.data.CustomerSummary
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.components.AtelierCard
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.dialPhone
import com.example.ui.components.openWhatsApp
import com.example.util.ContactsHelper
import com.example.util.tr
import com.example.util.PdfPrintEngine
import com.example.util.RealBarcode128Image
import com.example.util.RealQrCodeImage
import com.example.util.ShopLogoImage
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyObsidian

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClientsScreen(
    db: AtelierDatabase,
    onReorderClient: (BespokeOrder) -> Unit,
    onLogCall: (String, String, String?, String, String) -> Unit,
    onNewOrder: () -> Unit = {},
    onOpenSlip: (BespokeOrder, String) -> Unit = { _, _ -> },
    showFinancialTotals: Boolean = true,
    pendingScanClientKey: String? = null,
    onPendingScanConsumed: () -> Unit = {},
    onShowToast: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("ALL") }
    var historyClient by remember { mutableStateOf<CustomerSummary?>(null) }
    var qrClient by remember { mutableStateOf<CustomerSummary?>(null) }
    var showScanner by remember { mutableStateOf(false) }
    var showCallerLookup by remember { mutableStateOf(false) }
    var callerQuery by remember { mutableStateOf("") }

    val allCustomers = remember(db.orders) { AtelierLogic.aggregateCustomers(db.orders) }

    LaunchedEffect(pendingScanClientKey, allCustomers) {
        if (!pendingScanClientKey.isNullOrBlank()) {
            val match = allCustomers.find { it.key == pendingScanClientKey }
            if (match != null) {
                search = match.name
                filterTab = "ALL"
                historyClient = match
            }
            onPendingScanConsumed()
        }
    }

    fun handleClientScan(raw: String) {
        val code = raw.trim()
        if (code.isBlank()) return
        val kv = mutableMapOf<String, String>()
        val parts = code.split("|")
        parts.forEach { seg ->
            val idx = seg.indexOf(':')
            if (idx > 0) kv[seg.substring(0, idx).trim().uppercase()] = seg.substring(idx + 1).trim()
        }
        val parsedKey = kv["CLIENT"].orEmpty()
        val parsedInv = kv["INV"] ?: if (parts.size >= 2 && !parts[1].contains(":")) parts[1].trim() else ""
        val parsedName = kv["NAME"] ?: if (parts.size >= 3 && !parts[2].contains(":")) parts[2].trim() else ""
        val parsedPhone = kv["TEL"] ?: if (parts.size >= 4 && !parts[3].contains(":")) parts[3].trim() else ""
        val digits = (parsedPhone.ifBlank { code }).filter { it.isDigit() }

        var match = if (parsedKey.isNotBlank()) allCustomers.find { it.key == parsedKey } else null
        if (match == null) {
            val invNeedle = parsedInv.ifBlank { code }.uppercase().removePrefix("#")
            val ord = db.orders.find { it.invoiceNo.uppercase().removePrefix("#") == invNeedle }
            if (ord != null) {
                val oKey = ord.customerPhone.filter { it.isDigit() || it == '+' }
                    .ifBlank { ord.customerName.trim().lowercase() }
                match = allCustomers.find { it.key == oKey }
            }
        }
        if (match == null && digits.length >= 6) {
            match = allCustomers.find { c ->
                val cDigits = c.phone.filter { it.isDigit() }
                cDigits.isNotBlank() && (cDigits.contains(digits) || digits.contains(cDigits))
            }
        }
        if (match == null) {
            val nameNeedle = parsedName.ifBlank { code }.lowercase()
            match = allCustomers.find { it.name.lowercase().contains(nameNeedle) }
        }

        if (match != null) {
            search = match.name
            filterTab = "ALL"
            historyClient = match
            onShowToast("Found client: ${match.name}")
        } else {
            search = parsedPhone.ifBlank { parsedName.ifBlank { code } }
            filterTab = "ALL"
            onShowToast("Scanned \"$code\" — filtered contacts.")
        }
    }

    val readyCount = allCustomers.count { it.readinessTone == "ready" }
    val pendingCount = allCustomers.count { it.readinessTone != "ready" }
    val totalPendingBal = allCustomers.sumOf { it.outstandingDue }

    val customers = remember(allCustomers, search, filterTab) {
        val q = search.trim().lowercase()
        allCustomers.filter { c ->
            val tabOk = when (filterTab) {
                "READY" -> c.readinessTone == "ready"
                "PENDING" -> c.readinessTone != "ready"
                "VIP" -> c.vipTier == "Platinum" || c.vipTier == "Gold" || c.ordersCount >= 2
                "DUE" -> c.outstandingDue > 0.01
                else -> true
            }
            val qOk = q.isEmpty() ||
                c.name.lowercase().contains(q) ||
                c.phone.contains(q) ||
                c.orders.any { it.invoiceNo.lowercase().contains(q) }
            tabOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "${tr("Clients", "العملاء")} (${allCustomers.size})",
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp)
                )
                Text(
                    tr("Client directory, order readiness, saved measurements & quick repeat orders", "سجل العملاء وحالة الطلبات والمقاسات المحفوظة وإعادة الطلب"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { showScanner = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, GoldDark),
                        modifier = Modifier.height(48.dp).testTag("clients_scan_qr_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan Client QR", tint = GoldDark, modifier = Modifier.size(18.dp))
                            Text("Scan QR", color = GoldDark, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                    Surface(
                        onClick = { callerQuery = ""; showCallerLookup = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.height(48.dp).testTag("clients_caller_lookup_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Default.ContactPhone, contentDescription = "Caller ID Last Bill Lookup", modifier = Modifier.size(18.dp))
                            Text("Caller Bill", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                    Surface(
                        onClick = { ContactsHelper.exportAllClientsVcard(context, allCustomers, db.settings) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.height(48.dp).testTag("clients_export_vcf_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = "Export all contacts with last bill", modifier = Modifier.size(18.dp))
                            Text("Save All", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                    Surface(
                        onClick = onNewOrder,
                        shape = RoundedCornerShape(12.dp),
                        color = NavyObsidian,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("New Order", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }

        // 2x2 KPI Summary Grid matching screenshot #11
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ClientKpiCard("Total Clients", "${allCustomers.size}", NavyObsidian, Modifier.weight(1f))
                    ClientKpiCard("Ready for Pickup", "$readyCount", EmeraldSuccess, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ClientKpiCard("In Cutting / Stitching", "$pendingCount", GoldDark, Modifier.weight(1f))
                    if (showFinancialTotals) {
                        ClientKpiCard(
                            "Pending Balance",
                            AtelierLogic.formatMoney(totalPendingBal, db.settings.currency),
                            CrimsonError,
                            Modifier.weight(1f)
                        )
                    } else {
                        ClientKpiCard(
                            "VIP Clients",
                            "${allCustomers.count { it.vipTier == "Platinum" || it.vipTier == "Gold" || it.ordersCount >= 2 }}",
                            GoldDark,
                            Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Filter Card
        item {
            AtelierCard(padding = 12.dp) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    buildList {
                        add("ALL" to "All (${allCustomers.size})")
                        add("READY" to "Ready ($readyCount)")
                        add("PENDING" to "Not Ready ($pendingCount)")
                        add("VIP" to "VIP")
                        if (showFinancialTotals) add("DUE" to "Balance Due")
                    }.forEach { (key, label) ->
                        val sel = filterTab == key
                        Surface(
                            onClick = { filterTab = key },
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) NavyObsidian else MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = if (sel) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    label,
                                    fontSize = 12.sp,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search name, phone, or invoice #...", fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = { showScanner = true },
                        shape = RoundedCornerShape(12.dp),
                        color = NavyObsidian,
                        modifier = Modifier.size(52.dp).testTag("clients_search_scan_qr_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.QrCodeScanner,
                                contentDescription = "Scan Customer QR Code",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        items(customers, key = { it.key }) { c ->
            val (readyBg, readyFg) = when (c.readinessTone) {
                "ready" -> EmeraldSoft to EmeraldSuccess
                else -> AmberSoft to AmberHighlight
            }
            val loyalty = remember(c.phone, c.name, db.orders, db.retailSales, db.settings.loyaltyEnabled, db.settings.loyaltyEarnPer100Aed, db.settings.loyaltyRedeemValuePerPoint) {
                AtelierLogic.customerLoyaltySummary(c.phone, c.name, db.orders, db.retailSales, db.settings)
            }
            AtelierCard(padding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.name, style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp), fontWeight = FontWeight.Bold)
                        Text(c.phone, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusPill(c.readinessLabel, readyBg, readyFg)
                        if (db.settings.loyaltyEnabled) {
                            StatusPill("★ ${loyalty.availablePoints} pts = ${AtelierLogic.formatMoney(loyalty.valueAed, db.settings.currency)}", Color(0xFFFAF3E0), GoldDark)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                // 3-Column Stat Box matching screenshot #10
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ClientMiniStat("Orders", "${c.ordersCount}", MaterialTheme.colorScheme.onSurface)
                        if (showFinancialTotals) {
                            ClientMiniStat("Spent", "${c.totalSpent.toInt()}", GoldDark)
                            ClientMiniStat("Due", "${c.outstandingDue.toInt()}", if (c.outstandingDue > 0) CrimsonError else EmeraldSuccess)
                        } else {
                            ClientMiniStat("Ready", if (c.readinessTone == "ready") "Yes" else "No", if (c.readinessTone == "ready") EmeraldSuccess else GoldDark)
                            ClientMiniStat("Tier", c.vipTier, GoldDark)
                        }
                    }
                }

                c.lastOrder?.let { last ->
                    val firstItem = last.items.firstOrNull()
                    if (firstItem != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Last (${last.invoiceNo}): ${firstItem.spec.style} · ${firstItem.spec.fabric} (${firstItem.spec.fabricColorName}) · L ${firstItem.measurements.length}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = {
                            onLogCall(c.name, c.phone, c.lastOrder?.invoiceNo, "Call", "CRM outreach call")
                            dialPhone(context, c.phone)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text("Call", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Surface(
                        onClick = {
                            val msg = AtelierLogic.buildClientGreetingWhatsAppMessage(
                                clientName = c.name,
                                shopName = db.settings.name,
                                shopNameAr = AtelierLogic.shopNameAr(db.settings),
                                loyaltyAvailablePoints = if (db.settings.loyaltyEnabled) loyalty.availablePoints else 0
                            )
                            onLogCall(c.name, c.phone, c.lastOrder?.invoiceNo, "WhatsApp", "Sent greeting message")
                            openWhatsApp(context, AtelierLogic.toUaeWhatsappUrl(c.phone, msg))
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldSuccess,
                        modifier = Modifier.height(40.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Text("WhatsApp", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    Surface(
                        onClick = { historyClient = c },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text("History (${c.ordersCount})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Surface(
                        onClick = { qrClient = c },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, GoldDark),
                        modifier = Modifier.height(48.dp).testTag("client_qr_button")
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.QrCode2, contentDescription = "Show Customer QR Code", tint = GoldDark, modifier = Modifier.size(16.dp))
                            Text("QR", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GoldDark)
                        }
                    }

                    Surface(
                        onClick = {
                            ContactsHelper.saveCustomerToContacts(
                                context = context,
                                name = c.name,
                                phone = c.phone,
                                lastInvoiceNo = c.lastOrder?.invoiceNo,
                                shopName = db.settings.name,
                                note = "${c.vipTier} · ${c.lastOrder?.status.orEmpty()}"
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.height(48.dp).testTag("client_save_contact_button")
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.PersonAdd, contentDescription = "Save to Phone Contacts with last bill number", modifier = Modifier.size(16.dp))
                            Text("Save Contact", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    c.lastOrder?.let { last ->
                        Surface(
                            onClick = { onReorderClient(last) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                Text("Same Size", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            c.lastOrder?.let(onReorderClient) ?: onNewOrder()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = NavyObsidian,
                        modifier = Modifier.height(40.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Text("Order", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }

    historyClient?.let { client ->
        AlertDialog(
            onDismissRequest = { historyClient = null },
            title = { Text("${client.name} · Orders (${client.ordersCount})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    client.orders.forEach { o ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${o.invoiceNo} · ${o.status}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        if (showFinancialTotals) {
                                            "${o.createdAtIso.take(10)} · ${AtelierLogic.formatMoney(o.totalAmount, db.settings.currency)}"
                                        } else {
                                            "${o.createdAtIso.take(10)} · Due ${o.deliveryDate}"
                                        },
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = {
                                    historyClient = null
                                    onOpenSlip(o, "ALL")
                                }) {
                                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Print", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    if (showFinancialTotals) {
                        HorizontalDivider()
                        Text("Total Spent: ${AtelierLogic.formatMoney(client.totalSpent, db.settings.currency)}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    if (db.settings.loyaltyEnabled) {
                        val hLoyalty = AtelierLogic.customerLoyaltySummary(client.phone, client.name, db.orders, db.retailSales, db.settings)
                        Text(
                            "★ Loyalty: ${hLoyalty.availablePoints} pts (${AtelierLogic.formatMoney(hLoyalty.valueAed, db.settings.currency)}) · Earned ${hLoyalty.earnedPoints} · Redeemed ${hLoyalty.redeemedPoints}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            color = GoldDark
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { historyClient = null }) { Text("Close") }
            }
        )
    }

    qrClient?.let { client ->
        val cLoyalty = remember(client, db.orders, db.retailSales, db.settings.loyaltyEnabled, db.settings.loyaltyEarnPer100Aed, db.settings.loyaltyRedeemValuePerPoint) {
            AtelierLogic.customerLoyaltySummary(client.phone, client.name, db.orders, db.retailSales, db.settings)
        }
        val isLoyPass = db.settings.loyaltyEnabled
        val passId = remember(client, isLoyPass) {
            if (isLoyPass) AtelierLogic.buildLoyaltyBarcode(client.phone, client.key)
            else (client.lastOrder?.invoiceNo ?: client.phone).filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "CLIENT" }
        }
        val qrPayload = remember(client, cLoyalty, db.settings, isLoyPass) {
            if (isLoyPass) AtelierLogic.buildLoyaltyQrPayload(client.name, client.phone, client.key, cLoyalty, db.settings)
            else PdfPrintEngine.buildClientQrPayload(client, db.settings)
        }
        val waPassMsg = remember(client, cLoyalty, db.settings) {
            AtelierLogic.buildLoyaltyPassWhatsAppMessage(client.name, client.phone, client.key, cLoyalty, db.settings)
        }
        val hasWalletUrl = db.settings.walletPassBaseUrl.trim().let {
            it.startsWith("https://", true) || it.startsWith("http://", true)
        }
        AlertDialog(
            onDismissRequest = { qrClient = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ShopLogoImage(
                        settings = db.settings,
                        contentDescription = db.settings.name,
                        modifier = Modifier.size(34.dp)
                    )
                    Column {
                        Text(client.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            (if (isLoyPass) "Loyalty Pass · " else "Customer QR Pass · ") + client.phone,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isLoyPass) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NavyObsidian,
                            border = BorderStroke(1.5.dp, GoldDark),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "AVAILABLE LOYALTY · الرصيد المتاح",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE7CFA0)
                                )
                                Text(
                                    "★ ${cLoyalty.availablePoints} pts = ${AtelierLogic.formatMoney(cLoyalty.valueAed, db.settings.currency)}",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    "ID: $passId",
                                    fontSize = 10.5.sp,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.5.dp, GoldDark)
                    ) {
                        Box(modifier = Modifier.padding(10.dp)) {
                            RealQrCodeImage(content = qrPayload, size = 164.dp)
                        }
                    }
                    RealBarcode128Image(
                        code = passId,
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    )
                    Text(
                        "${client.vipTier} · ${client.ordersCount} Orders" +
                            if (showFinancialTotals && client.outstandingDue > 0.01) " · Due ${AtelierLogic.formatMoney(client.outstandingDue, db.settings.currency)}" else "",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        color = NavyObsidian
                    )
                    if (isLoyPass) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = {
                                    val ok = PdfPrintEngine.shareLoyaltyPassPng(context, client, cLoyalty, db.settings, waPassMsg)
                                    if (!ok) onShowToast("Could not share Loyalty Pass image.")
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = NavyObsidian,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("share_loyalty_pass_png_button")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                    Text("Share Card", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE7CFA0), maxLines = 1)
                                }
                            }
                            Surface(
                                onClick = {
                                    onLogCall(client.name, client.phone, client.lastOrder?.invoiceNo, "WhatsApp", "Sent Loyalty Pass")
                                    openWhatsApp(context, AtelierLogic.toUaeWhatsappUrl(client.phone, waPassMsg))
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = EmeraldSuccess,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("send_loyalty_pass_wa_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                    Icon(Icons.Default.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("WhatsApp", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                                }
                            }
                        }
                        Text(
                            if (hasWalletUrl) "Apple Wallet & Google Wallet links are included in WhatsApp message."
                            else "Share Card sends a PNG pass with QR/Barcode via WhatsApp. Add a Wallet Server URL in Settings for .pkpass / Google Wallet links.",
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            "Scan this QR in Clients, POS, or Orders to instantly load ${client.name}.",
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { PdfPrintEngine.printClientQrCard(context, client, db.settings, if (isLoyPass) cLoyalty else null) },
                    modifier = Modifier.testTag("print_client_qr_button")
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isLoyPass) "Print Pass" else "Print QR")
                }
            },
            dismissButton = {
                TextButton(onClick = { qrClient = null }) { Text("Close") }
            }
        )
    }

    if (showScanner) {
        BarcodeScannerDialog(
            title = "Scan Client QR / Barcode",
            hint = "Point camera at a Customer QR Pass, receipt QR, invoice barcode (#K-1001), or pick a photo.",
            onResult = { code ->
                showScanner = false
                handleClientScan(code)
            },
            onDismiss = { showScanner = false }
        )
    }

    if (showCallerLookup) {
        val qDigits = callerQuery.filter { it.isDigit() }
        val qLow = callerQuery.trim().lowercase()
        val matchedCallers = remember(allCustomers, callerQuery) {
            if (qLow.isBlank()) allCustomers.take(5)
            else allCustomers.filter { c ->
                val cd = c.phone.filter { it.isDigit() }
                (qDigits.length >= 3 && cd.contains(qDigits)) ||
                    c.name.lowercase().contains(qLow) ||
                    c.orders.any { it.invoiceNo.lowercase().contains(qLow) }
            }.take(5)
        }
        AlertDialog(
            onDismissRequest = { showCallerLookup = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.ContactPhone, contentDescription = null, tint = GoldDark)
                    Text("Caller ID · Last Bill Popup", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Save customers via \"Save Contact\" or \"Save All\" so your phone automatically shows their name & last bill (e.g. Ali [K-1004]) on incoming calls!",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = callerQuery,
                        onValueChange = { callerQuery = it },
                        label = { Text("Enter caller phone number or name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("caller_lookup_input")
                    )
                    matchedCallers.forEach { c ->
                        val last = c.lastOrder
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.2.dp, GoldDark.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(c.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(last?.invoiceNo ?: "—", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = GoldDark, fontSize = 13.sp)
                                }
                                Text(
                                    "${c.phone} · ${last?.status ?: "No order"}" +
                                        if (showFinancialTotals && c.outstandingDue > 0.01) " · Due ${AtelierLogic.formatMoney(c.outstandingDue, db.settings.currency)}" else "",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    last?.let { o ->
                                        TextButton(onClick = {
                                            showCallerLookup = false
                                            onOpenSlip(o, "ALL")
                                        }) { Text("Open Bill", fontSize = 12.sp) }
                                    }
                                    TextButton(onClick = {
                                        ContactsHelper.saveCustomerToContacts(
                                            context = context,
                                            name = c.name,
                                            phone = c.phone,
                                            lastInvoiceNo = last?.invoiceNo,
                                            shopName = db.settings.name
                                        )
                                    }) { Text("Save Contact", fontSize = 12.sp, color = GoldDark) }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCallerLookup = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun ClientKpiCard(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    AtelierCard(modifier = modifier, padding = 12.dp) {
        Text(label, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            value,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun ClientMiniStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontFamily = JetBrainsMonoFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

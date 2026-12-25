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
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Print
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
import com.example.ui.components.AtelierCard
import com.example.ui.components.StatusPill
import com.example.ui.components.dialPhone
import com.example.ui.components.openWhatsApp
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
    showFinancialTotals: Boolean = true
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("ALL") }
    var historyClient by remember { mutableStateOf<CustomerSummary?>(null) }

    val allCustomers = remember(db.orders) { AtelierLogic.aggregateCustomers(db.orders) }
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
                    "Clients (${allCustomers.size})",
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp)
                )
                Text(
                    "Client directory, order readiness, saved measurements & quick repeat orders",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    onClick = onNewOrder,
                    shape = RoundedCornerShape(12.dp),
                    color = NavyObsidian,
                    modifier = Modifier.height(44.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text("New Client Order", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search client name, phone, or invoice #...", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(customers, key = { it.key }) { c ->
            val (readyBg, readyFg) = when (c.readinessTone) {
                "ready" -> EmeraldSoft to EmeraldSuccess
                else -> AmberSoft to AmberHighlight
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
                    StatusPill(c.readinessLabel, readyBg, readyFg)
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
                            val msg = "Assalamu Alaikum ${c.name}, greetings from ${db.settings.name}! How may we assist you with your next kandoora?"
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
                        modifier = Modifier.height(40.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text("History (${c.ordersCount})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                }
            },
            confirmButton = {
                TextButton(onClick = { historyClient = null }) { Text("Close") }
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

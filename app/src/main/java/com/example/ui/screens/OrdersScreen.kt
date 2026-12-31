package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.util.ContactsHelper
import com.example.util.tr
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AtelierDatabase
import com.example.data.AtelierLogic
import com.example.data.BespokeOrder
import com.example.data.OrderStatuses
import com.example.data.PaymentModes
import com.example.data.ShopSettings
import com.example.ui.components.AtelierCard
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.OrderMeasurementEditDialog
import com.example.ui.components.SelectChip
import com.example.ui.components.dialPhone
import com.example.ui.components.openWhatsApp
import com.example.ui.components.shareText
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.AtelierBlue
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyObsidian
import java.time.Instant
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrdersScreen(
    db: AtelierDatabase,
    onUpdateStatus: (String, String) -> Unit,
    onSettleAndDeliver: (String, Double, String) -> Unit,
    onRefundOrder: (String, Double, String) -> Unit,
    onCancelOrder: (String, String) -> Unit = { _, _ -> },
    onDeleteOrder: (String) -> Unit,
    onOpenSlip: (BespokeOrder, String) -> Unit,
    onLogCall: (String, String, String?, String, String) -> Unit,
    onNewOrder: () -> Unit = {},
    onReorderOrder: (BespokeOrder) -> Unit = {},
    onTogglePieceCompleted: (String, String, Int) -> Unit = { _, _, _ -> },
    onMarkReminderSent: (String) -> Unit = {},
    onUpdateSettings: ((ShopSettings) -> ShopSettings) -> Unit = {},
    onUpdateOrder: (BespokeOrder) -> Unit = {}
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf("ORDERS") }
    var filterStatus by remember { mutableStateOf("All Statuses") }
    var showScanner by remember { mutableStateOf(false) }

    var settleTarget by remember { mutableStateOf<BespokeOrder?>(null) }
    var settleAmountStr by remember { mutableStateOf("") }
    var settleMode by remember { mutableStateOf(PaymentModes.CASH) }
    var refundTarget by remember { mutableStateOf<BespokeOrder?>(null) }
    var refundReason by remember { mutableStateOf("") }
    var refundAmountStr by remember { mutableStateOf("") }
    var cancelTarget by remember { mutableStateOf<BespokeOrder?>(null) }
    var cancelReason by remember { mutableStateOf("") }
    var editTarget by remember { mutableStateOf<BespokeOrder?>(null) }

    fun daysAgo(iso: String): Long = try {
        ChronoUnit.DAYS.between(Instant.parse(iso), Instant.now()).coerceAtLeast(0)
    } catch (_: Exception) {
        0L
    }

    val vipPhones = remember(db.orders) {
        AtelierLogic.aggregateCustomers(db.orders)
            .filter { it.vipTier == "Platinum" || it.vipTier == "Gold" || it.ordersCount >= 2 }
            .map { it.phone }
            .toSet()
    }
    val reminderInterval = db.settings.reminderIntervalDays.coerceAtLeast(1)
    val reminderDueOrders = remember(db.orders, reminderInterval) {
        AtelierLogic.readyOrdersNeedingReminder(db.orders, reminderInterval)
    }
    val oldPendingCount = remember(db.orders) {
        db.orders.count {
            it.status != OrderStatuses.DELIVERED &&
                it.status != OrderStatuses.REFUNDED &&
                it.status != OrderStatuses.CANCELLED &&
                daysAgo(it.createdAtIso) >= 7
        }
    }

    val filtered = remember(db.orders, search, activeTab, filterStatus, vipPhones, reminderInterval) {
        val q = search.trim().lowercase()
        db.orders.filter { o ->
            val tabOk = when (activeTab) {
                "REMINDERS" -> o.status == OrderStatuses.READY
                "VIP" -> vipPhones.contains(o.customerPhone)
                "OLD" -> o.status != OrderStatuses.DELIVERED &&
                    o.status != OrderStatuses.REFUNDED &&
                    o.status != OrderStatuses.CANCELLED &&
                    daysAgo(o.createdAtIso) >= 7
                else -> true
            }
            val stOk = activeTab == "REMINDERS" || filterStatus == "All Statuses" || o.status == filterStatus
            val qOk = q.isEmpty() ||
                o.invoiceNo.lowercase().contains(q) ||
                o.customerName.lowercase().contains(q) ||
                o.customerPhone.contains(q) ||
                o.items.any { it.spec.barcode.lowercase().contains(q) }
            tabOk && stOk && qOk
        }.let { list ->
            if (activeTab == "REMINDERS") {
                list.sortedByDescending { AtelierLogic.isReadyReminderDue(it, reminderInterval) }
            } else list
        }
    }

    fun handleScanResult(raw: String) {
        val code = raw.trim()
        val parts = code.split("|")
        val kv = mutableMapOf<String, String>()
        parts.forEach { seg ->
            val idx = seg.indexOf(':')
            if (idx > 0) kv[seg.substring(0, idx).trim().uppercase()] = seg.substring(idx + 1).trim()
        }
        val extracted = kv["INV"]
            ?: (if (parts.size >= 2 && !parts[1].contains(":")) parts[1].trim() else null)
            ?: code
        val norm = extracted.replace("#", "")
        val matched = db.orders.find { o ->
            o.invoiceNo.equals(extracted, ignoreCase = true) ||
                o.invoiceNo.replace("#", "").equals(norm, ignoreCase = true) ||
                o.items.any { it.spec.barcode.equals(extracted, ignoreCase = true) }
        }
        search = matched?.invoiceNo ?: extracted
        if (matched != null) {
            onOpenSlip(matched, "DELIVERY")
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
                    "${tr("Orders & Delivery", "الطلبات والتسليم")} (${db.orders.size})",
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp)
                )
                Text(
                    tr("Track bespoke Kandoora orders, balance settlements, VIP clients & 7+ day pickups", "تتبع طلبات التفصيل والرصيد المتبقي والتنبيهات"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { showScanner = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.height(48.dp).testTag("orders_scan_barcode_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Scan QR / Code", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                    Surface(
                        onClick = onNewOrder,
                        shape = RoundedCornerShape(12.dp),
                        color = NavyObsidian,
                        modifier = Modifier.height(44.dp).testTag("orders_new_order_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("New Order", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Filter Card matching screenshot #15
        item {
            AtelierCard(padding = 12.dp) {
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
                            "ORDERS" to "Orders (${db.orders.size})",
                            "REMINDERS" to "Remind (${reminderDueOrders.size})",
                            "VIP" to "VIP (${vipPhones.size})",
                            "OLD" to "7+d ($oldPendingCount)"
                        ).forEach { (key, label) ->
                            val sel = activeTab == key
                            Surface(
                                onClick = { activeTab = key },
                                shape = RoundedCornerShape(9.dp),
                                color = if (sel) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent,
                                modifier = Modifier.weight(1f).height(38.dp).testTag("orders_tab_$key")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        label,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (key == "REMINDERS" && reminderDueOrders.isNotEmpty() && !sel) AmberHighlight
                                            else if (sel) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search invoice #, barcode, name, mobile...", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        androidx.compose.material3.IconButton(
                            onClick = { showScanner = true },
                            modifier = Modifier.testTag("orders_search_scan_button")
                        ) {
                            Icon(
                                Icons.Default.QrCodeScanner,
                                contentDescription = "Scan invoice QR or barcode",
                                tint = GoldDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (listOf("All Statuses") + OrderStatuses.ALL).forEach { st ->
                        val sel = filterStatus == st
                        Surface(
                            onClick = { filterStatus = st },
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) NavyObsidian else MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = if (sel) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    st,
                                    fontSize = 12.sp,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Weekly Pickup Reminder Banner / Controls
        if (activeTab == "REMINDERS") {
            item {
                AtelierCard(padding = 12.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = AmberHighlight, modifier = Modifier.size(18.dp))
                                Column {
                                    Text("Weekly Ready Pickup Reminders", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Text(
                                        "${reminderDueOrders.size} ready order(s) due every $reminderInterval days",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    val summary = AtelierLogic.buildWeeklyReminderSummary(
                                        db.orders, db.settings.name, db.settings.currency, reminderInterval
                                    )
                                    shareText(context, "Weekly Pickup Reminders", summary)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = NavyObsidian,
                                modifier = Modifier.height(36.dp).testTag("share_weekly_reminders_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Text("Share List", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Interval:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            listOf(3 to "3 Days", 7 to "Weekly (7d)", 14 to "14 Days").forEach { (days, lbl) ->
                                val active = reminderInterval == days
                                Surface(
                                    onClick = { onUpdateSettings { it.copy(reminderIntervalDays = days) } },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) NavyObsidian else MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, if (active) BurnishedGold else MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        lbl,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (reminderDueOrders.isNotEmpty()) {
            item {
                Surface(
                    onClick = { activeTab = "REMINDERS" },
                    shape = RoundedCornerShape(14.dp),
                    color = AmberHighlight.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, AmberHighlight.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("weekly_reminder_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = AmberHighlight, modifier = Modifier.size(18.dp))
                            Text(
                                "${reminderDueOrders.size} ready order(s) need weekly pickup reminder",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AmberHighlight
                            )
                        }
                        Text("Send →", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                AtelierCard {
                    Text(
                        "No orders match this filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { order ->
            val bal = AtelierLogic.orderBalanceDue(order)
            val age = daysAgo(order.createdAtIso)
            val statusColor = when (order.status) {
                OrderStatuses.READY -> EmeraldSuccess
                OrderStatuses.DELIVERED -> MaterialTheme.colorScheme.onSurfaceVariant
                OrderStatuses.REFUNDED, OrderStatuses.CANCELLED -> CrimsonError
                OrderStatuses.IN_CUTTING -> AmberHighlight
                else -> AtelierBlue
            }
            val readinessPrefix = when (order.status) {
                OrderStatuses.READY -> "Ready"
                OrderStatuses.DELIVERED -> "Delivered"
                OrderStatuses.REFUNDED -> "Refunded"
                OrderStatuses.CANCELLED -> "Cancelled"
                else -> "Not Ready · ${order.status}"
            }

            AtelierCard(padding = 14.dp) {
                // Header line: #K-1001 · Name · phone
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        order.invoiceNo,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = GoldDark
                    )
                    Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        order.customerName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        order.customerPhone,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))

                // Status · Due · Age · Urgent
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Text(readinessPrefix, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = statusColor)
                    Text("· Due: ${order.deliveryDate}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("· ${age}d ago", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (order.isUrgent) {
                        Text("Urgent", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CrimsonError)
                    }
                }
                if ((order.status == OrderStatuses.REFUNDED || order.status == OrderStatuses.CANCELLED) && !order.refundReason.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CrimsonError.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.35f))
                    ) {
                        val prefix = if (order.status == OrderStatuses.REFUNDED) {
                            "Refunded ${AtelierLogic.formatMoney(order.refundAmount, db.settings.currency)}"
                        } else {
                            "Cancelled"
                        }
                        Text(
                            "$prefix · ${order.refundReason}${order.refundedDateIso?.let { " ($it)" } ?: ""}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CrimsonError,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (order.status == OrderStatuses.READY) {
                    val isDue = AtelierLogic.isReadyReminderDue(order, reminderInterval)
                    val remLabel = when {
                        order.lastReminderSentIso.isBlank() -> "Pickup reminder due (every ${reminderInterval}d)"
                        isDue -> "Weekly reminder due · Last ${AtelierLogic.daysSinceIso(order.lastReminderSentIso)}d ago (#${order.reminderCount})"
                        else -> "Reminder sent ${AtelierLogic.daysSinceIso(order.lastReminderSentIso)}d ago (#${order.reminderCount})"
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDue) AmberHighlight.copy(alpha = 0.14f) else EmeraldSuccess.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, if (isDue) AmberHighlight.copy(alpha = 0.45f) else EmeraldSuccess.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = if (isDue) AmberHighlight else EmeraldSuccess,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                remLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDue) AmberHighlight else EmeraldSuccess
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                // Big Money Total + Discount + Balance Due
                Text(
                    AtelierLogic.formatMoney(order.totalAmount, db.settings.currency),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (order.discountAmount > 0.0) {
                    val discTag = AtelierLogic.formatDiscountTag(order.discountType, order.discountValue)
                    Text(
                        "Discount${if (discTag.isNotEmpty()) " ($discTag)" else ""}: -${AtelierLogic.formatMoney(order.discountAmount, db.settings.currency)}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldSuccess
                    )
                }
                Text(
                    if (bal > 0.01) "Balance ${AtelierLogic.formatMoney(bal, db.settings.currency)}" else "Paid in Full",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (bal > 0.01) CrimsonError else EmeraldSuccess
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Overall Order Piece Progress Bar
                val orderTotalPcs = AtelierLogic.orderTotalPieces(order)
                val orderDonePcs = AtelierLogic.orderCompletedPieces(order)
                val orderFrac = if (orderTotalPcs > 0) (orderDonePcs.toFloat() / orderTotalPcs.toFloat()).coerceIn(0f, 1f) else 0f
                val allOrderDone = orderDonePcs >= orderTotalPcs && orderTotalPcs > 0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Piece Progress",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (allOrderDone) EmeraldSuccess.copy(alpha = 0.14f) else AmberHighlight.copy(alpha = 0.14f)
                    ) {
                        Text(
                            "$orderDonePcs / $orderTotalPcs Done",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (allOrderDone) EmeraldSuccess else AmberHighlight,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(orderFrac)
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (allOrderDone) EmeraldSuccess else BurnishedGold)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                // Piece summary box with individual piece completion chips (P1, P2, ... PN)
                val canTogglePieces = order.status != OrderStatuses.REFUNDED && order.status != OrderStatuses.CANCELLED && order.status != OrderStatuses.DELIVERED
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    order.items.forEach { item ->
                        val dotColor = try {
                            Color(android.graphics.Color.parseColor(item.spec.fabricColorHex))
                        } catch (_: Exception) {
                            Color.White
                        }
                        val qty = item.spec.quantity.coerceAtLeast(1)
                        val doneNums = if (order.status == OrderStatuses.READY || order.status == OrderStatuses.DELIVERED) {
                            (1..qty).toSet()
                        } else {
                            AtelierLogic.effectiveCompletedPieceNumbers(item.spec)
                        }
                        val itemAllDone = doneNums.size >= qty
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (itemAllDone) EmeraldSuccess.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                            .border(1.dp, Color(0xFFCBD5E1), CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${item.spec.style} × $qty",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            "${item.spec.fabric} · ${item.spec.assignedTailor.ifBlank { "Unassigned" }.substringBefore(" (")}",
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (itemAllDone) EmeraldSuccess.copy(alpha = 0.14f) else NavyObsidian.copy(alpha = 0.08f)
                                    ) {
                                        Text(
                                            "${doneNums.size}/$qty",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (itemAllDone) EmeraldSuccess else NavyObsidian,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    (1..qty).forEach { pNum ->
                                        val isDone = doneNums.contains(pNum)
                                        Surface(
                                            onClick = {
                                                if (canTogglePieces) onTogglePieceCompleted(order.id, item.spec.id, pNum)
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isDone) EmeraldSuccess else MaterialTheme.colorScheme.surfaceContainerLowest,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isDone) EmeraldSuccess else MaterialTheme.colorScheme.outline
                                            ),
                                            modifier = Modifier
                                                .height(34.dp)
                                                .testTag("order_piece_${order.id}_${item.spec.id}_$pNum")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                if (isDone) {
                                                    Icon(
                                                        Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                                Text(
                                                    "P$pNum",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDone) Color.White else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                // Pill buttons: Call | WhatsApp | 3-in-1 Print | Reorder
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OrderPillButton(
                        icon = Icons.Default.Call,
                        label = "Call",
                        onClick = {
                            onLogCall(order.customerName, order.customerPhone, order.invoiceNo, "Call", "Order follow-up call")
                            dialPhone(context, order.customerPhone)
                        }
                    )
                    OrderPillButton(
                        icon = Icons.Default.Chat,
                        label = "WhatsApp",
                        tint = EmeraldSuccess,
                        borderColor = EmeraldSuccess.copy(alpha = 0.5f),
                        onClick = {
                            val msg = AtelierLogic.buildOrderStatusWhatsAppMessage(
                                order = order,
                                shopName = db.settings.name,
                                shopNameAr = AtelierLogic.shopNameAr(db.settings),
                                currency = db.settings.currency
                            )
                            onLogCall(order.customerName, order.customerPhone, order.invoiceNo, "WhatsApp", "Sent order status update")
                            openWhatsApp(context, AtelierLogic.toUaeWhatsappUrl(order.customerPhone, msg))
                        }
                    )
                    if (order.status == OrderStatuses.READY) {
                        val isDue = AtelierLogic.isReadyReminderDue(order, reminderInterval)
                        OrderPillButton(
                            icon = Icons.Default.NotificationsActive,
                            label = if (isDue) "Send Reminder" else "Remind Again",
                            tint = AmberHighlight,
                            borderColor = AmberHighlight.copy(alpha = 0.6f),
                            onClick = {
                                val msg = AtelierLogic.buildPickupReminderMessage(
                                    order = order,
                                    shopName = db.settings.name,
                                    currency = db.settings.currency,
                                    shopNameAr = AtelierLogic.shopNameAr(db.settings)
                                )
                                onMarkReminderSent(order.id)
                                openWhatsApp(context, AtelierLogic.toUaeWhatsappUrl(order.customerPhone, msg))
                            }
                        )
                    }
                    OrderPillButton(
                        icon = Icons.Default.Print,
                        label = "3-in-1 Print",
                        onClick = { onOpenSlip(order, "ALL") }
                    )
                    OrderPillButton(
                        icon = Icons.Default.PersonAdd,
                        label = "Save Contact",
                        onClick = {
                            ContactsHelper.saveCustomerToContacts(
                                context = context,
                                name = order.customerName,
                                phone = order.customerPhone,
                                lastInvoiceNo = order.invoiceNo,
                                shopName = db.settings.name,
                                note = order.status
                            )
                        }
                    )
                    if (order.status != OrderStatuses.CANCELLED && order.status != OrderStatuses.REFUNDED) {
                        OrderPillButton(
                            icon = Icons.Default.Edit,
                            label = "Edit Meas.",
                            tint = GoldDark,
                            borderColor = BurnishedGold.copy(alpha = 0.65f),
                            onClick = { editTarget = order }
                        )
                    }
                    OrderPillButton(
                        icon = Icons.Default.Refresh,
                        label = "Reorder",
                        onClick = { onReorderOrder(order) }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                // Bottom action row: Ready | Settle & Deliver | Cancel | Refund | Delete
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val isClosed = order.status == OrderStatuses.REFUNDED || order.status == OrderStatuses.CANCELLED
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!isClosed && order.status != OrderStatuses.READY && order.status != OrderStatuses.DELIVERED) {
                            Button(
                                onClick = { onUpdateStatus(order.id, OrderStatuses.READY) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.height(40.dp).testTag("order_ready_${order.invoiceNo}")
                            ) {
                                Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Ready", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        if (!isClosed && order.status != OrderStatuses.DELIVERED) {
                            Button(
                                onClick = {
                                    settleTarget = order
                                    settleAmountStr = if (bal > 0) bal.toInt().toString() else "0"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.height(40.dp).testTag("order_settle_${order.invoiceNo}")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Settle & Deliver", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (!isClosed) {
                                Surface(
                                    onClick = { cancelTarget = order; cancelReason = "" },
                                    shape = RoundedCornerShape(10.dp),
                                    color = CrimsonError.copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.45f)),
                                    modifier = Modifier.height(38.dp).testTag("order_cancel_${order.invoiceNo}")
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                        Text("Cancel", color = CrimsonError, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                                Surface(
                                    onClick = {
                                        val paid = order.advancePaid + order.balancePaid
                                        refundTarget = order
                                        refundAmountStr = if (paid > 0) (if (paid % 1.0 == 0.0) paid.toInt().toString() else "%.2f".format(paid)) else "0"
                                        refundReason = ""
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = AmberHighlight.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, AmberHighlight.copy(alpha = 0.55f)),
                                    modifier = Modifier.height(38.dp).testTag("order_refund_${order.invoiceNo}")
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                        Text("Refund", color = AmberHighlight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                        IconButton(onClick = { onDeleteOrder(order.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete order", tint = CrimsonError)
                        }
                    }
                }
            }
        }
    }

    if (showScanner) {
        BarcodeScannerDialog(
            title = "Scan Order Barcode / QR",
            hint = "Scan Delivery Print QR or Barcode to instantly open the order & print slip",
            onResult = { code ->
                showScanner = false
                handleScanResult(code)
            },
            onDismiss = { showScanner = false }
        )
    }

    settleTarget?.let { order ->
        val bal = AtelierLogic.orderBalanceDue(order)
        AlertDialog(
            onDismissRequest = { settleTarget = null },
            title = { Text("Settle & Deliver · ${order.invoiceNo}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Client: ${order.customerName}")
                    Text("Outstanding Balance: ${AtelierLogic.formatMoney(bal, db.settings.currency)}", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = settleAmountStr,
                        onValueChange = { settleAmountStr = it },
                        label = { Text("Amount Collected (${db.settings.currency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentModes.SIMPLE.forEach { m ->
                            SelectChip(m, settleMode == m, onClick = { settleMode = m })
                        }
                    }
                }
            },
            confirmButton = {
                GoldPrimaryButton(text = "Confirm Delivery", onClick = {
                    val amt = settleAmountStr.toDoubleOrNull() ?: bal
                    onSettleAndDeliver(order.id, amt, settleMode)
                    settleTarget = null
                })
            },
            dismissButton = { TextButton(onClick = { settleTarget = null }) { Text("Cancel") } }
        )
    }

    refundTarget?.let { order ->
        val paid = order.advancePaid + order.balancePaid
        AlertDialog(
            onDismissRequest = { refundTarget = null },
            title = { Text("Refund Order · ${order.invoiceNo}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Client: ${order.customerName}")
                    Text("Total Paid: ${AtelierLogic.formatMoney(paid, db.settings.currency)}", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = refundAmountStr,
                        onValueChange = { refundAmountStr = it },
                        label = { Text("Refund Amount (${db.settings.currency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("refund_amount_input")
                    )
                    OutlinedTextField(
                        value = refundReason,
                        onValueChange = { refundReason = it },
                        label = { Text("Refund reason") },
                        placeholder = { Text("e.g., Customer returned / fabric issue") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("refund_reason_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val amt = refundAmountStr.toDoubleOrNull() ?: paid
                        onRefundOrder(order.id, amt, refundReason.ifBlank { "Customer refunded" })
                        refundTarget = null
                    },
                    modifier = Modifier.testTag("confirm_refund_button")
                ) { Text("Confirm Refund", color = AmberHighlight, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { refundTarget = null }) { Text("Close") } }
        )
    }

    cancelTarget?.let { order ->
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            title = { Text("Cancel Order · ${order.invoiceNo}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cancel order for ${order.customerName}? It will be removed from revenue, pending balance, and tailor counts.")
                    OutlinedTextField(
                        value = cancelReason,
                        onValueChange = { cancelReason = it },
                        label = { Text("Cancel reason") },
                        placeholder = { Text("e.g., Client cancelled / wrong entry") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("cancel_reason_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCancelOrder(order.id, cancelReason.ifBlank { "Order cancelled" })
                        cancelTarget = null
                    },
                    modifier = Modifier.testTag("confirm_cancel_order_button")
                ) { Text("Confirm Cancel", color = CrimsonError, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { cancelTarget = null }) { Text("Keep Order") } }
        )
    }

    editTarget?.let { order ->
        OrderMeasurementEditDialog(
            order = order,
            db = db,
            onSave = { updated -> onUpdateOrder(updated) },
            onDismiss = { editTarget = null }
        )
    }
}

@Composable
private fun OrderPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.height(40.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tint, maxLines = 1)
        }
    }
}

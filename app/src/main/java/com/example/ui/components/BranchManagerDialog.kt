package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Upload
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BranchInfo
import com.example.data.BranchSummary
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyObsidian

@Composable
fun BranchManagerDialog(
    branches: List<BranchInfo>,
    activeBranchId: String,
    summaries: List<BranchSummary>,
    currency: String,
    onSwitchBranch: (String) -> Unit,
    onCreateBranch: (
        label: String,
        shopName: String,
        address: String,
        phone: String,
        trn: String,
        webhookUrl: String,
        orderPrefix: String,
        orderStart: Int,
        posPrefix: String,
        posStart: Int
    ) -> Unit,
    onUpdateBranch: (
        branchId: String,
        label: String,
        shopName: String,
        address: String,
        phone: String,
        trn: String,
        webhookUrl: String,
        orderPrefix: String,
        orderStart: Int,
        posPrefix: String,
        posStart: Int
    ) -> Unit,
    onDeleteBranch: (String) -> Unit,
    onAddItemToBranch: (BranchInfo) -> Unit = {},
    onExportAllBranches: () -> Unit,
    onImportAllBranches: () -> Unit = {},
    onExportAllItemsCsv: () -> Unit = {},
    isSyncingCloud: Boolean = false,
    cloudStatus: String = "",
    onSyncCloud: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var mode by remember { mutableStateOf("LIST") } // LIST | TOTALS | CREATE | EDIT
    var editingBranch by remember { mutableStateOf<BranchInfo?>(null) }

    var label by remember { mutableStateOf("") }
    var shopName by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var trn by remember { mutableStateOf("") }
    var webhookUrl by remember { mutableStateOf("") }
    var orderPrefix by remember { mutableStateOf("K-") }
    var orderStart by remember { mutableStateOf("1001") }
    var posPrefix by remember { mutableStateOf("R-") }
    var posStart by remember { mutableStateOf("1") }

    fun openCreate() {
        editingBranch = null
        label = ""
        shopName = ""
        address = ""
        phone = ""
        trn = ""
        webhookUrl = ""
        orderPrefix = "K-"
        orderStart = "1001"
        posPrefix = "R-"
        posStart = "1"
        mode = "CREATE"
    }

    fun openEdit(b: BranchInfo) {
        editingBranch = b
        label = b.label
        shopName = b.shopName
        address = b.address
        phone = b.phone
        trn = b.trn
        webhookUrl = b.webhookUrl
        orderPrefix = b.orderBillPrefix.ifBlank { "K-" }
        orderStart = b.orderStartNumber.coerceAtLeast(1).toString()
        posPrefix = b.posBillPrefix.ifBlank { "R-" }
        posStart = b.posStartNumber.coerceAtLeast(1).toString()
        mode = "EDIT"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(shape = RoundedCornerShape(10.dp), color = NavyObsidian) {
                            Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Store, contentDescription = null, tint = GoldLight, modifier = Modifier.size(20.dp))
                            }
                        }
                        Column {
                            Text(
                                text = when (mode) {
                                    "CREATE" -> "Add New Branch"
                                    "EDIT" -> "Edit Branch"
                                    "TOTALS" -> "All Branches Overview"
                                    else -> "Branches & Multi-Shop"
                                },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = NavyObsidian
                            )
                            Text(
                                text = "${branches.size} isolated branch(es) · Owner access",
                                fontSize = 10.5.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("branch_dialog_close_button")) {
                        Icon(Icons.Default.Close, contentDescription = "Close branches", tint = NavyObsidian)
                    }
                }

                if (mode == "LIST" || mode == "TOTALS") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SelectChip(
                            label = "Branches (${branches.size})",
                            selected = mode == "LIST",
                            onClick = { mode = "LIST" },
                            modifier = Modifier.weight(1f).testTag("branch_tab_list")
                        )
                        SelectChip(
                            label = "All Totals",
                            selected = mode == "TOTALS",
                            onClick = { mode = "TOTALS" },
                            modifier = Modifier.weight(1f).testTag("branch_tab_totals")
                        )
                    }
                }

                when (mode) {
                    "LIST" -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFAF8F3),
                            border = BorderStroke(1.dp, Color(0xFFD9D1C0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Permanent Cloud Sync: Every branch is saved to Google Sheets so it stays even after closing, reinstalling, or opening the web app.",
                                    fontSize = 11.sp,
                                    color = Color(0xFF475569)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when {
                                            isSyncingCloud -> "Syncing all branches with cloud..."
                                            cloudStatus.isNotBlank() -> cloudStatus
                                            else -> "Tap Sync to pull branches from cloud"
                                        },
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSyncingCloud) GoldDark else EmeraldSuccess,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = onSyncCloud,
                                        enabled = !isSyncingCloud,
                                        colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = GoldLight),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(48.dp).testTag("branch_sync_cloud_button")
                                    ) {
                                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(if (isSyncingCloud) "Syncing" else "Sync Cloud", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        branches.forEach { br ->
                            val isActive = br.id == activeBranchId
                            val sum = summaries.find { it.branch.id == br.id }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isActive) Color(0xFFFAF6EC) else Color(0xFFF8FAFC),
                                border = BorderStroke(if (isActive) 1.5.dp else 1.dp, if (isActive) BurnishedGold else Color(0xFFCBD5E1)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(br.label, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = NavyObsidian)
                                                if (isActive) {
                                                    StatusPill("ACTIVE", EmeraldSoft, EmeraldSuccess)
                                                }
                                            }
                                            Text(br.shopName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = GoldDark)
                                            if (br.address.isNotBlank()) {
                                                Text(br.address, fontSize = 10.5.sp, color = Color(0xFF64748B), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                            if (br.phone.isNotBlank()) {
                                                Text(br.phone, fontSize = 10.5.sp, fontFamily = JetBrainsMonoFamily, color = Color(0xFF475569))
                                            }
                                            Text(
                                                "Order: #${br.orderBillPrefix.ifBlank { "K-" }}${br.orderStartNumber.coerceAtLeast(1)}  ·  POS: #${br.posBillPrefix.ifBlank { "R-" }}${br.posStartNumber.coerceAtLeast(1)}",
                                                fontSize = 10.sp,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                color = GoldDark
                                            )
                                        }
                                    }
                                    if (sum != null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            BranchMiniStat("Orders", sum.orderCount.toString(), Modifier.weight(1f))
                                            BranchMiniStat("Stock SKUs", "${sum.productCount} (${sum.stockPieces})", Modifier.weight(1f))
                                            Column(modifier = Modifier.weight(1.2f)) {
                                                Text("TOTAL SALES", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                                                DirhamAmountText(amount = sum.totalRevenue, currency = currency, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NavyObsidian, fontFamily = JetBrainsMonoFamily)
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (!isActive) {
                                            Button(
                                                onClick = { onSwitchBranch(br.id); onDismiss() },
                                                colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = GoldLight),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f).height(48.dp).testTag("branch_switch_${br.id}")
                                            ) {
                                                Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Open Branch", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = EmeraldSoft,
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Currently Open", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EmeraldSuccess)
                                                }
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { openEdit(br) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(48.dp).testTag("branch_edit_${br.id}")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit branch", modifier = Modifier.size(16.dp))
                                        }
                                        if (br.id != "main" && branches.size > 1) {
                                            OutlinedButton(
                                                onClick = { onDeleteBranch(br.id) },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.height(48.dp).testTag("branch_delete_${br.id}")
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete branch", tint = CrimsonError, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    Button(
                                        onClick = { onAddItemToBranch(br) },
                                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = Color.White),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("branch_add_item_${br.id}")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add Item to ${br.label}", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { openCreate() },
                                colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = GoldLight),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.2f).height(48.dp).testTag("branch_add_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add New Branch", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onExportAllItemsCsv,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("branch_export_items_csv_button")
                            ) {
                                Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Items Sheet", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onExportAllBranches,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("branch_export_all_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Backup All (.json)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onImportAllBranches,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("branch_restore_all_button")
                            ) {
                                Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Restore All", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }

                    "TOTALS" -> {
                        val grandRev = summaries.sumOf { it.totalRevenue }
                        val grandCollected = summaries.sumOf { it.totalCollected }
                        val grandDue = summaries.sumOf { it.totalDue }
                        val grandExpenses = summaries.sumOf { it.expensesTotal }
                        val grandStockCost = summaries.sumOf { it.stockCostValue }
                        val grandStockSell = summaries.sumOf { it.stockSellValue }
                        val grandOrders = summaries.sumOf { it.orderCount }
                        val grandPcs = summaries.sumOf { it.stockPieces }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = NavyObsidian,
                            border = BorderStroke(1.dp, BurnishedGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("GRAND TOTAL · ALL ${branches.size} BRANCHES", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = GoldLight, letterSpacing = 0.6.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.weight(1f)) {
                                        Text("TOTAL REVENUE", fontSize = 8.5.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                                        DirhamAmountText(amount = grandRev, currency = currency, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, fontFamily = JetBrainsMonoFamily)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text("COLLECTED", fontSize = 8.5.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                                        DirhamAmountText(amount = grandCollected, currency = currency, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF6EE7B7), fontFamily = JetBrainsMonoFamily)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.weight(1f)) {
                                        Text("PENDING DUE", fontSize = 8.5.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                                        DirhamAmountText(amount = grandDue, currency = currency, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFCA5A5), fontFamily = JetBrainsMonoFamily)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text("EXPENSES", fontSize = 8.5.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                                        DirhamAmountText(amount = grandExpenses, currency = currency, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GoldLight, fontFamily = JetBrainsMonoFamily)
                                    }
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.weight(1f)) {
                                        Text("STOCK COST ($grandPcs pcs)", fontSize = 8.5.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                                        DirhamAmountText(amount = grandStockCost, currency = currency, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White, fontFamily = JetBrainsMonoFamily)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text("STOCK SELL VALUE", fontSize = 8.5.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                                        DirhamAmountText(amount = grandStockSell, currency = currency, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GoldLight, fontFamily = JetBrainsMonoFamily)
                                    }
                                }
                                Text("$grandOrders total order(s) across all branches", fontSize = 10.5.sp, color = Color(0xFFCBD5E1))
                            }
                        }

                        summaries.forEach { sum ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${sum.branch.label} · ${sum.branch.shopName}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = NavyObsidian, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        StatusPill("${sum.orderCount} orders", Color(0xFFE2E8F0), NavyObsidian)
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Revenue:", fontSize = 11.5.sp, color = Color(0xFF475569))
                                        DirhamAmountText(amount = sum.totalRevenue, currency = currency, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NavyObsidian, fontFamily = JetBrainsMonoFamily)
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Collected / Due:", fontSize = 11.5.sp, color = Color(0xFF475569))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            DirhamAmountText(amount = sum.totalCollected, currency = currency, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = EmeraldSuccess, fontFamily = JetBrainsMonoFamily)
                                            Text("/", fontSize = 11.sp, color = Color(0xFF94A3B8))
                                            DirhamAmountText(amount = sum.totalDue, currency = currency, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = CrimsonError, fontFamily = JetBrainsMonoFamily)
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Stock (${sum.stockPieces} pcs):", fontSize = 11.5.sp, color = Color(0xFF475569))
                                        DirhamAmountText(amount = sum.stockSellValue, currency = currency, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = GoldDark, fontFamily = JetBrainsMonoFamily)
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onExportAllBranches,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export All Branches Backup (.json)", fontWeight = FontWeight.Bold)
                        }
                    }

                    "CREATE", "EDIT" -> {
                        val isEdit = mode == "EDIT"
                        if (!isEdit) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Fresh Empty Branch: Starts with 0 orders, 0 customers, and 0 stock. Only your Owner login carries over so you can manage all branches from one app.",
                                    fontSize = 11.sp,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = label,
                            onValueChange = { label = it },
                            label = { Text("Branch Label * (e.g., Dubai Branch)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("branch_form_label")
                        )
                        OutlinedTextField(
                            value = shopName,
                            onValueChange = { shopName = it },
                            label = { Text("Shop Name on Bills *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("branch_form_shop_name")
                        )
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Branch Address") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("branch_form_address")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Phone") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("branch_form_phone")
                            )
                            OutlinedTextField(
                                value = trn,
                                onValueChange = { trn = it },
                                label = { Text("TRN (Optional)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("branch_form_trn")
                            )
                        }
                        OutlinedTextField(
                            value = webhookUrl,
                            onValueChange = { webhookUrl = it },
                            label = { Text("Google Sheet URL (leave blank to share main sheet safely)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("branch_form_webhook")
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFAF8F3),
                            border = BorderStroke(1.dp, Color(0xFFD9D1C0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val prefixPresets = listOf("A-", "B-", "C-", "D-", "K-", "M-", "P-", "R-", "S-")
                                Text(
                                    "BILL NUMBERING (SELECT OR TYPE FIRST LETTER + START #)",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldDark
                                )
                                Text("Order Prefix (tap letter or type below)", fontSize = 10.sp, color = Color(0xFF475569), fontWeight = FontWeight.SemiBold)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    prefixPresets.forEach { preset ->
                                        SelectChip(
                                            label = preset,
                                            selected = orderPrefix.trim().equals(preset, ignoreCase = true),
                                            onClick = { orderPrefix = preset },
                                            modifier = Modifier.testTag("branch_order_prefix_chip_${preset.trimEnd('-').lowercase()}")
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = orderPrefix,
                                        onValueChange = { orderPrefix = it.uppercase().replace(Regex("\\s+"), "") },
                                        label = { Text("Order Prefix") },
                                        placeholder = { Text("A-, K-, M-") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("branch_form_order_prefix")
                                    )
                                    OutlinedTextField(
                                        value = orderStart,
                                        onValueChange = { orderStart = it.filter(Char::isDigit) },
                                        label = { Text(if (isEdit) "Next Order #" else "Start Order #") },
                                        placeholder = { Text("1001") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("branch_form_order_start")
                                    )
                                }
                                Text("POS Prefix (tap letter or type below)", fontSize = 10.sp, color = Color(0xFF475569), fontWeight = FontWeight.SemiBold)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    prefixPresets.forEach { preset ->
                                        SelectChip(
                                            label = preset,
                                            selected = posPrefix.trim().equals(preset, ignoreCase = true),
                                            onClick = { posPrefix = preset },
                                            modifier = Modifier.testTag("branch_pos_prefix_chip_${preset.trimEnd('-').lowercase()}")
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = posPrefix,
                                        onValueChange = { posPrefix = it.uppercase().replace(Regex("\\s+"), "") },
                                        label = { Text("POS Prefix") },
                                        placeholder = { Text("R-, P-, A-") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("branch_form_pos_prefix")
                                    )
                                    OutlinedTextField(
                                        value = posStart,
                                        onValueChange = { posStart = it.filter(Char::isDigit) },
                                        label = { Text(if (isEdit) "Next POS #" else "Start POS #") },
                                        placeholder = { Text("1") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("branch_form_pos_start")
                                    )
                                }
                                val previewOrd = "${orderPrefix.trim().ifBlank { "K-" }}${orderStart.toIntOrNull()?.coerceAtLeast(1) ?: 1001}"
                                val previewPos = "${posPrefix.trim().ifBlank { "R-" }}${posStart.toIntOrNull()?.coerceAtLeast(1) ?: 1}"
                                Text(
                                    "Preview -> Order: #$previewOrd   ·   POS: #$previewPos",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyObsidian
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { mode = "LIST" },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Back") }
                            Button(
                                onClick = {
                                    if (label.isBlank()) return@Button
                                    val oPref = orderPrefix.trim().ifBlank { "K-" }
                                    val oNum = orderStart.toIntOrNull()?.coerceAtLeast(1) ?: 1001
                                    val pPref = posPrefix.trim().ifBlank { "R-" }
                                    val pNum = posStart.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                    if (isEdit && editingBranch != null) {
                                        onUpdateBranch(editingBranch!!.id, label, shopName, address, phone, trn, webhookUrl, oPref, oNum, pPref, pNum)
                                    } else {
                                        onCreateBranch(label, shopName, address, phone, trn, webhookUrl, oPref, oNum, pPref, pNum)
                                    }
                                    mode = "LIST"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = GoldLight),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.3f).height(48.dp).testTag("branch_form_save_button")
                            ) {
                                Text(if (isEdit) "Save Branch" else "Create Branch", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BranchMiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label.uppercase(), fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
        Text(value, fontFamily = JetBrainsMonoFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
    }
}

package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalMall
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AtelierLogic
import com.example.data.AtelierWorkspace
import com.example.ui.AtelierViewModel
import com.example.ui.components.PinLockScreen
import com.example.ui.components.SlipPreviewDialog
import com.example.ui.screens.BespokeOrderScreen
import com.example.ui.screens.ClientsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.KotScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PosRegisterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SheetsScreen
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.GoldLight
import com.example.ui.theme.MyStyleTheme
import com.example.ui.theme.NavyObsidian
import com.example.util.ShopLogoImage

private data class DockEntry(
    val workspace: AtelierWorkspace,
    val label: String,
    val icon: ImageVector
)

private val ALL_DOCK_ENTRIES = listOf(
    DockEntry(AtelierWorkspace.BESPOKE, "Bespoke", Icons.Default.PersonAddAlt1),
    DockEntry(AtelierWorkspace.CLIENTS, "Clients", Icons.Default.Group),
    DockEntry(AtelierWorkspace.POS, "POS", Icons.Default.LocalMall),
    DockEntry(AtelierWorkspace.ORDERS, "Orders", Icons.Default.Assignment),
    DockEntry(AtelierWorkspace.KOT, "KOT", Icons.Default.ContentCut),
    DockEntry(AtelierWorkspace.SHEETS, "Sheets", Icons.Default.Description),
    DockEntry(AtelierWorkspace.DASHBOARD, "Dashboard", Icons.Default.BarChart),
    DockEntry(AtelierWorkspace.SETTINGS, "Settings", Icons.Default.Settings)
)

private val BOTTOM_DOCK_ENTRIES = listOf(
    DockEntry(AtelierWorkspace.BESPOKE, "Bespoke", Icons.Default.PersonAddAlt1),
    DockEntry(AtelierWorkspace.CLIENTS, "Clients", Icons.Default.Group),
    DockEntry(AtelierWorkspace.POS, "POS", Icons.Default.LocalMall),
    DockEntry(AtelierWorkspace.ORDERS, "Orders", Icons.Default.Assignment),
    DockEntry(AtelierWorkspace.KOT, "KOT", Icons.Default.ContentCut)
)

private val HEADER_DOCK_ENTRIES = listOf(
    DockEntry(AtelierWorkspace.SHEETS, "Sheets", Icons.Default.Description),
    DockEntry(AtelierWorkspace.DASHBOARD, "Dashboard", Icons.Default.BarChart),
    DockEntry(AtelierWorkspace.SETTINGS, "Settings", Icons.Default.Settings)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyStyleApp()
        }
    }
}

@Composable
fun MyStyleApp(vm: AtelierViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.consumeToast()
        }
    }

    val activeStaff = vm.activeStaff
    val isTailorUser = AtelierLogic.isTailorUser(activeStaff)
    val canViewFinancials = AtelierLogic.canViewFinancials(activeStaff)
    val lockedTailorName = if (isTailorUser) {
        activeStaff?.linkedTailorName?.ifBlank { activeStaff.name }
    } else {
        null
    }
    val effectiveWorkspace = when {
        isTailorUser -> AtelierWorkspace.KOT
        !AtelierLogic.canAccessWorkspace(activeStaff, state.workspace) -> AtelierWorkspace.BESPOKE
        else -> state.workspace
    }

    if (!isTailorUser && effectiveWorkspace != AtelierWorkspace.BESPOKE) {
        BackHandler { vm.navigate(AtelierWorkspace.BESPOKE) }
    }

    val isDark = state.db.settings.darkMode

    MyStyleTheme(darkTheme = isDark) {
        if (state.isLocked) {
            PinLockScreen(
                settings = state.db.settings,
                staff = state.db.staff,
                onUnlock = { vm.unlockWithStaff(it) }
            )
            return@MyStyleTheme
        }

        val activeStaffName = activeStaff?.name ?: "Rashid Al Mansoori"
        val bgBrush = if (isDark) {
            Brush.linearGradient(listOf(Color(0xFF060C18), Color(0xFF0F1E38), Color(0xFF162640)))
        } else {
            Brush.linearGradient(listOf(Color(0xFFE7E1D5), Color(0xFFC8D3E0), Color(0xFFE2EBF4)))
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
        ) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Surface(
                        color = if (isDark) Color(0xCC0B1120) else Color(0xEBFBF9F4),
                        border = BorderStroke(1.dp, if (isDark) Color(0x22FFFFFF) else Color(0xFFE5DFD3))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = !isTailorUser) { vm.navigate(AtelierWorkspace.BESPOKE) }
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, Color(0xFFDDE3EC))
                                ) {
                                    ShopLogoImage(
                                        settings = state.db.settings,
                                        contentDescription = state.db.settings.name,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .padding(3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = state.db.settings.name,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            isTailorUser -> "Tailor: ${activeStaffName.substringBefore(" (")} · Assigned Only"
                                            canViewFinancials -> "${AtelierLogic.roleBadgeLabel(activeStaff?.role ?: "owner")} · $activeStaffName"
                                            else -> "Shop Staff · $activeStaffName"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isTailorUser || !canViewFinancials) BurnishedGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (canViewFinancials) {
                                    HEADER_DOCK_ENTRIES.forEach { entry ->
                                        val selected = effectiveWorkspace == entry.workspace
                                        IconButton(
                                            onClick = { vm.navigate(entry.workspace) },
                                            modifier = Modifier.testTag("header_${entry.label.lowercase()}_button")
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (selected) NavyObsidian else if (isDark) Color(0xFF1E293B) else Color.White,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) BurnishedGold else MaterialTheme.colorScheme.outline
                                                )
                                            ) {
                                                Box(
                                                    modifier = Modifier.size(36.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        entry.icon,
                                                        contentDescription = entry.label,
                                                        tint = if (selected) GoldLight else if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { vm.setLocked(true) },
                                    modifier = Modifier.testTag("switch_user_topbar_button")
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isDark) Color(0xFF1E293B) else Color.White,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(36.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Lock,
                                                contentDescription = "Lock and switch user",
                                                tint = if (isTailorUser) BurnishedGold else Color(0xFF475569),
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { vm.updateSettings { it.copy(darkMode = !it.darkMode) } },
                                    modifier = Modifier.testTag("toggle_theme_topbar_button")
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isDark) Color(0xFF1E293B) else Color.White,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(36.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                                contentDescription = "Toggle theme",
                                                tint = if (isDark) BurnishedGold else Color(0xFF475569),
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .shadow(10.dp, RoundedCornerShape(22.dp), clip = false),
                                shape = RoundedCornerShape(22.dp),
                                color = if (isDark) Color(0xEE111B2E) else Color(0xF5FFFFFF),
                                border = BorderStroke(1.dp, if (isDark) Color(0x28FFFFFF) else Color(0xFFE2E8F0))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isTailorUser) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(NavyObsidian)
                                                .clickable { vm.navigate(AtelierWorkspace.KOT) }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.ContentCut,
                                                    contentDescription = "My Jobs",
                                                    tint = GoldLight,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "My Jobs (KOT)",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { vm.setLocked(true) }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Lock,
                                                    contentDescription = "Switch User",
                                                    tint = if (isDark) Color(0xFF94A3B8) else Color(0xFF334155),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Switch User",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF334155),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    } else {
                                        BOTTOM_DOCK_ENTRIES.forEach { entry ->
                                            val selected = effectiveWorkspace == entry.workspace
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(if (selected) NavyObsidian else Color.Transparent)
                                                    .clickable { vm.navigate(entry.workspace) }
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Icon(
                                                        entry.icon,
                                                        contentDescription = entry.label,
                                                        tint = if (selected) GoldLight else if (isDark) Color(0xFF94A3B8) else Color(0xFF334155),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Spacer(modifier = Modifier.height(3.dp))
                                                    Text(
                                                        text = entry.label,
                                                        fontSize = 11.sp,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (selected) Color.White else if (isDark) Color(0xFF94A3B8) else Color(0xFF334155),
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Clip
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            if (isTailorUser) {
                                NavigationRailItem(
                                    selected = true,
                                    onClick = { vm.navigate(AtelierWorkspace.KOT) },
                                    icon = { Icon(Icons.Default.ContentCut, contentDescription = "My Jobs") },
                                    label = { Text("My Jobs") }
                                )
                                NavigationRailItem(
                                    selected = false,
                                    onClick = { vm.setLocked(true) },
                                    icon = { Icon(Icons.Default.Lock, contentDescription = "Switch User") },
                                    label = { Text("Switch") }
                                )
                            } else {
                                val railEntries = if (canViewFinancials) ALL_DOCK_ENTRIES else BOTTOM_DOCK_ENTRIES
                                railEntries.forEach { entry ->
                                    val selected = effectiveWorkspace == entry.workspace
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { vm.navigate(entry.workspace) },
                                        icon = { Icon(entry.icon, contentDescription = entry.label) },
                                        label = { Text(entry.label) }
                                    )
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        AnimatedContent(targetState = effectiveWorkspace, label = "workspace_transition") { ws ->
                            when (ws) {
                                AtelierWorkspace.BESPOKE -> BespokeOrderScreen(
                                    db = state.db,
                                    activeStaffName = activeStaffName,
                                    prefillOrder = state.prefillOrder,
                                    onPrefillConsumed = vm::consumePrefillOrder,
                                    onSaveOrder = vm::saveOrder,
                                    onAddFabric = vm::addFabricOption,
                                    onAddWorkTag = vm::addWorkTagOption,
                                    onUpdateSettings = vm::updateSettings,
                                    onShowToast = vm::showToast,
                                    showTailorWages = canViewFinancials
                                )
                                AtelierWorkspace.POS -> PosRegisterScreen(
                                    db = state.db,
                                    activeStaffName = activeStaffName,
                                    onCompleteSale = vm::completeRetailSale,
                                    onAddCategory = vm::addCategory,
                                    onCancelSale = vm::cancelRetailSale,
                                    onRefundSale = vm::refundRetailSale,
                                    onShowToast = vm::showToast
                                )
                                AtelierWorkspace.ORDERS -> OrdersScreen(
                                    db = state.db,
                                    onUpdateStatus = vm::updateOrderStatus,
                                    onSettleAndDeliver = vm::settleAndDeliver,
                                    onRefundOrder = vm::refundOrder,
                                    onCancelOrder = vm::cancelOrder,
                                    onDeleteOrder = vm::deleteOrder,
                                    onOpenSlip = vm::openPrintSlip,
                                    onLogCall = vm::logCall,
                                    onNewOrder = { vm.navigate(AtelierWorkspace.BESPOKE) },
                                    onReorderOrder = vm::startReorderWithMeasurements,
                                    onTogglePieceCompleted = vm::toggleOrderPieceCompleted,
                                    onMarkReminderSent = vm::markReminderSent,
                                    onUpdateSettings = vm::updateSettings
                                )
                                AtelierWorkspace.KOT -> KotScreen(
                                    db = state.db,
                                    lockedTailorName = lockedTailorName,
                                    onUpdateItemStatus = vm::updateOrderItemStatus,
                                    onOpenKotSlip = { order, tab ->
                                        val scopedOrder = if (isTailorUser && !lockedTailorName.isNullOrBlank()) {
                                            val prefix = lockedTailorName.substringBefore(" (")
                                            order.copy(
                                                items = order.items.filter { item ->
                                                    item.spec.assignedTailor.equals(lockedTailorName, ignoreCase = true) ||
                                                        item.spec.assignedTailor.contains(prefix, ignoreCase = true)
                                                }
                                            )
                                        } else {
                                            order
                                        }
                                        vm.openPrintSlip(scopedOrder, tab)
                                    },
                                    onTogglePieceCompleted = vm::toggleOrderPieceCompleted,
                                    onStepCompletedQty = vm::stepOrderItemCompletedQty,
                                    showTailorStatsAndWages = canViewFinancials
                                )
                                AtelierWorkspace.CLIENTS -> ClientsScreen(
                                    db = state.db,
                                    onReorderClient = vm::startReorderWithMeasurements,
                                    onLogCall = vm::logCall,
                                    onNewOrder = { vm.navigate(AtelierWorkspace.BESPOKE) },
                                    onOpenSlip = vm::openPrintSlip,
                                    showFinancialTotals = canViewFinancials
                                )
                                AtelierWorkspace.DASHBOARD -> DashboardScreen(
                                    db = state.db,
                                    activeStaffName = activeStaffName,
                                    onAddExpense = vm::addExpense,
                                    onAddCashSession = vm::addCashSession
                                )
                                AtelierWorkspace.SHEETS -> SheetsScreen(
                                    db = state.db,
                                    isSyncing = state.isSyncingWebhook,
                                    onUpdateSettings = vm::updateSettings,
                                    onTestWebhook = vm::testWebhook,
                                    onSyncOrders = vm::syncAllOrdersToWebhook,
                                    onPullWebhook = vm::pullFromWebhook,
                                    onShowToast = vm::showToast
                                )
                                AtelierWorkspace.SETTINGS -> SettingsScreen(
                                    db = state.db,
                                    activeStaffId = state.db.activeStaffId,
                                    onUpdateSettings = vm::updateSettings,
                                    onLockNow = { vm.setLocked(true) },
                                    onAddStaff = vm::addStaffMember,
                                    onUpdateStaffPin = vm::updateStaffPin,
                                    onDeleteStaff = vm::deleteStaffMember,
                                    onAddTailor = vm::addTailor,
                                    onToggleTailor = vm::toggleTailorActive,
                                    onDeleteTailor = vm::deleteTailor,
                                    onExportJson = vm::exportBackupJson,
                                    onResetDemo = vm::resetToDemoData,
                                    onShowToast = vm::showToast
                                )
                            }
                        }
                    }
                }
            }

            state.printSlip?.let { slip ->
                SlipPreviewDialog(
                    order = slip.order,
                    settings = state.db.settings,
                    initialTab = slip.tab,
                    showTailorWages = canViewFinancials,
                    onDismiss = vm::closePrintSlip
                )
            }
        }
    }
}

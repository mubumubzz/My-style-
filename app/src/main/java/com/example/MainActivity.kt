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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AtelierLogic
import com.example.data.AtelierWorkspace
import com.example.data.OrderStatuses
import com.example.ui.AtelierViewModel
import com.example.ui.components.AmbientLightBackground
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.BranchManagerDialog
import com.example.ui.components.PinLockScreen
import com.example.ui.components.ProductEditorDialog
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
import com.example.util.AtelierI18n
import com.example.util.LocalAppLanguage
import com.example.util.ShopLogoImage
import com.example.util.configureAppCheck
import com.example.util.isArabicLang
import com.example.util.normalizeAppLanguage

private data class DockEntry(
    val id: String,
    val workspace: AtelierWorkspace,
    val label: String,
    val icon: ImageVector
)

private val ALL_DOCK_ENTRIES = listOf(
    DockEntry("bespoke", AtelierWorkspace.BESPOKE, "Bespoke", Icons.Default.PersonAddAlt1),
    DockEntry("clients", AtelierWorkspace.CLIENTS, "Clients", Icons.Default.Group),
    DockEntry("pos", AtelierWorkspace.POS, "POS", Icons.Default.LocalMall),
    DockEntry("orders", AtelierWorkspace.ORDERS, "Orders", Icons.Default.Assignment),
    DockEntry("kot", AtelierWorkspace.KOT, "KOT", Icons.Default.ContentCut),
    DockEntry("sheets", AtelierWorkspace.SHEETS, "Sheets", Icons.Default.Description),
    DockEntry("dashboard", AtelierWorkspace.DASHBOARD, "Dashboard", Icons.Default.BarChart),
    DockEntry("settings", AtelierWorkspace.SETTINGS, "Settings", Icons.Default.Settings)
)

private val BOTTOM_DOCK_ENTRIES = listOf(
    DockEntry("bespoke", AtelierWorkspace.BESPOKE, "Bespoke", Icons.Default.PersonAddAlt1),
    DockEntry("clients", AtelierWorkspace.CLIENTS, "Clients", Icons.Default.Group),
    DockEntry("pos", AtelierWorkspace.POS, "POS", Icons.Default.LocalMall),
    DockEntry("orders", AtelierWorkspace.ORDERS, "Orders", Icons.Default.Assignment),
    DockEntry("kot", AtelierWorkspace.KOT, "KOT", Icons.Default.ContentCut)
)

private val HEADER_DOCK_ENTRIES = listOf(
    DockEntry("sheets", AtelierWorkspace.SHEETS, "Sheets", Icons.Default.Description),
    DockEntry("dashboard", AtelierWorkspace.DASHBOARD, "Dashboard", Icons.Default.BarChart),
    DockEntry("settings", AtelierWorkspace.SETTINGS, "Settings", Icons.Default.Settings)
)

@Composable
private fun DockCountBadge(
    count: Int,
    ringColor: Color,
    testTag: String,
    description: String,
    modifier: Modifier = Modifier
) {
    val label = if (count > 99) "99+" else count.toString()
    Box(
        modifier = modifier
            .widthIn(min = 17.dp)
            .height(17.dp)
            .background(ringColor, CircleShape)
            .padding(1.5.dp)
            .background(Color(0xFFDC2626), CircleShape)
            .padding(horizontal = 4.dp)
            .semantics { contentDescription = description }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 10.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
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

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> vm.syncAllBranchesFromCloud(silent = true, force = false)
                Lifecycle.Event.ON_PAUSE -> vm.flushPendingSync()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(20_000L)
            vm.syncAllBranchesFromCloud(silent = true, force = false)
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
    val dockBadgeCounts = remember(state.db.orders, lockedTailorName) {
        val finishedStatuses = setOf("ready for dispatch", "ready", "delivered", "cancelled", "refunded")
        var uncutPieces = 0
        var pendingOrderPieces = 0
        state.db.orders.forEach { order ->
            val orderStatus = order.status.trim().lowercase()
            if (orderStatus in finishedStatuses) return@forEach
            val anyItemMovedPastCutting = order.items.any { item ->
                val itemSt = item.spec.itemStatus.trim().lowercase()
                itemSt.isNotEmpty() && itemSt != "in cutting"
            }
            val countUncutForOrder = orderStatus == "in cutting" || anyItemMovedPastCutting
            order.items.forEach { item ->
                val matchesTailor = lockedTailorName.isNullOrBlank() ||
                    item.spec.assignedTailor.equals(lockedTailorName, ignoreCase = true)
                if (!matchesTailor) return@forEach
                val qty = item.spec.quantity.coerceAtLeast(1)
                val rawItemSt = item.spec.itemStatus.trim().lowercase()
                val effItemSt = rawItemSt.ifEmpty { orderStatus }
                if (countUncutForOrder && effItemSt == "in cutting") {
                    uncutPieces += qty
                }
                if (rawItemSt != "ready" && rawItemSt != "ready for dispatch" && rawItemSt != "delivered") {
                    val done = AtelierLogic.effectiveCompletedQty(item.spec)
                    pendingOrderPieces += (qty - done).coerceAtLeast(0)
                }
            }
        }
        uncutPieces to pendingOrderPieces
    }
    val uncutPieceCount = dockBadgeCounts.first
    val pendingOrderPieceCount = dockBadgeCounts.second
    val effectiveWorkspace = when {
        isTailorUser -> AtelierWorkspace.KOT
        !AtelierLogic.canAccessWorkspace(activeStaff, state.workspace) -> AtelierWorkspace.BESPOKE
        else -> state.workspace
    }

    if (!isTailorUser && effectiveWorkspace != AtelierWorkspace.BESPOKE) {
        BackHandler { vm.navigate(AtelierWorkspace.BESPOKE) }
    }

    val isOwnerUser = activeStaff?.role?.equals("owner", ignoreCase = true) == true
    var showGlobalScanner by remember { mutableStateOf(false) }
    var openPosScannerTick by remember { mutableIntStateOf(0) }
    var showBranchManager by remember { mutableStateOf(false) }
    var pendingClientKey by remember { mutableStateOf<String?>(null) }
    var pendingPosBarcode by remember { mutableStateOf<String?>(null) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var pendingAllBackupJson by remember { mutableStateOf<String?>(null) }
    var pendingAllItemsCsv by remember { mutableStateOf<String?>(null) }
    var targetBranchForItem by remember { mutableStateOf<com.example.data.BranchInfo?>(null) }
    var targetBranchCategories by remember { mutableStateOf<List<com.example.data.Category>>(emptyList()) }
    val saveAllBranchesLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val payload = pendingAllBackupJson
        pendingAllBackupJson = null
        if (uri != null && !payload.isNullOrBlank()) {
            val ok = runCatching {
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                true
            }.getOrDefault(false)
            vm.showToast(if (ok) "All branches backup saved!" else "Could not save backup file.")
        }
    }
    val saveAllItemsCsvLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val payload = pendingAllItemsCsv
        pendingAllItemsCsv = null
        if (uri != null && !payload.isNullOrBlank()) {
            val ok = runCatching {
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                true
            }.getOrDefault(false)
            vm.showToast(if (ok) "All branches items sheet (.csv) saved!" else "Could not save CSV sheet.")
        }
    }
    val restoreAllBranchesLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val json = runCatching {
                ctx.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
            if (!json.isNullOrBlank()) vm.importAllBranchesJson(json)
            else vm.showToast("Could not read backup file.")
        }
    }

    fun handleGlobalScan(raw: String) {
        val code = raw.trim()
        if (code.isBlank()) return
        val kv = mutableMapOf<String, String>()
        val parts = code.split("|")
        parts.forEach { seg ->
            val idx = seg.indexOf(':')
            if (idx > 0) kv[seg.substring(0, idx).trim().uppercase()] = seg.substring(idx + 1).trim()
        }
        val parsedClientKey = kv["CLIENT"].orEmpty()
        val parsedInv = kv["INV"] ?: (if (parts.size >= 2 && !parts[1].contains(":")) parts[1].trim() else "")
        val parsedName = kv["NAME"] ?: (if (parts.size >= 3 && !parts[2].contains(":")) parts[2].trim() else "")
        val parsedPhone = kv["TEL"] ?: (if (parts.size >= 4 && !parts[3].contains(":")) parts[3].trim() else "")
        val invNeedle = parsedInv.ifBlank { code }.uppercase().removePrefix("#")

        // Tailor RBAC: only open matching assigned KOT slip
        if (isTailorUser) {
            val matchedOrder = state.db.orders.find {
                it.invoiceNo.uppercase().removePrefix("#") == invNeedle
            }
            if (matchedOrder != null && !lockedTailorName.isNullOrBlank()) {
                val prefix = lockedTailorName.substringBefore(" (")
                val scopedItems = matchedOrder.items.filter { item ->
                    item.spec.assignedTailor.equals(lockedTailorName, ignoreCase = true) ||
                        item.spec.assignedTailor.contains(prefix, ignoreCase = true)
                }
                if (scopedItems.isNotEmpty()) {
                    vm.openPrintSlip(matchedOrder.copy(items = scopedItems), "KOT")
                    vm.showToast("Opened KOT job ${matchedOrder.invoiceNo}")
                    return
                }
            }
            vm.showToast("No assigned KOT job matched \"$code\".")
            return
        }

        // 1. Explicit CLIENT QR pass
        if (parsedClientKey.isNotBlank()) {
            val customers = AtelierLogic.aggregateCustomers(state.db.orders)
            val cli = customers.find { it.key == parsedClientKey }
                ?: customers.find { parsedName.isNotBlank() && it.name.equals(parsedName, ignoreCase = true) }
                ?: parsedPhone.filter { it.isDigit() }.takeIf { it.length >= 6 }?.let { d ->
                    customers.find { it.phone.filter { ch -> ch.isDigit() }.contains(d) }
                }
            if (cli != null) {
                pendingClientKey = cli.key
                vm.navigate(AtelierWorkspace.CLIENTS)
                vm.showToast("Found client: ${cli.name}")
                return
            }
        }

        // 2. Order invoice QR / barcode
        val matchedOrder = state.db.orders.find { o ->
            o.invoiceNo.uppercase().removePrefix("#") == invNeedle ||
                o.items.any { it.spec.barcode.equals(code, ignoreCase = true) }
        }
        if (matchedOrder != null) {
            vm.navigate(AtelierWorkspace.ORDERS)
            vm.openPrintSlip(matchedOrder, "ALL")
            vm.showToast("Opened order ${matchedOrder.invoiceNo}")
            return
        }

        // 3. Exact POS product barcode / SKU / ID
        val matchedProd = state.db.products.find {
            it.barcode.equals(code, ignoreCase = true) ||
                it.sku.equals(code, ignoreCase = true) ||
                it.id.equals(code, ignoreCase = true)
        }
        if (matchedProd != null) {
            pendingPosBarcode = code
            vm.navigate(AtelierWorkspace.POS)
            return
        }

        // 4. Customer phone / name fallback
        val digits = (parsedPhone.ifBlank { code }).filter { it.isDigit() }
        val customers = AtelierLogic.aggregateCustomers(state.db.orders)
        val cliFallback = (if (digits.length >= 6) {
            customers.find { c ->
                val cd = c.phone.filter { it.isDigit() }
                cd.isNotBlank() && (cd.contains(digits) || digits.contains(cd))
            }
        } else null) ?: customers.find {
            val nn = parsedName.ifBlank { code }.lowercase()
            nn.length >= 3 && it.name.lowercase().contains(nn)
        }
        if (cliFallback != null) {
            pendingClientKey = cliFallback.key
            vm.navigate(AtelierWorkspace.CLIENTS)
            vm.showToast("Found client: ${cliFallback.name}")
            return
        }

        // 5. Product name fallback
        val prodByName = if (code.length >= 3) {
            state.db.products.find { it.name.contains(code, ignoreCase = true) }
        } else null
        if (prodByName != null) {
            pendingPosBarcode = prodByName.sku.ifBlank { prodByName.name }
            vm.navigate(AtelierWorkspace.POS)
            return
        }

        vm.showToast("No client, order, or product matched \"$code\".")
    }

    val isDark = state.db.settings.darkMode
    val appLang = normalizeAppLanguage(state.db.settings.appLanguage)
    val isAr = isArabicLang(appLang)

    CompositionLocalProvider(LocalAppLanguage provides appLang) {
    MyStyleTheme(darkTheme = isDark) {
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(R.drawable.img_my_style_logo),
                        contentDescription = "MY STYLE Gents Garments",
                        modifier = Modifier.size(196.dp)
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    CircularProgressIndicator(
                        color = BurnishedGold,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            return@MyStyleTheme
        }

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
            Brush.linearGradient(listOf(Color(0xFFF6F4EF), Color(0xFFF6F4EF)))
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
        ) {
            if (isDark) {
                AmbientLightBackground(
                    darkTheme = true,
                    modifier = Modifier.matchParentSize()
                )
            }
            val useRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Surface(
                        color = if (isDark) Color(0xB80B1120) else Color.White,
                        border = BorderStroke(1.dp, if (isDark) Color(0x2EFFFFFF) else Color(0xFFE2E8F0))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = when {
                                                    isTailorUser -> if (isAr) "خياط: ${activeStaffName.substringBefore(" (")} · المعينة فقط" else "Tailor: ${activeStaffName.substringBefore(" (")} · Assigned Only"
                                                    canViewFinancials -> "${AtelierI18n.roleLabel(activeStaff?.role ?: "owner", appLang)} · ${state.db.settings.branchLabel}"
                                                    else -> "${state.db.settings.branchLabel} · $activeStaffName"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isTailorUser || !canViewFinancials) BurnishedGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (isOwnerUser) {
                                                Surface(
                                                    onClick = {
                                                        vm.refreshBranchSummaries()
                                                        vm.syncAllBranchesFromCloud(silent = true)
                                                        showBranchManager = true
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = NavyObsidian,
                                                    border = BorderStroke(1.dp, BurnishedGold),
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("header_branch_switcher_button")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Icon(Icons.Default.Store, contentDescription = "Switch branch", tint = GoldLight, modifier = Modifier.size(11.dp))
                                                        Text(
                                                            if (isAr) "${state.branches.size.coerceAtLeast(1)} فرع" else "${state.branches.size.coerceAtLeast(1)} Br",
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = GoldLight,
                                                            maxLines = 1
                                                        )
                                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = GoldLight, modifier = Modifier.size(12.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (!isTailorUser && effectiveWorkspace == AtelierWorkspace.POS) {
                                                openPosScannerTick++
                                            } else {
                                                showGlobalScanner = true
                                            }
                                        },
                                        modifier = Modifier.testTag("header_qr_scanner_button")
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = NavyObsidian,
                                            border = BorderStroke(1.2.dp, BurnishedGold)
                                        ) {
                                            Box(
                                                modifier = Modifier.size(36.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.QrCodeScanner,
                                                    contentDescription = "Scan QR or Barcode",
                                                    tint = GoldLight,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (canViewFinancials && useRail) {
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
                                        onClick = {
                                            val nextLang = if (isAr) "en" else "ar"
                                            vm.updateSettings { it.copy(appLanguage = nextLang) }
                                        },
                                        modifier = Modifier.testTag("header_lang_toggle_button")
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isAr) NavyObsidian else if (isDark) Color(0xFF1E293B) else Color.White,
                                            border = BorderStroke(1.2.dp, if (isAr) BurnishedGold else MaterialTheme.colorScheme.outline)
                                        ) {
                                            Box(
                                                modifier = Modifier.size(36.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (isAr) "EN" else "AR",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isAr) GoldLight else if (isDark) Color(0xFFE2E8F0) else NavyObsidian,
                                                    maxLines = 1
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
                            if (canViewFinancials && !useRail) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HEADER_DOCK_ENTRIES.forEach { entry ->
                                        val selected = effectiveWorkspace == entry.workspace
                                        Surface(
                                            onClick = { vm.navigate(entry.workspace) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) NavyObsidian else if (isDark) Color(0xFF1E293B) else Color.White,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) BurnishedGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("header_${entry.label.lowercase()}_button")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(horizontal = 6.dp)
                                            ) {
                                                Icon(
                                                    entry.icon,
                                                    contentDescription = entry.label,
                                                    tint = if (selected) GoldLight else if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = AtelierI18n.tabLabel(entry.id, appLang),
                                                    fontSize = 12.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = if (selected) Color.White else if (isDark) Color(0xFFE2E8F0) else Color(0xFF334155),
                                                    maxLines = 1
                                                )
                                            }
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
                                color = if (isDark) Color(0xD8111B2E) else Color.White,
                                border = BorderStroke(1.dp, if (isDark) Color(0x32FFFFFF) else Color(0xFFE2E8F0))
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
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.Default.ContentCut,
                                                        contentDescription = "My Jobs",
                                                        tint = GoldLight,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    if (uncutPieceCount > 0) {
                                                        DockCountBadge(
                                                            count = uncutPieceCount,
                                                            ringColor = NavyObsidian,
                                                            testTag = "dock_badge_tailor_kot",
                                                            description = "$uncutPieceCount uncut pieces",
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .offset(x = 10.dp, y = (-7).dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = AtelierI18n.tabLabel("my_jobs_kot", appLang),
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
                                                    text = AtelierI18n.tabLabel("switch_user", appLang),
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
                                            val badgeCount = when (entry.id) {
                                                "orders" -> pendingOrderPieceCount
                                                "kot" -> uncutPieceCount
                                                else -> 0
                                            }
                                            val badgeDesc = if (entry.id == "orders") {
                                                "$badgeCount pending pieces"
                                            } else {
                                                "$badgeCount uncut pieces"
                                            }
                                            val badgeRing = if (selected) {
                                                NavyObsidian
                                            } else if (isDark) {
                                                Color(0xFF111B2E)
                                            } else {
                                                Color.White
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(if (selected) NavyObsidian else Color.Transparent)
                                                    .clickable { vm.navigate(entry.workspace) }
                                                    .padding(vertical = 8.dp)
                                                    .testTag("dock_tab_${entry.id}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            entry.icon,
                                                            contentDescription = entry.label,
                                                            tint = if (selected) GoldLight else if (isDark) Color(0xFF94A3B8) else Color(0xFF334155),
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        if (badgeCount > 0) {
                                                            DockCountBadge(
                                                                count = badgeCount,
                                                                ringColor = badgeRing,
                                                                testTag = "dock_badge_${entry.id}",
                                                                description = badgeDesc,
                                                                modifier = Modifier
                                                                    .align(Alignment.TopEnd)
                                                                    .offset(x = 11.dp, y = (-6).dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(3.dp))
                                                    Text(
                                                        text = AtelierI18n.tabLabel(entry.id, appLang),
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
                                    icon = {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.ContentCut, contentDescription = "My Jobs")
                                            if (uncutPieceCount > 0) {
                                                DockCountBadge(
                                                    count = uncutPieceCount,
                                                    ringColor = MaterialTheme.colorScheme.surface,
                                                    testTag = "rail_badge_tailor_kot",
                                                    description = "$uncutPieceCount uncut pieces",
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .offset(x = 10.dp, y = (-6).dp)
                                                )
                                            }
                                        }
                                    },
                                    label = { Text(AtelierI18n.tabLabel("my_jobs", appLang)) }
                                )
                                NavigationRailItem(
                                    selected = false,
                                    onClick = { vm.setLocked(true) },
                                    icon = { Icon(Icons.Default.Lock, contentDescription = "Switch User") },
                                    label = { Text(AtelierI18n.tabLabel("switch", appLang)) }
                                )
                            } else {
                                val railEntries = if (canViewFinancials) ALL_DOCK_ENTRIES else BOTTOM_DOCK_ENTRIES
                                railEntries.forEach { entry ->
                                    val selected = effectiveWorkspace == entry.workspace
                                    val badgeCount = when (entry.id) {
                                        "orders" -> pendingOrderPieceCount
                                        "kot" -> uncutPieceCount
                                        else -> 0
                                    }
                                    val badgeDesc = if (entry.id == "orders") {
                                        "$badgeCount pending pieces"
                                    } else {
                                        "$badgeCount uncut pieces"
                                    }
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { vm.navigate(entry.workspace) },
                                        icon = {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(entry.icon, contentDescription = entry.label)
                                                if (badgeCount > 0) {
                                                    DockCountBadge(
                                                        count = badgeCount,
                                                        ringColor = MaterialTheme.colorScheme.surface,
                                                        testTag = "rail_badge_${entry.id}",
                                                        description = badgeDesc,
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .offset(x = 10.dp, y = (-6).dp)
                                                    )
                                                }
                                            }
                                        },
                                        label = { Text(AtelierI18n.tabLabel(entry.id, appLang)) }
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
                                    onSaveHeldBill = vm::saveHeldPosBill,
                                    onDeleteHeldBill = vm::deleteHeldPosBill,
                                    onAddCategory = vm::addCategory,
                                    onUpdateCategory = vm::updateCategory,
                                    onMoveCategory = vm::moveCategory,
                                    onDeleteCategory = vm::deleteCategory,
                                    onMoveAllFootwearToCategory = vm::moveAllFootwearToCategory,
                                    onAddProduct = vm::addProduct,
                                    onUpdateProduct = vm::updateProduct,
                                    onDeleteProduct = vm::deleteProduct,
                                    onAddFabricOption = vm::addFabricOption,
                                    onUpdateSettings = vm::updateSettings,
                                    onAdjustStock = vm::updateProductStock,
                                    onSetStock = vm::setProductStock,
                                    onAdjustMeters = vm::adjustProductMeters,
                                    onSetMeters = vm::setProductMeters,
                                    onAdjustVariantMeters = vm::adjustProductVariantMeters,
                                    onAdjustFootwearSizeQty = vm::adjustProductFootwearSizeQty,
                                    onCancelSale = vm::cancelRetailSale,
                                    onRefundSale = vm::refundRetailSale,
                                    onExportStockCsv = vm::exportActiveStockCsv,
                                    onImportStockCsv = vm::importStockCsvIntoActiveBranch,
                                    onShowToast = vm::showToast,
                                    pendingScanCode = pendingPosBarcode,
                                    onPendingScanConsumed = { pendingPosBarcode = null },
                                    openScannerTick = openPosScannerTick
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
                                    onUpdateSettings = vm::updateSettings,
                                    onUpdateOrder = vm::updateOrderDetails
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
                                    showFinancialTotals = canViewFinancials,
                                    pendingScanClientKey = pendingClientKey,
                                    onPendingScanConsumed = { pendingClientKey = null },
                                    onShowToast = vm::showToast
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
                                    isOwner = isOwnerUser,
                                    branchesCount = state.branches.size.coerceAtLeast(1),
                                    onOpenBranches = {
                                        vm.refreshBranchSummaries()
                                        vm.syncAllBranchesFromCloud(silent = true)
                                        showBranchManager = true
                                    },
                                    onExportAllBranches = {
                                        vm.exportAllBranchesJson { json ->
                                            pendingAllBackupJson = json
                                            saveAllBranchesLauncher.launch("MY_STYLE_All_Branches_Backup.json")
                                        }
                                    },
                                    onUpdateSettings = vm::updateSettings,
                                    onLockNow = { vm.setLocked(true) },
                                    onAddStaff = vm::addStaffMember,
                                    onUpdateStaffPin = vm::updateStaffPin,
                                    onDeleteStaff = vm::deleteStaffMember,
                                    onAddTailor = vm::addTailor,
                                    onToggleTailor = vm::toggleTailorActive,
                                    onDeleteTailor = vm::deleteTailor,
                                    onAddFabric = vm::addFabricOption,
                                    onDeleteFabric = vm::deleteFabricOption,
                                    onAddProduct = vm::addProduct,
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

            if (showBranchManager && isOwnerUser) {
                BranchManagerDialog(
                    branches = state.branches,
                    activeBranchId = state.activeBranchId,
                    summaries = state.branchSummaries,
                    currency = state.db.settings.currency,
                    onSwitchBranch = vm::switchBranch,
                    onCreateBranch = vm::createBranch,
                    onUpdateBranch = vm::updateBranchMeta,
                    onDeleteBranch = vm::deleteBranch,
                    onAddItemToBranch = { br ->
                        vm.loadBranchCategories(br.id) { cats ->
                            targetBranchCategories = cats.ifEmpty { state.db.categories }
                            targetBranchForItem = br
                        }
                    },
                    onExportAllBranches = {
                        vm.exportAllBranchesJson { json ->
                            pendingAllBackupJson = json
                            saveAllBranchesLauncher.launch("MY_STYLE_All_Branches_Backup.json")
                        }
                    },
                    onImportAllBranches = {
                        restoreAllBranchesLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    onExportAllItemsCsv = {
                        vm.exportAllBranchesStockCsv { csv ->
                            pendingAllItemsCsv = csv
                            saveAllItemsCsvLauncher.launch("MY_STYLE_All_Branches_Items.csv")
                        }
                    },
                    isSyncingCloud = state.isSyncingBranches,
                    cloudStatus = state.cloudBranchStatus,
                    onSyncCloud = { vm.syncAllBranchesFromCloud(silent = false) },
                    onDismiss = { showBranchManager = false }
                )
            }

            targetBranchForItem?.let { br ->
                ProductEditorDialog(
                    initial = null,
                    categories = targetBranchCategories.ifEmpty { state.db.categories },
                    fabricOptions = state.db.fabricOptions,
                    stdMeters = state.db.settings.fabricMetersStandard,
                    u48Meters = state.db.settings.fabricMetersUnder48,
                    branchBadge = "${br.label} (${br.shopName})",
                    onSave = { item ->
                        vm.addProductToBranch(br.id, item)
                        targetBranchForItem = null
                    },
                    onDismiss = { targetBranchForItem = null }
                )
            }

            if (showGlobalScanner) {
                BarcodeScannerDialog(
                    title = if (isTailorUser) "Scan Tailor KOT QR" else "Scan QR Code / Barcode",
                    hint = if (isTailorUser) {
                        "Scan your Tailor KOT slip QR or invoice barcode to open the job sheet."
                    } else {
                        "Scan any Customer QR Pass, Order Invoice QR/Barcode, or POS Product Barcode."
                    },
                    onResult = { code ->
                        showGlobalScanner = false
                        handleGlobalScan(code)
                    },
                    onDismiss = { showGlobalScanner = false }
                )
            }
        }
    }
    }
}

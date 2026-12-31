package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AtelierConstants
import com.example.data.AtelierDatabase
import com.example.data.AtelierLogic
import com.example.data.DeliveryScheduler
import com.example.data.ShopSettings
import com.example.data.StaffMember
import com.example.data.TailorMaster
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import com.example.data.ProductItem
import com.example.ui.components.AddFabricDialog
import com.example.ui.components.AtelierAiCard
import com.example.ui.components.AtelierCard
import com.example.ui.components.AtelierDropdown
import com.example.ui.components.DirhamAmountText
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.SelectChip
import com.example.ui.components.shareText
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyObsidian
import com.example.util.HtmlExportEngine
import com.example.util.isArabicLang
import com.example.util.tr
import com.example.util.LogoHelper
import com.example.util.ShopLogoImage

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    db: AtelierDatabase,
    activeStaffId: String,
    isOwner: Boolean = false,
    branchesCount: Int = 1,
    onOpenBranches: () -> Unit = {},
    onExportAllBranches: () -> Unit = {},
    onUpdateSettings: ((ShopSettings) -> ShopSettings) -> Unit,
    onLockNow: () -> Unit,
    onAddStaff: (StaffMember) -> Unit,
    onUpdateStaffPin: (String, String) -> Unit,
    onDeleteStaff: (String) -> Unit,
    onAddTailor: (TailorMaster) -> Unit,
    onToggleTailor: (String) -> Unit,
    onDeleteTailor: (String) -> Unit,
    onAddFabric: (String) -> Unit = {},
    onDeleteFabric: (String) -> Unit = {},
    onAddProduct: (ProductItem) -> Unit = {},
    onExportJson: () -> String,
    onResetDemo: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val saveFullAppLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            val html = HtmlExportEngine.buildStandaloneAppHtml(context, db, onExportJson())
            val ok = HtmlExportEngine.writeHtmlToUri(context, uri, html)
            onShowToast(if (ok) "Saved ${HtmlExportEngine.FULL_APP_FILENAME}" else "Could not save HTML file.")
        }
    }
    val saveReportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            val html = HtmlExportEngine.buildOrdersReportHtml(db)
            val ok = HtmlExportEngine.writeHtmlToUri(context, uri, html)
            onShowToast(if (ok) "Saved ${HtmlExportEngine.ORDERS_REPORT_FILENAME}" else "Could not save HTML report.")
        }
    }
    val pickLogoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = LogoHelper.encodePickedLogoToDataUrl(context, uri)
            if (encoded != null) {
                onUpdateSettings { it.copy(logoBase64 = encoded) }
                onShowToast("Shop logo updated! Synced for App, PDF & HTML.")
            } else {
                onShowToast("Could not read selected image.")
            }
        }
    }
    var shopName by remember(db.settings.name) { mutableStateOf(db.settings.name) }
    var shopNameAr by remember(db.settings.nameAr) { mutableStateOf(db.settings.nameAr.ifBlank { "ماي ستايل للملابس الرجالية" }) }
    var shopTrn by remember(db.settings.trn) { mutableStateOf(db.settings.trn) }
    var shopPhone by remember(db.settings.phone) { mutableStateOf(db.settings.phone) }
    var shopAddress by remember(db.settings.address) { mutableStateOf(db.settings.address) }
    var shopAddressAr by remember(db.settings.addressAr) { mutableStateOf(AtelierLogic.shopAddressAr(db.settings)) }
    var orderBillPrefix by remember(db.settings.branchId, db.settings.orderBillPrefix) { mutableStateOf(db.settings.orderBillPrefix) }
    var nextOrderNumStr by remember(db.settings.branchId, db.settings.nextOrderNumber) { mutableStateOf(db.settings.nextOrderNumber.coerceAtLeast(1).toString()) }
    var posBillPrefix by remember(db.settings.branchId, db.settings.posBillPrefix) { mutableStateOf(db.settings.posBillPrefix) }
    var nextPosNumStr by remember(db.settings.branchId, db.settings.nextRetailBillNumber) { mutableStateOf(db.settings.nextRetailBillNumber.coerceAtLeast(1).toString()) }
    var costCipherInput by remember(db.settings.branchId, db.settings.costCipherKey) {
        mutableStateOf(AtelierLogic.normalizeCostCipherKey(db.settings.costCipherKey))
    }
    var posExDaysStr by remember(db.settings.branchId, db.settings.posExchangeDays) {
        mutableStateOf(AtelierLogic.posExchangeDays(db.settings).toString())
    }
    var tailorAltDaysStr by remember(db.settings.branchId, db.settings.tailorAlterationDays) {
        mutableStateOf(AtelierLogic.tailorAlterationDays(db.settings).toString())
    }
    var holdDaysStr by remember(db.settings.branchId, db.settings.uncollectedHoldDays) {
        mutableStateOf(AtelierLogic.uncollectedHoldDays(db.settings).toString())
    }
    var loyaltyEarnStr by remember(db.settings.branchId, db.settings.loyaltyEarnPer100Aed) {
        mutableStateOf(
            AtelierLogic.loyaltyEarnPer100(db.settings).let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            }
        )
    }
    var loyaltyRedeemValStr by remember(db.settings.branchId, db.settings.loyaltyRedeemValuePerPoint) {
        mutableStateOf(
            AtelierLogic.loyaltyRedeemValue(db.settings).let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            }
        )
    }
    var loyaltyMinStr by remember(db.settings.branchId, db.settings.loyaltyMinRedeemPoints) {
        mutableStateOf(AtelierLogic.loyaltyMinRedeem(db.settings).toString())
    }
    var walletPassUrlStr by remember(db.settings.branchId, db.settings.walletPassBaseUrl) {
        mutableStateOf(db.settings.walletPassBaseUrl)
    }
    var androidApkUrlStr by remember(db.settings.branchId, db.settings.androidApkUrl) {
        mutableStateOf(db.settings.androidApkUrl)
    }

    var showAddTailor by remember { mutableStateOf(false) }
    var newTailorName by remember { mutableStateOf("") }
    var newTailorSpec by remember { mutableStateOf("Emirati & Kuwaiti") }
    var newTailorSkills by remember { mutableStateOf(setOf("arabic")) }

    var showAddUser by remember { mutableStateOf(false) }
    var newUserName by remember { mutableStateOf("") }
    var newUserRole by remember { mutableStateOf("tailor") }
    var newUserPin by remember { mutableStateOf("") }
    var newUserLinkedTailor by remember { mutableStateOf("") }
    var newUserError by remember { mutableStateOf<String?>(null) }

    var editingPinStaff by remember { mutableStateOf<StaffMember?>(null) }
    var editingPinValue by remember { mutableStateOf("") }
    var editingPinError by remember { mutableStateOf<String?>(null) }

    var showResetConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp)
    ) {
        item {
            SectionHeader(
                tr("Settings & Atelier Setup", "الإعدادات وتهيئة المحل"),
                tr("HTML download, language, appearance, shop profile, tailors & backup", "تنزيل HTML واللغة والمظهر وملف المحل والخياطين والنسخ الاحتياطي")
            )
        }

        if (isOwner) {
            item {
                AtelierCard {
                    Text(
                        "Branches & Multi-Shop (Owner)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Active: ${db.settings.branchLabel} · ${db.settings.name}\n$branchesCount isolated branch(es). Orders, customers, stock, shop address & backups never mix.",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        GoldPrimaryButton(
                            text = "Manage / Switch",
                            onClick = onOpenBranches,
                            modifier = Modifier.weight(1.2f).testTag("settings_manage_branches_button")
                        )
                        OutlinedButton(
                            onClick = onExportAllBranches,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_export_all_branches_button")
                        ) {
                            Text("Backup All", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            AtelierCard {
                SectionHeader(
                    "HTML App & Orders Report",
                    "Save a standalone offline .html web app or printable orders report with all your data"
                )
                Spacer(modifier = Modifier.height(10.dp))
                GoldPrimaryButton(
                    text = "Download Full App (.html)",
                    onClick = { saveFullAppLauncher.launch(HtmlExportEngine.FULL_APP_FILENAME) },
                    modifier = Modifier.fillMaxWidth().testTag("download_full_app_html_button"),
                    leadingIcon = {
                        Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val html = HtmlExportEngine.buildStandaloneAppHtml(context, db, onExportJson())
                            HtmlExportEngine.shareHtmlFile(
                                context,
                                HtmlExportEngine.FULL_APP_FILENAME,
                                html,
                                "MY STYLE Full App (.html)"
                            )
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("share_full_app_html_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share App")
                    }
                    OutlinedButton(
                        onClick = {
                            val html = HtmlExportEngine.buildStandaloneAppHtml(context, db, onExportJson())
                            HtmlExportEngine.openHtmlInBrowser(
                                context,
                                HtmlExportEngine.FULL_APP_FILENAME,
                                html
                            )
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("open_full_app_html_button")
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open HTML")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { saveReportLauncher.launch(HtmlExportEngine.ORDERS_REPORT_FILENAME) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("download_orders_report_html_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Orders (.html)")
                    }
                    OutlinedButton(
                        onClick = {
                            val html = HtmlExportEngine.buildOrdersReportHtml(db)
                            HtmlExportEngine.shareHtmlFile(
                                context,
                                HtmlExportEngine.ORDERS_REPORT_FILENAME,
                                html,
                                "MY STYLE Orders Report (.html)"
                            )
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("share_orders_report_html_button")
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share Report")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Works offline in Chrome, Safari, or PC browsers. Includes your current orders, clients, POS catalog, tailors, and live Google Sheets sync URL.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            AtelierAiCard(db = db)
        }

        item {
            AtelierCard {
                val isAr = isArabicLang(db.settings.appLanguage)
                Text(tr("Language, Appearance & Security", "اللغة والمظهر والأمان"), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr("Language / اللغة", "اللغة / Language"), style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SelectChip(
                            label = "EN",
                            selected = !isAr,
                            onClick = { onUpdateSettings { it.copy(appLanguage = "en") } }
                        )
                        SelectChip(
                            label = "AR · عربي",
                            selected = isAr,
                            onClick = { onUpdateSettings { it.copy(appLanguage = "ar") } }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Dark Mode (Obsidian & Gold)", "الوضع الداكن"), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = db.settings.darkMode, onCheckedChange = { d -> onUpdateSettings { it.copy(darkMode = d) } })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("Require Staff PIN on launch", "طلب رمز PIN عند التشغيل"), style = MaterialTheme.typography.bodyMedium)
                        Text("Demo PINs: 1234 Owner · 2222 Mgr · 3333 Shop Staff · 4444 Raheem · 5555 Saleem", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = db.settings.pinLockEnabled, onCheckedChange = { p -> onUpdateSettings { it.copy(pinLockEnabled = p) } })
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onLockNow,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lock_switch_user_button")
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr("Lock Screen / Switch User", "قفل الشاشة / تبديل المستخدم"))
                }
            }
        }

        item {
            SectionHeader(
                "Users & Login Accounts",
                "Owner/Manager: Full + Financials & Tailor Wages · Shop Staff: Entry only · Tailor: Assigned KOT only",
                trailing = {
                    OutlinedButton(
                        onClick = {
                            newUserName = ""
                            newUserRole = "tailor"
                            newUserPin = ""
                            newUserLinkedTailor = db.tailors.firstOrNull()?.name ?: ""
                            newUserError = null
                            showAddUser = true
                        },
                        modifier = Modifier.height(48.dp).testTag("create_user_button")
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create User")
                    }
                }
            )
        }

        items(db.staff, key = { it.id }) { member ->
            val isCurrent = member.id == activeStaffId
            val isTailorRole = member.role == "tailor"
            AtelierCard(padding = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isTailorRole) BurnishedGold.copy(alpha = 0.2f) else NavyObsidian),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = member.avatar.take(2).uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isTailorRole) NavyObsidian else GoldLight
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = member.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isCurrent) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = EmeraldSuccess.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "ACTIVE",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldSuccess,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isTailorRole) BurnishedGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = AtelierLogic.roleBadgeLabel(member.role),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isTailorRole) NavyObsidian else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "PIN: ${member.pin}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isTailorRole) {
                                Text(
                                    text = "Assigned only: ${member.linkedTailorName.ifBlank { member.name }.substringBefore(" (")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BurnishedGold
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                editingPinStaff = member
                                editingPinValue = member.pin
                                editingPinError = null
                            }
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Edit PIN for ${member.name}",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (!isCurrent && db.staff.size > 1) {
                            IconButton(onClick = { onDeleteStaff(member.id) }) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Delete user ${member.name}",
                                    tint = CrimsonError
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            AtelierCard {
                Text("Shop Logo (App, PDF & HTML Sync)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        ShopLogoImage(
                            settings = db.settings,
                            contentDescription = "Current shop logo",
                            modifier = Modifier.size(64.dp).padding(6.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (db.settings.logoBase64.isNotBlank()) "Custom logo active (syncs with Google Sheet & HTML)"
                            else "Using default MY STYLE emblem",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GoldPrimaryButton(
                                text = "Update Logo",
                                onClick = {
                                    pickLogoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f).testTag("upload_logo_button"),
                                leadingIcon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                            if (db.settings.logoBase64.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        onUpdateSettings { it.copy(logoBase64 = "") }
                                        onShowToast("Logo reset to default.")
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Reset")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            AtelierCard {
                Text("Shop Profile & Invoice Header", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("Shop Name (English)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(value = shopNameAr, onValueChange = { shopNameAr = it }, label = { Text("Shop Name (Arabic) · اسم المحل بالعربية") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = shopTrn, onValueChange = { shopTrn = it }, label = { Text("UAE TRN") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = shopPhone, onValueChange = { shopPhone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(value = shopAddress, onValueChange = { shopAddress = it }, label = { Text("Address (English)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(value = shopAddressAr, onValueChange = { shopAddressAr = it }, label = { Text("Address (Arabic) · العنوان بالعربية") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                GoldPrimaryButton(
                    text = "Save Profile",
                    onClick = {
                        onUpdateSettings {
                            it.copy(
                                name = shopName,
                                nameAr = shopNameAr.ifBlank { AtelierLogic.DEFAULT_NAME_AR },
                                trn = shopTrn,
                                phone = shopPhone,
                                address = shopAddress,
                                addressAr = shopAddressAr.ifBlank { AtelierLogic.DEFAULT_ADDRESS_AR }
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            AtelierCard {
                Text("Bill Numbering · ${db.settings.branchLabel.ifBlank { "This Branch" }}", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                val prefixPresets = listOf("A-", "B-", "C-", "D-", "K-", "M-", "P-", "R-", "S-")
                Text(
                    "Select a first letter chip or type your own prefix, and enter the starting/next bill number.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Order Prefix (tap letter or type)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    prefixPresets.forEach { preset ->
                        SelectChip(
                            label = preset,
                            selected = orderBillPrefix.trim().equals(preset, ignoreCase = true),
                            onClick = { orderBillPrefix = preset },
                            modifier = Modifier.testTag("settings_order_prefix_chip_${preset.trimEnd('-').lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = orderBillPrefix,
                        onValueChange = { orderBillPrefix = it.uppercase().replace(Regex("\\s+"), "") },
                        label = { Text("Order Prefix") },
                        placeholder = { Text("A-, K-, M-") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("settings_order_prefix")
                    )
                    OutlinedTextField(
                        value = nextOrderNumStr,
                        onValueChange = { nextOrderNumStr = it.filter(Char::isDigit) },
                        label = { Text("Next Order #") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("settings_order_next")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("POS Prefix (tap letter or type)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    prefixPresets.forEach { preset ->
                        SelectChip(
                            label = preset,
                            selected = posBillPrefix.trim().equals(preset, ignoreCase = true),
                            onClick = { posBillPrefix = preset },
                            modifier = Modifier.testTag("settings_pos_prefix_chip_${preset.trimEnd('-').lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = posBillPrefix,
                        onValueChange = { posBillPrefix = it.uppercase().replace(Regex("\\s+"), "") },
                        label = { Text("POS Prefix") },
                        placeholder = { Text("R-, P-, A-") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("settings_pos_prefix")
                    )
                    OutlinedTextField(
                        value = nextPosNumStr,
                        onValueChange = { nextPosNumStr = it.filter(Char::isDigit) },
                        label = { Text("Next POS #") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("settings_pos_next")
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                val nextOrdPreview = AtelierLogic.formatBillNo(orderBillPrefix, nextOrderNumStr.toIntOrNull() ?: 1, "K-")
                val nextPosPreview = AtelierLogic.formatBillNo(posBillPrefix, nextPosNumStr.toIntOrNull() ?: 1, "R-")
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFAF8F3),
                    border = BorderStroke(1.dp, Color(0xFFD9D1C0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Next Order: #$nextOrdPreview    ·    Next POS: #$nextPosPreview",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = NavyObsidian,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                GoldPrimaryButton(
                    text = "Save Bill Numbers",
                    onClick = {
                        val oPref = orderBillPrefix.trim().replace(Regex("\\s+"), "").ifBlank { "K-" }
                        val oNum = (nextOrderNumStr.toIntOrNull() ?: 1).coerceAtLeast(1)
                        val pPref = posBillPrefix.trim().replace(Regex("\\s+"), "").ifBlank { "R-" }
                        val pNum = (nextPosNumStr.toIntOrNull() ?: 1).coerceAtLeast(1)
                        onUpdateSettings {
                            it.copy(
                                orderBillPrefix = oPref,
                                nextOrderNumber = oNum,
                                posBillPrefix = pPref,
                                nextRetailBillNumber = pNum
                            )
                        }
                        onShowToast("Saved! Order: #$oPref$oNum · POS: #$pPref$pNum")
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_bill_numbers_button")
                )
            }
        }

        item {
            val cleanedCipher = costCipherInput.trim().uppercase().filter { it in 'A'..'Z' }
            val cipherValid = AtelierLogic.isValidCostCipherKey(cleanedCipher)
            val displayKey = if (cipherValid) cleanedCipher else AtelierLogic.normalizeCostCipherKey(db.settings.costCipherKey)
            val digitsOrder = listOf('1', '2', '3', '4', '5', '6', '7', '8', '9', '0')
            AtelierCard {
                Text("Barcode Cost Code Cipher", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Set 10 unique English letters to encode product cost prices (1–9, 0) secretly on price tags.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = costCipherInput,
                    onValueChange = { raw ->
                        costCipherInput = raw.uppercase().filter { it in 'A'..'Z' }.take(10)
                    },
                    label = { Text("10-Letter Cipher Key (1–9, 0)") },
                    placeholder = { Text("BLACKHORSE") },
                    singleLine = true,
                    isError = cleanedCipher.isNotEmpty() && !cipherValid,
                    supportingText = {
                        Text(
                            if (cipherValid) "Valid 10 unique letters"
                            else "${cleanedCipher.length}/10 letters · ${cleanedCipher.toSet().size} unique required (A–Z only)"
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("settings_cost_cipher_input")
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    digitsOrder.forEachIndexed { idx, digit ->
                        val ch = displayKey.getOrNull(idx) ?: '?'
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = "$digit=$ch",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFAF8F3),
                    border = BorderStroke(1.dp, Color(0xFFD9D1C0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val ex1 = AtelierLogic.encodeCostCipher(125.0, displayKey)
                    val ex2 = AtelierLogic.encodeCostCipher(100.0, displayKey)
                    val ex3 = AtelierLogic.encodeCostCipher(45.5, displayKey)
                    Text(
                        "Sample:  125 → $ex1   ·   100 → $ex2   ·   45.50 → $ex3",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = NavyObsidian,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Show Cost Code on Barcode Labels by default",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = db.settings.showCostCodeOnLabels,
                        onCheckedChange = { checked -> onUpdateSettings { it.copy(showCostCodeOnLabels = checked) } },
                        modifier = Modifier.testTag("settings_show_cost_code_default_switch")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                GoldPrimaryButton(
                    text = "Save Cost Cipher",
                    onClick = {
                        if (!cipherValid) {
                            onShowToast("Enter exactly 10 unique A–Z letters for the cipher key.")
                        } else {
                            onUpdateSettings { it.copy(costCipherKey = cleanedCipher) }
                            onShowToast("Cost cipher saved: $cleanedCipher")
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_cost_cipher_button")
                )
            }
        }

        item {
            AtelierCard {
                Text("Exchange & Return Policy (UAE)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Printed on POS receipts (A4 & Thermal 80mm) and Bespoke Kandoora invoices in English & Arabic. No cash refund · UAE Federal Law No. 15 of 2020 applies to defective items.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = posExDaysStr,
                        onValueChange = { posExDaysStr = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("POS Exch (Days)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("settings_pos_exchange_days_input")
                    )
                    OutlinedTextField(
                        value = tailorAltDaysStr,
                        onValueChange = { tailorAltDaysStr = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Alteration (Days)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("settings_tailor_alt_days_input")
                    )
                    OutlinedTextField(
                        value = holdDaysStr,
                        onValueChange = { holdDaysStr = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Hold (Days)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("settings_uncollected_hold_days_input")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                GoldPrimaryButton(
                    text = "Save Bill Policies",
                    onClick = {
                        val exD = (posExDaysStr.toIntOrNull() ?: 14).coerceIn(1, 90)
                        val altD = (tailorAltDaysStr.toIntOrNull() ?: 7).coerceIn(1, 60)
                        val hD = (holdDaysStr.toIntOrNull() ?: 60).coerceIn(7, 180)
                        onUpdateSettings {
                            it.copy(
                                posExchangeDays = exD,
                                tailorAlterationDays = altD,
                                uncollectedHoldDays = hD
                            )
                        }
                        onShowToast("Policy saved! POS: ${exD}d · Alteration: ${altD}d · Hold: ${hD}d")
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_bill_policy_button")
                )
            }
        }

        item {
            AtelierCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("Loyalty Program (Optional)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (db.settings.loyaltyEnabled) "ON — Points active across Clients, Bespoke, POS & WhatsApp."
                            else "OFF — Hidden everywhere. Turn ON only if you want customer points.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (db.settings.loyaltyEnabled) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = db.settings.loyaltyEnabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(loyaltyEnabled = checked) }
                            onShowToast(if (checked) "Loyalty Program turned ON" else "Loyalty Program turned OFF")
                        },
                        modifier = Modifier.testTag("settings_loyalty_enabled_switch")
                    )
                }
                if (db.settings.loyaltyEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = loyaltyEarnStr,
                            onValueChange = { loyaltyEarnStr = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                            label = { Text("Pts / 100") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("settings_loyalty_earn_input")
                        )
                        OutlinedTextField(
                            value = loyaltyRedeemValStr,
                            onValueChange = { loyaltyRedeemValStr = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                            label = { Text("${db.settings.currency} / Pt") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("settings_loyalty_value_input")
                        )
                        OutlinedTextField(
                            value = loyaltyMinStr,
                            onValueChange = { loyaltyMinStr = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("Min Pts") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("settings_loyalty_min_input")
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val previewEarn = (loyaltyEarnStr.toDoubleOrNull() ?: AtelierLogic.loyaltyEarnPer100(db.settings)).coerceAtLeast(0.0)
                    val previewVal = (loyaltyRedeemValStr.toDoubleOrNull() ?: AtelierLogic.loyaltyRedeemValue(db.settings)).coerceAtLeast(0.01)
                    val previewMin = (loyaltyMinStr.toIntOrNull() ?: AtelierLogic.loyaltyMinRedeem(db.settings)).coerceIn(1, 10000)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFAF8F3),
                        border = BorderStroke(1.dp, Color(0xFFD9D1C0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Rule: Spend 100 ${db.settings.currency} → Earn ${if (previewEarn % 1.0 == 0.0) previewEarn.toInt() else previewEarn} pts · 1 pt = ${AtelierLogic.formatMoney(previewVal, db.settings.currency)} · Min redeem: $previewMin pts",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = NavyObsidian,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = walletPassUrlStr,
                        onValueChange = { walletPassUrlStr = it },
                        label = { Text("Apple / Google Wallet Server URL (Optional)") },
                        placeholder = { Text("https://your-pass-server.com/wallet") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_loyalty_wallet_url_input")
                    )
                    Text(
                        "Native Apple Wallet (.pkpass) & Google Wallet require a signed pass server URL. Leave blank to share the digital PNG Loyalty Card & QR on WhatsApp.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GoldPrimaryButton(
                        text = "Save Loyalty Rules",
                        onClick = {
                            val earn = (loyaltyEarnStr.toDoubleOrNull() ?: 5.0).coerceIn(0.0, 100.0)
                            val valPer = (loyaltyRedeemValStr.toDoubleOrNull() ?: 1.0).coerceIn(0.01, 50.0)
                            val minPts = (loyaltyMinStr.toIntOrNull() ?: 10).coerceIn(1, 10000)
                            val wUrl = walletPassUrlStr.trim()
                            onUpdateSettings {
                                it.copy(
                                    loyaltyEarnPer100Aed = earn,
                                    loyaltyRedeemValuePerPoint = valPer,
                                    loyaltyMinRedeemPoints = minPts,
                                    walletPassBaseUrl = wUrl
                                )
                            }
                            onShowToast("Loyalty rules saved: ${if (earn % 1.0 == 0.0) earn.toInt() else earn} pts/100 · ${AtelierLogic.formatMoney(valPer, db.settings.currency)}/pt · min $minPts pts")
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_loyalty_rules_button")
                    )
                }
            }
        }

        item {
            AtelierCard {
                Text("Android App Download (APK)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Paste your latest GitHub Releases APK link (e.g. .../releases/latest/download/app.apk) so staff and customers on the website can download the latest Android app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = androidApkUrlStr,
                    onValueChange = { androidApkUrlStr = it },
                    label = { Text("APK / GitHub Releases URL") },
                    placeholder = { Text("https://github.com/user/repo/releases/latest/download/app.apk") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_android_apk_url_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                GoldPrimaryButton(
                    text = "Save APK Link",
                    onClick = {
                        val cleaned = androidApkUrlStr.trim()
                        onUpdateSettings { it.copy(androidApkUrl = cleaned) }
                        onShowToast(if (cleaned.isNotBlank()) "Android APK download link saved!" else "APK link cleared.")
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_android_apk_url_button")
                )
                val savedApk = db.settings.androidApkUrl.trim()
                if (savedApk.startsWith("https://", true) || savedApk.startsWith("http://", true)) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(savedApk)))
                                }.onFailure { onShowToast("Could not open APK link.") }
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_download_apk_button")
                        ) {
                            Text("Download APK", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val msg = "${db.settings.name} Android App (Latest APK):\n$savedApk"
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, msg)
                                    })
                                }.onFailure { onShowToast("Could not share APK link.") }
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("settings_share_apk_button")
                        ) {
                            Text("Share Link", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            AtelierCard {
                Text("Tailor Piece-Rate Pricing (${db.settings.currency})", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                val p = db.settings.tailorPricing
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = p.arabicOver48.toInt().toString(),
                        onValueChange = { v -> onUpdateSettings { it.copy(tailorPricing = it.tailorPricing.copy(arabicOver48 = v.toDoubleOrNull() ?: 22.0)) } },
                        label = { Text("AR 48+\"") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = p.arabicUnder48.toInt().toString(),
                        onValueChange = { v -> onUpdateSettings { it.copy(tailorPricing = it.tailorPricing.copy(arabicUnder48 = v.toDoubleOrNull() ?: 16.0)) } },
                        label = { Text("AR <48\"") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = p.kuwaitiOver48.toInt().toString(),
                        onValueChange = { v -> onUpdateSettings { it.copy(tailorPricing = it.tailorPricing.copy(kuwaitiOver48 = v.toDoubleOrNull() ?: 18.0)) } },
                        label = { Text("KW 48+\"") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = p.bathExtra.toInt().toString(),
                        onValueChange = { v -> onUpdateSettings { it.copy(tailorPricing = it.tailorPricing.copy(bathExtra = v.toDoubleOrNull() ?: 4.0)) } },
                        label = { Text("Bath +") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = p.outStitchExtra.toInt().toString(),
                        onValueChange = { v -> onUpdateSettings { it.copy(tailorPricing = it.tailorPricing.copy(outStitchExtra = v.toDoubleOrNull() ?: 3.0)) } },
                        label = { Text("Out Stitch +") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = p.handCuffExtra.toInt().toString(),
                        onValueChange = { v -> onUpdateSettings { it.copy(tailorPricing = it.tailorPricing.copy(handCuffExtra = v.toDoubleOrNull() ?: 4.0)) } },
                        label = { Text("Hand Cuff +") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            val capPreview = remember(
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
            AtelierCard {
                Text("Auto Delivery & Tailor Capacity", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Orders start ${capPreview.leadDays} day(s) ahead and automatically move to the next date once daily capacity is full.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pieces per Tailor / Day", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("Default: 5 pcs per active tailor", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(
                            onClick = {
                                val next = (db.settings.piecesPerTailorPerDay - 1).coerceIn(1, 50)
                                onUpdateSettings { it.copy(piecesPerTailorPerDay = next) }
                            },
                            modifier = Modifier.size(48.dp).testTag("settings_pcs_per_tailor_minus"),
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("−", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                        Text(
                            "${db.settings.piecesPerTailorPerDay}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        OutlinedButton(
                            onClick = {
                                val next = (db.settings.piecesPerTailorPerDay + 1).coerceIn(1, 50)
                                onUpdateSettings { it.copy(piecesPerTailorPerDay = next) }
                            },
                            modifier = Modifier.size(48.dp).testTag("settings_pcs_per_tailor_plus"),
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("+", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Starting Lead Days", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("Default: 7 days (1 week from order date)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(
                            onClick = {
                                val next = (db.settings.deliveryLeadDays - 1).coerceIn(0, 60)
                                onUpdateSettings { it.copy(deliveryLeadDays = next) }
                            },
                            modifier = Modifier.size(48.dp).testTag("settings_lead_days_minus"),
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("−", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                        Text(
                            "${db.settings.deliveryLeadDays}d",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        OutlinedButton(
                            onClick = {
                                val next = (db.settings.deliveryLeadDays + 1).coerceIn(0, 60)
                                onUpdateSettings { it.copy(deliveryLeadDays = next) }
                            },
                            modifier = Modifier.size(48.dp).testTag("settings_lead_days_plus"),
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("+", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fabric / pc · 48\"+ (m)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("Default: 3.5 m deducted per adult piece", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(
                            onClick = {
                                val next = AtelierLogic.roundMeters((db.settings.fabricMetersStandard - 0.5).coerceIn(1.0, 10.0))
                                onUpdateSettings { it.copy(fabricMetersStandard = next) }
                            },
                            modifier = Modifier.size(48.dp).testTag("settings_fabric_std_minus"),
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("−", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                        Text(
                            AtelierLogic.formatMeters(db.settings.fabricMetersStandard),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        OutlinedButton(
                            onClick = {
                                val next = AtelierLogic.roundMeters((db.settings.fabricMetersStandard + 0.5).coerceIn(1.0, 10.0))
                                onUpdateSettings { it.copy(fabricMetersStandard = next) }
                            },
                            modifier = Modifier.size(48.dp).testTag("settings_fabric_std_plus"),
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("+", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fabric / pc · Under 48\" (m)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("Default: 3.0 m deducted per small piece", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(
                            onClick = {
                                val next = AtelierLogic.roundMeters((db.settings.fabricMetersUnder48 - 0.5).coerceIn(1.0, 10.0))
                                onUpdateSettings { it.copy(fabricMetersUnder48 = next) }
                            },
                            modifier = Modifier.size(48.dp).testTag("settings_fabric_u48_minus"),
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("−", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                        Text(
                            AtelierLogic.formatMeters(db.settings.fabricMetersUnder48),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        OutlinedButton(
                            onClick = {
                                val next = AtelierLogic.roundMeters((db.settings.fabricMetersUnder48 + 0.5).coerceIn(1.0, 10.0))
                                onUpdateSettings { it.copy(fabricMetersUnder48 = next) }
                            },
                            modifier = Modifier.size(48.dp).testTag("settings_fabric_u48_plus"),
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("+", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFECFDF5),
                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val activeLabel = if (capPreview.activeTailors > 0) "${capPreview.activeTailors} active" else "0 active (min 1 slot)"
                    Text(
                        "$activeLabel × ${capPreview.piecesPerTailor} pcs = ${capPreview.dailyCapacity} pcs/day max · Next free: ${capPreview.date} (${capPreview.bookedOnDate}/${capPreview.dailyCapacity})",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccess,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }

        item {
            FabricRatesSettingsCard(
                db = db,
                onUpdateSettings = onUpdateSettings,
                onAddFabric = onAddFabric,
                onDeleteFabric = onDeleteFabric,
                onAddProduct = onAddProduct,
                onShowToast = onShowToast
            )
        }

        item {
            SectionHeader(
                "Master Tailors (Fair Queue)",
                "${db.tailors.count { it.active }} active",
                trailing = {
                    OutlinedButton(onClick = { showAddTailor = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Add")
                    }
                }
            )
        }

        items(db.tailors, key = { it.id }) { t ->
            AtelierCard(padding = 12.dp) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${t.specialty} · Skills: ${t.skills.joinToString("+").uppercase()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = t.active, onCheckedChange = { onToggleTailor(t.id) })
                        IconButton(onClick = { onDeleteTailor(t.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete tailor", tint = CrimsonError)
                        }
                    }
                }
            }
        }

        item {
            AtelierCard {
                Text("Backup & Data", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { shareText(context, "My Style JSON Backup", onExportJson()) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp), tint = CrimsonError)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset Demo", color = CrimsonError)
                    }
                }
            }
        }

        item {
            val appVersion = remember(context) {
                try {
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
                } catch (_: Exception) {
                    "1.0"
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavyObsidian,
                border = BorderStroke(1.2.dp, BurnishedGold),
                modifier = Modifier.fillMaxWidth().testTag("settings_app_info_card")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "APP INFO",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = GoldLight,
                            letterSpacing = 0.8.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BurnishedGold.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f))
                        ) {
                            Text(
                                "v$appVersion",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldLight,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        "MY STYLE Gents Garments",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        "Bespoke Tailoring, POS, Multi-Branch & Cloud Sync Suite",
                        fontSize = 11.5.sp,
                        color = Color(0xFFCBD5E1)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "App Developed by Mubarak",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldLight,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }
    }

    if (showAddTailor) {
        AlertDialog(
            onDismissRequest = { showAddTailor = false },
            title = { Text("Add Master Tailor") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newTailorName, onValueChange = { newTailorName = it }, label = { Text("Tailor Name") }, singleLine = true)
                    OutlinedTextField(value = newTailorSpec, onValueChange = { newTailorSpec = it }, label = { Text("Specialty") }, singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("arabic" to "Arabic / Emirati", "kuwaiti" to "Kuwaiti / Saudi").forEach { (k, label) ->
                            val sel = newTailorSkills.contains(k)
                            SelectChip(label, sel, onClick = {
                                newTailorSkills = if (sel && newTailorSkills.size > 1) newTailorSkills - k else newTailorSkills + k
                            })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newTailorName.isNotBlank()) {
                        onAddTailor(TailorMaster(AtelierLogic.uid("tl"), newTailorName.trim(), newTailorSpec, newTailorSkills.toList(), 55.0, true))
                        newTailorName = ""; showAddTailor = false
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddTailor = false }) { Text("Cancel") } }
        )
    }

    if (showAddUser) {
        val tailorNames = db.tailors.map { it.name }
        val effectiveLinked = newUserLinkedTailor.ifBlank { tailorNames.firstOrNull() ?: "" }
        AlertDialog(
            onDismissRequest = { showAddUser = false },
            title = { Text("Create User Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newUserName,
                        onValueChange = { newUserName = it; newUserError = null },
                        label = { Text("Full Name") },
                        placeholder = { Text("e.g., Master Iqbal") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_user_name_input")
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Access Role", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "tailor" to "Tailor",
                                "stylist" to "Shop Staff",
                                "manager" to "Manager",
                                "owner" to "Owner"
                            ).forEach { (roleKey, label) ->
                                SelectChip(
                                    label = label,
                                    selected = newUserRole == roleKey,
                                    onClick = { newUserRole = roleKey }
                                )
                            }
                        }
                        Text(
                            when (newUserRole) {
                                "owner", "manager" -> "Full access: Financials, Dashboard, Sheets, Tailor Wages & Settings."
                                "stylist" -> "Entry only: Bespoke, Clients, POS, Orders & KOT. Cannot see Financials or Tailor Wages."
                                else -> "Private view: Assigned KOT jobs, sizes & own stitched count only."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (newUserRole == "tailor") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "Link to Master Tailor (sees only assigned jobs & sizes)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (tailorNames.isNotEmpty()) {
                                AtelierDropdown(
                                    value = effectiveLinked,
                                    options = tailorNames,
                                    onSelect = { newUserLinkedTailor = it }
                                )
                            } else {
                                Text(
                                    "Will match orders assigned to this user's name.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BurnishedGold
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = newUserPin,
                        onValueChange = { raw ->
                            newUserPin = raw.filter { it.isDigit() }.take(4)
                            newUserError = null
                        },
                        label = { Text("4-Digit Login PIN") },
                        placeholder = { Text("e.g., 6666") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_user_pin_input")
                    )
                    if (newUserError != null) {
                        Text(
                            text = newUserError!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonError
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = newUserName.trim()
                        when {
                            trimmed.isEmpty() -> newUserError = "Please enter a user name."
                            newUserPin.length != 4 -> newUserError = "PIN must be exactly 4 digits."
                            else -> {
                                val parts = trimmed.split(" ").filter { it.isNotBlank() }
                                val avatar = if (parts.size >= 2) {
                                    "${parts[0].first()}${parts[1].first()}".uppercase()
                                } else {
                                    trimmed.take(2).uppercase()
                                }
                                val roleLabel = when (newUserRole) {
                                    "owner" -> "Owner / Master"
                                    "manager" -> "Shop Manager"
                                    "stylist" -> "Shop Staff (Entry Only)"
                                    else -> "Tailor (Assigned Only)"
                                }
                                val linked = if (newUserRole == "tailor") {
                                    effectiveLinked.ifBlank { trimmed }
                                } else {
                                    ""
                                }
                                onAddStaff(
                                    StaffMember(
                                        id = AtelierLogic.uid("st"),
                                        name = trimmed,
                                        role = newUserRole,
                                        roleLabel = roleLabel,
                                        pin = newUserPin,
                                        avatar = avatar,
                                        linkedTailorName = linked
                                    )
                                )
                                showAddUser = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_create_user_button")
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showAddUser = false }) { Text("Cancel") } }
        )
    }

    editingPinStaff?.let { target ->
        AlertDialog(
            onDismissRequest = { editingPinStaff = null },
            title = { Text("Update PIN · ${target.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editingPinValue,
                        onValueChange = { raw ->
                            editingPinValue = raw.filter { it.isDigit() }.take(4)
                            editingPinError = null
                        },
                        label = { Text("New 4-Digit PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_user_pin_input")
                    )
                    if (editingPinError != null) {
                        Text(editingPinError!!, style = MaterialTheme.typography.labelSmall, color = CrimsonError)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (editingPinValue.length != 4) {
                        editingPinError = "PIN must be exactly 4 digits."
                    } else {
                        onUpdateStaffPin(target.id, editingPinValue)
                        editingPinStaff = null
                    }
                }) { Text("Save PIN") }
            },
            dismissButton = { TextButton(onClick = { editingPinStaff = null }) { Text("Cancel") } }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset to Demo Data?") },
            text = { Text("This will restore the default sample orders, retail catalog, staff accounts, and tailors.") },
            confirmButton = {
                TextButton(onClick = { onResetDemo(); showResetConfirm = false }) { Text("Reset", color = CrimsonError) }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun FabricRatesSettingsCard(
    db: AtelierDatabase,
    onUpdateSettings: ((ShopSettings) -> ShopSettings) -> Unit,
    onAddFabric: (String) -> Unit,
    onDeleteFabric: (String) -> Unit,
    onAddProduct: (ProductItem) -> Unit,
    onShowToast: (String) -> Unit
) {
    var showAddFabricModal by remember { mutableStateOf(false) }
    var fabricPendingDelete by remember { mutableStateOf<String?>(null) }
    val deletedSet = remember(db.settings.deletedFabricOptions) {
        db.settings.deletedFabricOptions.map { it.trim().lowercase() }.toSet()
    }
    val allFabrics = remember(db.fabricOptions, deletedSet) {
        (db.fabricOptions + AtelierConstants.DEFAULT_FABRICS)
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.lowercase() !in deletedSet }
            .distinctBy { it.lowercase() }
    }
    var rateInputs by remember(db.settings.branchId, db.settings.fabricPrices, allFabrics) {
        mutableStateOf(
            allFabrics.associateWith { fab ->
                val v = db.settings.fabricPrices[fab]
                    ?: AtelierConstants.DEFAULT_FABRIC_PRICES[fab]
                    ?: 0.0
                if (v > 0.0) {
                    if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
                } else ""
            }
        )
    }
    var meterInputs by remember(db.settings.branchId, db.settings.fabricMetersMap, allFabrics) {
        mutableStateOf(
            allFabrics.associateWith { fab ->
                val v = db.settings.fabricMetersMap[fab] ?: 0.0
                if (v > 0.0) {
                    val r = AtelierLogic.roundMeters(v)
                    if (r % 1.0 == 0.0) r.toInt().toString() else r.toString()
                } else ""
            }
        )
    }
    var newFabricName by remember { mutableStateOf("") }
    var newFabricRate by remember { mutableStateOf("") }
    var newFabricMeters by remember { mutableStateOf("") }

    AtelierCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Fabric Rates & Cloth Measurements",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Auto-fills order rate & meters/piece when each fabric is selected (Riyala default: 800).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = { showAddFabricModal = true },
            colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = GoldLight),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("settings_add_fabric_roll_button")
        ) {
            Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("+ Add Fabric (Colors, Meters & Photos)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        Spacer(modifier = Modifier.height(10.dp))

        allFabrics.forEach { fabric ->
            val currentRate = rateInputs[fabric]?.toDoubleOrNull()
                ?: db.settings.fabricPrices[fabric]
                ?: AtelierConstants.DEFAULT_FABRIC_PRICES[fabric]
                ?: 0.0
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            fabric,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (currentRate > 0.0) {
                            DirhamAmountText(
                                amount = currentRate,
                                decimals = 0,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = BurnishedGold
                            )
                        }
                        IconButton(
                            onClick = {
                                if (allFabrics.size <= 1) {
                                    onShowToast("Keep at least 1 fabric option.")
                                } else {
                                    fabricPendingDelete = fabric
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("fabric_delete_btn_${fabric.take(8).lowercase().replace(' ', '_')}")
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Delete $fabric",
                                tint = CrimsonError,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = rateInputs[fabric] ?: "",
                            onValueChange = { v ->
                                rateInputs = rateInputs.toMutableMap().apply { put(fabric, v) }
                            },
                            label = { Text("Rate / Pc", fontSize = 11.sp) },
                            placeholder = { Text("e.g. 800", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("fabric_rate_input_${fabric.take(8).lowercase().replace(' ', '_')}")
                        )
                        OutlinedTextField(
                            value = meterInputs[fabric] ?: "",
                            onValueChange = { v ->
                                meterInputs = meterInputs.toMutableMap().apply { put(fabric, v) }
                            },
                            label = { Text("m / pc (opt)", fontSize = 11.sp) },
                            placeholder = { Text("Auto", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        GoldPrimaryButton(
            text = "Save Fabric Rates & Measurements",
            onClick = {
                val updatedPrices = db.settings.fabricPrices.toMutableMap()
                val updatedMeters = db.settings.fabricMetersMap.toMutableMap()
                allFabrics.forEach { fab ->
                    val r = rateInputs[fab]?.trim()?.toDoubleOrNull()
                    if (r != null && r > 0.0) {
                        updatedPrices[fab] = r
                    } else if (rateInputs[fab]?.trim().isNullOrEmpty()) {
                        updatedPrices.remove(fab)
                    }
                    val m = meterInputs[fab]?.trim()?.toDoubleOrNull()
                    if (m != null && m > 0.0) {
                        updatedMeters[fab] = AtelierLogic.roundMeters(m)
                    } else {
                        updatedMeters.remove(fab)
                    }
                }
                onUpdateSettings {
                    it.copy(
                        fabricPrices = updatedPrices,
                        fabricMetersMap = updatedMeters
                    )
                }
                onShowToast("Fabric rates & cloth measurements saved!")
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("save_fabric_rates_button")
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            "Add New Fabric Type",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = newFabricName,
            onValueChange = { newFabricName = it },
            label = { Text("Fabric Name") },
            placeholder = { Text("e.g. Royal Silk") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("new_fabric_name_input")
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newFabricRate,
                onValueChange = { newFabricRate = it },
                label = { Text("Rate") },
                placeholder = { Text("800") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("new_fabric_rate_input")
            )
            OutlinedTextField(
                value = newFabricMeters,
                onValueChange = { newFabricMeters = it },
                label = { Text("m / pc") },
                placeholder = { Text("3.5") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .weight(0.8f)
                    .testTag("new_fabric_meters_input")
            )
            OutlinedButton(
                onClick = {
                    val clean = newFabricName.trim()
                    if (clean.isEmpty()) {
                        onShowToast("Enter a fabric name first.")
                        return@OutlinedButton
                    }
                    onAddFabric(clean)
                    val rateVal = newFabricRate.trim().toDoubleOrNull()
                    val meterVal = newFabricMeters.trim().toDoubleOrNull()
                    if ((rateVal != null && rateVal > 0.0) || (meterVal != null && meterVal > 0.0)) {
                        onUpdateSettings { s ->
                            s.copy(
                                fabricPrices = if (rateVal != null && rateVal > 0.0) {
                                    s.fabricPrices + (clean to rateVal)
                                } else s.fabricPrices,
                                fabricMetersMap = if (meterVal != null && meterVal > 0.0) {
                                    s.fabricMetersMap + (clean to AtelierLogic.roundMeters(meterVal))
                                } else s.fabricMetersMap
                            )
                        }
                    }
                    newFabricName = ""
                    newFabricRate = ""
                    newFabricMeters = ""
                    onShowToast("Added fabric: $clean")
                },
                modifier = Modifier.testTag("add_fabric_rate_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add fabric", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add")
            }
        }
    }

    if (showAddFabricModal) {
        AddFabricDialog(
            initial = null,
            categories = db.categories,
            fabricOptions = db.fabricOptions,
            settings = db.settings,
            onSave = { product, regName, defRate, defPerPc ->
                onAddProduct(product)
                if (regName.isNotBlank()) onAddFabric(regName)
                if (defRate != null || defPerPc != null) {
                    onUpdateSettings { s ->
                        s.copy(
                            fabricPrices = if (defRate != null && defRate > 0.0) s.fabricPrices + (regName to defRate) else s.fabricPrices,
                            fabricMetersMap = if (defPerPc != null && defPerPc > 0.0) s.fabricMetersMap + (regName to defPerPc) else s.fabricMetersMap
                        )
                    }
                }
                onShowToast("Added fabric ${product.name} (${product.variants.size} color(s), ${AtelierLogic.formatMeters(product.stockMeters)})")
            },
            onDismiss = { showAddFabricModal = false }
        )
    }

    fabricPendingDelete?.let { fabName ->
        AlertDialog(
            onDismissRequest = { fabricPendingDelete = null },
            title = { Text("Delete Fabric?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Remove \"$fabName\" from your fabric list and rates? Existing orders keep their saved fabric name.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteFabric(fabName)
                        fabricPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_fabric_button")
                ) {
                    Text("Delete", color = CrimsonError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { fabricPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}


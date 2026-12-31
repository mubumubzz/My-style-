package com.example.ui.screens

import com.example.util.tr

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AtelierConstants
import com.example.data.AtelierDatabase
import com.example.data.AtelierLogic
import com.example.data.BespokeKandooraItem
import com.example.data.BespokeKandooraItemWithMeasurements
import com.example.data.BespokeOrder
import com.example.data.KandooraMeasurements
import androidx.compose.ui.platform.testTag
import com.example.data.OrderStatuses
import com.example.data.PaymentModes
import com.example.data.ShopSettings
import com.example.data.DeliveryScheduler
import com.example.data.VisualModelOption
import com.example.data.defaultDeliveryDateStr
import com.example.data.nowIso
import com.example.ui.components.AtelierDropdown
import com.example.ui.components.ButtonZipVisualGrid
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.ChestPocketVisualRow
import com.example.ui.components.DirhamAmountText
import com.example.ui.components.EmiratiWorkVisualCards
import com.example.ui.components.KandooraSketchCanvas
import com.example.ui.components.MonoText
import com.example.util.FabricVariantIcon
import com.example.ui.components.OptionEditorDialog
import com.example.ui.components.PlacketVisualRow
import com.example.ui.components.PocketVectorDrawing
import com.example.ui.components.SketchPadDialog
import com.example.ui.components.VisualOptionRow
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BespokeOrderScreen(
    db: AtelierDatabase,
    activeStaffName: String,
    prefillOrder: BespokeOrder?,
    onPrefillConsumed: () -> Unit,
    onSaveOrder: (BespokeOrder, Boolean) -> Unit,
    onAddFabric: (String) -> Unit,
    onAddWorkTag: (String) -> Unit,
    onUpdateSettings: ((ShopSettings) -> ShopSettings) -> Unit,
    onShowToast: (String) -> Unit,
    showTailorWages: Boolean = true
) {
    var clientSearch by rememberSaveable { mutableStateOf("") }
    var customerName by rememberSaveable { mutableStateOf("") }
    var customerPhone by rememberSaveable { mutableStateOf("") }
    var autoDeliveryDate by rememberSaveable { mutableStateOf(true) }
    var deliveryDate by rememberSaveable {
        mutableStateOf(
            DeliveryScheduler.computeSchedule(
                orders = db.orders,
                tailors = db.tailors,
                settings = db.settings,
                requestedQty = 1
            ).date
        )
    }
    var isUrgent by rememberSaveable { mutableStateOf(false) }
    var discountType by rememberSaveable { mutableStateOf("None") }
    var discountValueStr by rememberSaveable { mutableStateOf("0") }
    var loyaltyRedeemedPts by rememberSaveable { mutableStateOf(0) }
    var advanceStr by rememberSaveable { mutableStateOf("") }
    var advanceMode by rememberSaveable { mutableStateOf(PaymentModes.CASH) }

    val draftPieces = remember { mutableStateListOf(createInitialPiece(db)) }
    var showCopyDialog by remember { mutableStateOf(false) }
    var showAddFabricDialog by remember { mutableStateOf(false) }
    var newFabricInput by remember { mutableStateOf("") }
    var showAddTagDialog by remember { mutableStateOf(false) }
    var newTagInput by remember { mutableStateOf("") }
    var showClientScanner by remember { mutableStateOf(false) }

    val existingCustomers = remember(db.orders) { AtelierLogic.aggregateCustomers(db.orders) }
    val vipCustomers = remember(existingCustomers) {
        existingCustomers.filter { it.vipTier == "Platinum" || it.vipTier == "Gold" }
    }
    val clientSearchMatches = remember(existingCustomers, clientSearch) {
        val q = clientSearch.trim()
        if (q.isEmpty()) emptyList()
        else existingCustomers.filter {
            it.name.contains(q, ignoreCase = true) || it.phone.contains(q, ignoreCase = true)
        }.take(6)
    }
    var vipDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(prefillOrder) {
        if (prefillOrder != null) {
            customerName = prefillOrder.customerName
            customerPhone = prefillOrder.customerPhone
            if (prefillOrder.items.isNotEmpty()) {
                draftPieces.clear()
                prefillOrder.items.forEach { src ->
                    val fairTailor = AtelierLogic.pickNextFairTailor(db.orders, db.tailors, src.spec.style)
                    draftPieces.add(
                        src.copy(
                            spec = src.spec.copy(
                                id = AtelierLogic.uid("it"),
                                assignedTailor = fairTailor?.name ?: src.spec.assignedTailor,
                                itemStatus = OrderStatuses.IN_CUTTING,
                                completedQty = 0,
                                completedPieceNumbers = emptyList(),
                                sketchStrokes = emptyList(),
                                pocketSketchStrokes = emptyList(),
                                pocketSketchNote = ""
                            )
                        )
                    )
                }
            }
            onPrefillConsumed()
        }
    }

    val totalPieces = draftPieces.sumOf { it.spec.quantity.coerceAtLeast(1) }
    val deliverySchedule = remember(
        db.orders,
        db.tailors,
        db.settings.piecesPerTailorPerDay,
        db.settings.deliveryLeadDays,
        db.settings.branchId,
        totalPieces
    ) {
        DeliveryScheduler.computeSchedule(
            orders = db.orders,
            tailors = db.tailors,
            settings = db.settings,
            requestedQty = totalPieces
        )
    }
    val selectedDateBooked = remember(db.orders, deliveryDate) {
        DeliveryScheduler.bookedOnDate(deliveryDate, db.orders)
    }
    val selectedDateExceeds = (selectedDateBooked + totalPieces) > deliverySchedule.dailyCapacity
    val selectedDateIsFull = selectedDateBooked >= deliverySchedule.dailyCapacity

    LaunchedEffect(db.settings.branchId) {
        autoDeliveryDate = true
        deliveryDate = DeliveryScheduler.computeSchedule(
            orders = db.orders,
            tailors = db.tailors,
            settings = db.settings,
            requestedQty = totalPieces
        ).date
    }

    LaunchedEffect(deliverySchedule.date, autoDeliveryDate) {
        if (autoDeliveryDate) {
            deliveryDate = deliverySchedule.date
        }
    }

    val subtotal = draftPieces.sumOf { it.spec.price * it.spec.quantity.coerceAtLeast(1) }
    val clientLoyalty = remember(customerPhone, customerName, db.orders, db.retailSales, db.settings.loyaltyEnabled, db.settings.loyaltyEarnPer100Aed, db.settings.loyaltyRedeemValuePerPoint, db.settings.loyaltyMinRedeemPoints) {
        AtelierLogic.customerLoyaltySummary(customerPhone, customerName, db.orders, db.retailSales, db.settings)
    }
    val maxRedeemPts = AtelierLogic.maxRedeemablePoints(clientLoyalty.availablePoints, subtotal, db.settings)
    val effectiveLoyaltyPts = if (db.settings.loyaltyEnabled) loyaltyRedeemedPts.coerceIn(0, maxRedeemPts) else 0
    val loyaltyDiscountAed = kotlin.math.round(effectiveLoyaltyPts * AtelierLogic.loyaltyRedeemValue(db.settings) * 100.0) / 100.0
    val discTypeKey = when (discountType) {
        "Percent (%)" -> "percent"
        "Fixed (AED)" -> "fixed"
        else -> ""
    }
    val discountVal = discountValueStr.toDoubleOrNull() ?: 0.0
    val discountAmt = AtelierLogic.computeDiscount(subtotal, discTypeKey, discountVal)
    val totalAmount = (subtotal - discountAmt).coerceAtLeast(0.0)
    val estEarnedPts = AtelierLogic.calculateEarnedPoints(totalAmount, db.settings)
    val vatAmount = AtelierLogic.extractIncludedVat(totalAmount, db.settings.vatRate)
    val netExVat = (totalAmount - vatAmount).coerceAtLeast(0.0)
    val advancePaid = (advanceStr.toDoubleOrNull() ?: 0.0).coerceIn(0.0, totalAmount)
    val balanceDue = (totalAmount - advancePaid).coerceAtLeast(0.0)
    val tailorTotalAll = draftPieces.sumOf {
        val bd = AtelierLogic.calculateTailorPieceRate(it, db.settings.tailorPricing)
        (if (it.spec.tailorPieceRate > 0) it.spec.tailorPieceRate else bd.total) * it.spec.quantity.coerceAtLeast(1)
    }

    fun resetOrder() {
        clientSearch = ""
        customerName = ""
        customerPhone = ""
        autoDeliveryDate = true
        deliveryDate = DeliveryScheduler.computeSchedule(
            orders = db.orders,
            tailors = db.tailors,
            settings = db.settings,
            requestedQty = 1
        ).date
        isUrgent = false
        discountType = "None"
        discountValueStr = "0"
        loyaltyRedeemedPts = 0
        advanceStr = ""
        advanceMode = PaymentModes.CASH
        draftPieces.clear()
        draftPieces.add(createInitialPiece(db))
    }

    fun submitOrder(openPrint: Boolean) {
        if (customerName.isBlank()) {
            onShowToast("Please enter customer name.")
            return
        }
        val missingNeckIdx = draftPieces.indexOfFirst { it.measurements.neck.isBlank() }
        if (missingNeckIdx >= 0) {
            onShowToast("Please enter Neck measurement for Piece #${missingNeckIdx + 1} (required).")
            return
        }
        val (finalized, didSplit) = AtelierLogic.splitUnder48ItemsFairly(
            items = draftPieces.toList(),
            existingOrders = db.orders,
            tailors = db.tailors,
            pricing = db.settings.tailorPricing
        )
        val order = BespokeOrder(
            id = AtelierLogic.uid("ord"),
            invoiceNo = AtelierLogic.formatBillNo(db.settings.orderBillPrefix, db.settings.nextOrderNumber, "K-"),
            customerName = customerName.trim(),
            customerPhone = customerPhone.trim(),
            staffName = activeStaffName,
            createdAtIso = nowIso(),
            deliveryDate = deliveryDate.ifBlank { deliverySchedule.date },
            items = finalized,
            subtotal = subtotal,
            discountType = discTypeKey,
            discountValue = discountVal,
            discountAmount = discountAmt,
            totalAmount = totalAmount,
            vatAmount = vatAmount,
            advancePaid = advancePaid,
            advancePaymentMode = advanceMode,
            status = OrderStatuses.IN_CUTTING,
            isUrgent = isUrgent,
            loyaltyPointsRedeemed = effectiveLoyaltyPts
        )
        onSaveOrder(order, openPrint)
        if (didSplit) {
            val splitSummary = finalized
                .filter { AtelierLogic.isUnder48Length(it.measurements.length) }
                .groupBy { it.spec.assignedTailor.substringBefore(" (") }
                .entries.joinToString(", ") { (t, lst) -> "$t ×${lst.sumOf { it.spec.quantity }}" }
            onShowToast("Under 48\" divided equally: $splitSummary")
        }
        resetOrder()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp)
    ) {
        // Page Header Row (Matches Screenshot 1)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr("New Order", "طلب جديد"),
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    MonoText(
                        "#${AtelierLogic.formatBillNo(db.settings.orderBillPrefix, db.settings.nextOrderNumber, "K-")}",
                        color = GoldDark,
                        fontSize = 14,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HeaderPillButton(
                        text = "Copy Sizes",
                        icon = { Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp)) },
                        onClick = { showCopyDialog = true }
                    )
                    HeaderPillButton(
                        text = "Reset",
                        icon = { Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp)) },
                        onClick = { resetOrder(); onShowToast("Order form reset") }
                    )
                }
            }
        }

        // Client Card (Matches Screenshot 1)
        item {
            GlassCard {
                OutlinedTextField(
                    value = clientSearch,
                    onValueChange = { clientSearch = it },
                    placeholder = { Text("Find returning client or scan QR/code...", fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        IconButton(
                            onClick = { showClientScanner = true },
                            modifier = Modifier.testTag("bespoke_client_scan_button")
                        ) {
                            Icon(
                                Icons.Default.QrCodeScanner,
                                contentDescription = "Scan client QR or old bill",
                                tint = GoldDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("bespoke_client_search_input")
                )
                Spacer(modifier = Modifier.height(4.dp))

                if (clientSearch.isNotBlank()) {
                    if (clientSearchMatches.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            clientSearchMatches.forEach { match ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            customerName = match.name
                                            customerPhone = match.phone
                                            clientSearch = ""
                                            match.lastOrder?.items?.firstOrNull()?.let { prev ->
                                                draftPieces[0] = draftPieces[0].copy(measurements = prev.measurements)
                                            }
                                            onShowToast("Loaded ${match.name}")
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            match.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            match.phone,
                                            fontSize = 11.5.sp,
                                            color = MutedSlate,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            "No matching client found",
                            fontSize = 11.5.sp,
                            color = MutedSlate,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                    }
                } else if (vipCustomers.isNotEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { vipDropdownExpanded = true }
                                .testTag("bespoke_vip_dropdown"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth().height(38.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Star,
                                            contentDescription = null,
                                            tint = GoldDark,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            tr("VIP Clients (${vipCustomers.size})", "عملاء VIP (${vipCustomers.size})"),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Select VIP client",
                                        tint = MutedSlate,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        DropdownMenu(
                            expanded = vipDropdownExpanded,
                            onDismissRequest = { vipDropdownExpanded = false },
                            modifier = Modifier.heightIn(max = 280.dp)
                        ) {
                            vipCustomers.forEach { vip ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                vip.name,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                vip.vipTier,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (vip.vipTier == "Platinum") NavyObsidian else GoldDark
                                            )
                                        }
                                    },
                                    onClick = {
                                        vipDropdownExpanded = false
                                        customerName = vip.name
                                        customerPhone = vip.phone
                                        vip.lastOrder?.items?.firstOrNull()?.let { prev ->
                                            draftPieces[0] = draftPieces[0].copy(measurements = prev.measurements)
                                        }
                                        onShowToast("Loaded ${vip.name}")
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    placeholder = { Text("Customer name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    placeholder = { Text("Mobile / WhatsApp *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bespoke_staff_locked_row")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = "Staff locked to logged-in user",
                                tint = GoldDark,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                "Staff: $activeStaffName",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            tr("Log out to switch", "سجّل خروج للتبديل"),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MutedSlate
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = deliveryDate,
                        onValueChange = {
                            deliveryDate = it
                            autoDeliveryDate = false
                        },
                        label = { Text(if (autoDeliveryDate) "Delivery Date (Auto)" else "Delivery Date (Manual)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("bespoke_delivery_date_input")
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isUrgent) CrimsonError else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, if (isUrgent) CrimsonError else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .height(52.dp)
                            .clickable { isUrgent = !isUrgent }
                            .testTag("bespoke_urgent_button")
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "Urgent",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isUrgent) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                val capBg = when {
                    selectedDateIsFull -> Color(0xFFFEE2E2)
                    selectedDateExceeds -> AmberSoft
                    else -> Color(0xFFECFDF5)
                }
                val capFg = when {
                    selectedDateIsFull -> CrimsonError
                    selectedDateExceeds -> AmberHighlight
                    else -> EmeraldSuccess
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = capBg,
                    border = BorderStroke(1.dp, capFg.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("delivery_capacity_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val tailorRuleLabel = if (deliverySchedule.activeTailors > 0) {
                                "${deliverySchedule.activeTailors} Tailors × ${deliverySchedule.piecesPerTailor} = ${deliverySchedule.dailyCapacity} pcs/day"
                            } else {
                                "0 active (min 1) × ${deliverySchedule.piecesPerTailor} = ${deliverySchedule.dailyCapacity} pcs/day"
                            }
                            Text(
                                tailorRuleLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = NavyObsidian
                            )
                            Text(
                                if (autoDeliveryDate) "AUTO · +${deliverySchedule.leadDays}d" else "MANUAL",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = capFg
                            )
                        }
                        val statusLine = when {
                            selectedDateIsFull ->
                                "$deliveryDate FULL ($selectedDateBooked/${deliverySchedule.dailyCapacity} pcs) · Next free: ${deliverySchedule.date}"
                            selectedDateExceeds ->
                                "$deliveryDate has $selectedDateBooked/${deliverySchedule.dailyCapacity} pcs (+$totalPieces exceeds limit) · Next free: ${deliverySchedule.date}"
                            else ->
                                "$deliveryDate: $selectedDateBooked/${deliverySchedule.dailyCapacity} pcs booked · ${(deliverySchedule.dailyCapacity - selectedDateBooked).coerceAtLeast(0)} left"
                        }
                        Text(statusLine, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = capFg)
                        if (autoDeliveryDate && deliverySchedule.skippedFullDays.isNotEmpty()) {
                            val skippedPreview = deliverySchedule.skippedFullDays.take(2)
                                .joinToString(", ") { "${it.shortLabel} (${it.bookedPieces}/${it.capacity})" }
                            Text(
                                "Auto-moved past full day(s): $skippedPreview",
                                fontSize = 10.sp,
                                color = MutedSlate
                            )
                        }
                        if (!autoDeliveryDate || selectedDateExceeds || selectedDateIsFull) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = NavyObsidian,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        autoDeliveryDate = true
                                        deliveryDate = deliverySchedule.date
                                    }
                                    .testTag("delivery_auto_pick_button")
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        "Use Auto Free Date (${deliverySchedule.date})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldLight
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    deliverySchedule.upcomingDays.forEach { slot ->
                        val isSelected = deliveryDate == slot.date
                        val isAutoTarget = deliverySchedule.date == slot.date
                        val bg = when {
                            isSelected -> NavyObsidian
                            slot.isFull -> Color(0xFFFEE2E2)
                            slot.bookedPieces + totalPieces > slot.capacity -> AmberSoft
                            else -> Color.White
                        }
                        val borderCol = when {
                            isSelected -> BurnishedGold
                            slot.isFull -> CrimsonError.copy(alpha = 0.6f)
                            slot.bookedPieces + totalPieces > slot.capacity -> AmberHighlight.copy(alpha = 0.6f)
                            else -> Color(0xFFDDE3EC)
                        }
                        val qtyColor = when {
                            isSelected -> GoldLight
                            slot.isFull -> CrimsonError
                            slot.bookedPieces + totalPieces > slot.capacity -> AmberHighlight
                            else -> EmeraldSuccess
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bg,
                            border = BorderStroke(if (isSelected || isAutoTarget) 1.5.dp else 1.dp, borderCol),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable {
                                    deliveryDate = slot.date
                                    autoDeliveryDate = (slot.date == deliverySchedule.date)
                                }
                                .testTag("delivery_slot_${slot.date}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    slot.shortLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else NavyObsidian
                                )
                                Text(
                                    "${slot.bookedPieces}/${slot.capacity}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = qtyColor
                                )
                            }
                        }
                    }
                }
            }
        }

        // Piece Cards (Matches Screenshots 1-5 EXACTLY!)
        draftPieces.forEachIndexed { idx, piece ->
            item(key = piece.spec.id) {
                BespokePieceCard(
                    index = idx + 1,
                    piece = piece,
                    canDelete = draftPieces.size > 1,
                    db = db,
                    allDrafts = draftPieces,
                    onUpdate = { next ->
                        val bd = AtelierLogic.calculateTailorPieceRate(next, db.settings.tailorPricing)
                        draftPieces[idx] = next.copy(spec = next.spec.copy(tailorPieceRate = bd.total))
                    },
                    onDelete = { draftPieces.removeAt(idx) },
                    onAddFabric = { showAddFabricDialog = true },
                    onAddWorkTag = { showAddTagDialog = true },
                    onUpdateSettings = onUpdateSettings,
                    onShowToast = onShowToast,
                    showTailorWages = showTailorWages
                )
            }
        }

        // Add Blank / Duplicate Buttons (Matches Screenshot 5)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { draftPieces.add(createInitialPiece(db)) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Blank Kandoora", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        val first = draftPieces.lastOrNull() ?: createInitialPiece(db)
                        draftPieces.add(first.copy(spec = first.spec.copy(id = AtelierLogic.uid("it"))))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Duplicate #${draftPieces.size}", fontSize = 12.sp, maxLines = 1)
                }
            }
        }

        // Payment Summary Card (Matches Screenshot 10 EXACTLY!)
        item {
            GlassCard {
                Text("Advance (${db.settings.currency})", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = advanceStr,
                    onValueChange = { advanceStr = it },
                    placeholder = { MonoText("0.00", fontSize = 16, color = Color(0xFF94A3B8)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentModes.SIMPLE.forEach { mode ->
                        val active = advanceMode == mode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) NavyObsidian else MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, if (active) NavyObsidian else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.clickable { advanceMode = mode }
                        ) {
                            Text(
                                mode,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                com.example.ui.components.DiscountControl(
                    discountType = if (discountType == "None") "None" else discountType,
                    discountValueStr = discountValueStr,
                    discountAmount = discountAmt,
                    currency = db.settings.currency,
                    onTypeChange = { next ->
                        discountType = next
                        loyaltyRedeemedPts = 0
                        if (next == "None") discountValueStr = "0"
                        else if (discountValueStr == "0") discountValueStr = ""
                    },
                    onValueChange = {
                        loyaltyRedeemedPts = 0
                        discountValueStr = it
                    },
                    testTagPrefix = "order_discount"
                )

                if (db.settings.loyaltyEnabled) {
                    val maxRedeemAed = AtelierLogic.loyaltyValueAed(maxRedeemPts, db.settings)
                    val unitValAed = AtelierLogic.loyaltyRedeemValue(db.settings)
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFAF3E0),
                        border = BorderStroke(1.dp, GoldDark.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    if (effectiveLoyaltyPts > 0) {
                                        "★ Redeemed $effectiveLoyaltyPts pts = -${AtelierLogic.formatMoney(loyaltyDiscountAed, db.settings.currency)}"
                                    } else {
                                        "★ ${clientLoyalty.availablePoints} pts = ${AtelierLogic.formatMoney(clientLoyalty.valueAed, db.settings.currency)}"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = NavyObsidian
                                )
                                Text(
                                    if (effectiveLoyaltyPts > 0) {
                                        "Balance ${clientLoyalty.availablePoints} pts · Earn +$estEarnedPts pts"
                                    } else {
                                        "1 pt = ${AtelierLogic.formatMoney(unitValAed, db.settings.currency)} · Earn +$estEarnedPts pts" +
                                            if (clientLoyalty.availablePoints > 0 && maxRedeemPts == 0) " · Min ${AtelierLogic.loyaltyMinRedeem(db.settings)} pts" else ""
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldDark
                                )
                            }
                            if (effectiveLoyaltyPts > 0) {
                                OutlinedButton(
                                    onClick = {
                                        loyaltyRedeemedPts = 0
                                        discountType = "None"
                                        discountValueStr = "0"
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.height(48.dp).testTag("order_loyalty_clear_button")
                                ) {
                                    Text("Clear", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            } else if (maxRedeemPts > 0) {
                                Button(
                                    onClick = {
                                        loyaltyRedeemedPts = maxRedeemPts
                                        discountType = "Fixed (AED)"
                                        discountValueStr = if (maxRedeemAed % 1.0 == 0.0) maxRedeemAed.toInt().toString() else maxRedeemAed.toString()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = GoldLight),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.height(48.dp).testTag("order_loyalty_redeem_button")
                                ) {
                                    Text("Redeem ${AtelierLogic.formatMoney(maxRedeemAed, db.settings.currency)}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal ($totalPieces pcs · incl. VAT)", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                    MonoText(AtelierLogic.formatMoney(subtotal, db.settings.currency), fontSize = 13)
                }
                if (discountAmt > 0.0) {
                    val discTag = AtelierLogic.formatDiscountTag(discTypeKey, discountVal)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "Discount${if (discTag.isNotEmpty()) " ($discTag)" else ""}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = EmeraldSuccess
                        )
                        MonoText(
                            "-${AtelierLogic.formatMoney(discountAmt, db.settings.currency)}",
                            fontSize = 13,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSuccess
                        )
                    }
                }
                Text(
                    "Net ${AtelierLogic.formatMoney(netExVat, db.settings.currency)} · 5% VAT ${AtelierLogic.formatMoney(vatAmount, db.settings.currency)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Total", style = MaterialTheme.typography.titleLarge)
                    MonoText(AtelierLogic.formatMoney(totalAmount, db.settings.currency), fontSize = 20, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Balance Due", style = MaterialTheme.typography.titleSmall, color = CrimsonError)
                    MonoText(AtelierLogic.formatMoney(balanceDue, db.settings.currency), fontSize = 14, color = CrimsonError)
                }
                if (showTailorWages) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tailor Total ($totalPieces pc)", style = MaterialTheme.typography.titleSmall, color = GoldDark)
                        MonoText(AtelierLogic.formatMoney(tailorTotalAll, db.settings.currency), fontSize = 14, color = GoldDark)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = { submitOrder(false) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Save Order", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { submitOrder(true) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Icon(Icons.Default.ContentCut, contentDescription = null, modifier = Modifier.size(18.dp), tint = GoldLight)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save & Print", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }

    if (showCopyDialog) {
        AlertDialog(
            onDismissRequest = { showCopyDialog = false },
            title = { Text("Copy Saved Measurements") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    existingCustomers.take(8).forEach { c ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable {
                                customerName = c.name
                                customerPhone = c.phone
                                c.lastOrder?.items?.firstOrNull()?.let { prev ->
                                    draftPieces[0] = draftPieces[0].copy(measurements = prev.measurements)
                                }
                                showCopyDialog = false
                                onShowToast("Copied ${c.name}'s sizes")
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(c.name, fontWeight = FontWeight.Bold)
                                Text("${c.phone} · ${c.ordersCount} order(s)", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCopyDialog = false }) { Text("Close") } }
        )
    }

    if (showAddFabricDialog) {
        AlertDialog(
            onDismissRequest = { showAddFabricDialog = false },
            title = { Text("Add Kandoora Fabric") },
            text = {
                OutlinedTextField(value = newFabricInput, onValueChange = { newFabricInput = it }, label = { Text("Fabric name") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newFabricInput.isNotBlank()) {
                        onAddFabric(newFabricInput)
                        val clean = newFabricInput.trim()
                        draftPieces[0] = draftPieces[0].copy(spec = draftPieces[0].spec.copy(fabric = clean))
                        newFabricInput = ""; showAddFabricDialog = false
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddFabricDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddTagDialog) {
        AlertDialog(
            onDismissRequest = { showAddTagDialog = false },
            title = { Text("Add Work Tag") },
            text = {
                OutlinedTextField(value = newTagInput, onValueChange = { newTagInput = it }, label = { Text("Work tag") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newTagInput.isNotBlank()) {
                        onAddWorkTag(newTagInput)
                        newTagInput = ""; showAddTagDialog = false
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddTagDialog = false }) { Text("Cancel") } }
        )
    }

    if (showClientScanner) {
        BarcodeScannerDialog(
            title = "Scan Client QR / Bill",
            hint = "Scan a customer pass or past invoice to auto-load name, phone & last measurements",
            onResult = { raw ->
                showClientScanner = false
                val kv = raw.split("|").mapNotNull { seg ->
                    val idx = seg.indexOf(':')
                    if (idx > 0) seg.substring(0, idx).trim().uppercase() to seg.substring(idx + 1).trim() else null
                }.toMap()
                val invNeedle = (kv["INV"] ?: raw.trim()).uppercase().removePrefix("#")
                val cKey = kv["CLIENT"].orEmpty()
                val pPhone = kv["TEL"].orEmpty()
                val pName = kv["NAME"].orEmpty()
                val digits = (pPhone.ifBlank { raw }).filter { it.isDigit() }
                val ordMatch = db.orders.find { o ->
                    o.invoiceNo.uppercase().removePrefix("#") == invNeedle ||
                        o.items.any { it.spec.barcode.equals(raw.trim(), ignoreCase = true) }
                }
                val cliMatch = (if (cKey.isNotBlank()) existingCustomers.find { it.key == cKey } else null)
                    ?: (if (ordMatch != null) existingCustomers.find { it.phone.filter { ch -> ch.isDigit() } == ordMatch.customerPhone.filter { ch -> ch.isDigit() } || it.name.equals(ordMatch.customerName, ignoreCase = true) } else null)
                    ?: (if (digits.length >= 6) existingCustomers.find { it.phone.filter { ch -> ch.isDigit() }.contains(digits) } else null)
                    ?: existingCustomers.find { it.name.contains(pName.ifBlank { raw.trim() }, ignoreCase = true) }
                if (cliMatch != null) {
                    customerName = cliMatch.name
                    customerPhone = cliMatch.phone
                    clientSearch = cliMatch.name
                    cliMatch.lastOrder?.items?.firstOrNull()?.let { prev ->
                        draftPieces[0] = draftPieces[0].copy(measurements = prev.measurements)
                    }
                    onShowToast("Loaded ${cliMatch.name} & last measurements!")
                } else {
                    clientSearch = raw.trim()
                    onShowToast("No saved client matched \"$raw\".")
                }
            },
            onDismiss = { showClientScanner = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BespokePieceCard(
    index: Int,
    piece: BespokeKandooraItemWithMeasurements,
    canDelete: Boolean,
    db: AtelierDatabase,
    allDrafts: List<BespokeKandooraItemWithMeasurements>,
    onUpdate: (BespokeKandooraItemWithMeasurements) -> Unit,
    onDelete: () -> Unit,
    onAddFabric: () -> Unit,
    onAddWorkTag: () -> Unit,
    onUpdateSettings: ((ShopSettings) -> ShopSettings) -> Unit,
    onShowToast: (String) -> Unit,
    showTailorWages: Boolean = true
) {
    val spec = piece.spec
    val meas = piece.measurements
    val isKuwaitiFlow = AtelierLogic.getStyleSkillCategory(spec.style) == "kuwaiti"
    val conv = AtelierLogic.computeCutConversion(spec.style, spec.measurementSystem, meas.length)
    val rateBd = AtelierLogic.calculateTailorPieceRate(piece, db.settings.tailorPricing)

    var showCollarEditor by remember { mutableStateOf(false) }
    var showPlacketEditor by remember { mutableStateOf(false) }
    var showSketchDialog by remember { mutableStateOf(false) }
    var showPocketSketchDialog by remember { mutableStateOf(false) }
    var showPocketGridDialog by remember { mutableStateOf(false) }

    val settings = db.settings
    val visibleCollarOptions = remember(settings.hiddenCollarModels, settings.customCollarModels) {
        val defs = AtelierConstants.COLLAR_MODELS.filterNot { settings.hiddenCollarModels.contains(it.value) }
        val custom = settings.customCollarModels.map { VisualModelOption(it, it, "", "custom") }
        (defs + custom).ifEmpty { AtelierConstants.COLLAR_MODELS.take(1) }
    }
    val visiblePlacketOptions = remember(settings.hiddenPlacketModels, settings.customPlacketModels) {
        val defs = AtelierConstants.PLACKET_MODELS.filterNot { settings.hiddenPlacketModels.contains(it.value) }
        val custom = settings.customPlacketModels.map { VisualModelOption(it, it, "", "custom") }
        (defs + custom).ifEmpty { AtelierConstants.PLACKET_MODELS.take(1) }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column {
            // Navy Obsidian Piece Header (Matches Screenshot 1 & 2)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NavyObsidian)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(BurnishedGold),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$index", color = NavyObsidian, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        "${spec.style} Kandoora",
                        style = MaterialTheme.typography.titleLarge.copy(color = Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NavySlate,
                        border = BorderStroke(1.dp, Color(0xFF334155))
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Remove,
                                contentDescription = "Decrease quantity",
                                tint = Color.White,
                                modifier = Modifier
                                    .clickable {
                                        if (spec.quantity > 1) onUpdate(piece.copy(spec = spec.copy(quantity = spec.quantity - 1)))
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .size(16.dp)
                            )
                            Text(
                                "${spec.quantity} PC",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Increase quantity",
                                tint = Color.White,
                                modifier = Modifier
                                    .clickable {
                                        onUpdate(piece.copy(spec = spec.copy(quantity = spec.quantity + 1)))
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .size(16.dp)
                            )
                        }
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remove piece", tint = Color(0xFFFCA5A5))
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Style Horizontal Pill Strip
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AtelierConstants.KANDOORA_STYLES.forEach { preset ->
                        val active = spec.style == preset.value
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) NavyObsidian else Color.White,
                            border = BorderStroke(1.dp, if (active) NavyObsidian else Color(0xFFDDE3EC)),
                            modifier = Modifier.clickable {
                                val isKwPreset = AtelierLogic.getStyleSkillCategory(preset.value) == "kuwaiti"
                                val allowPocket = AtelierLogic.supportsChestPocket(preset.value)
                                val allowTarboosha = AtelierLogic.supportsTarboosha(preset.value)
                                onUpdate(
                                    piece.copy(
                                        spec = spec.copy(
                                            style = preset.value,
                                            collarType = preset.defaultCollar,
                                            placketType = preset.defaultPlacket,
                                            sleeveCuffType = if (isKwPreset) preset.defaultCuff else "None (بدون كف)",
                                            handCuff = if (isKwPreset) spec.handCuff else false,
                                            tarbooshaType = if (allowTarboosha) preset.defaultTarboosha else "None (Clean Placket)",
                                            tarbooshaModelNumber = if (allowTarboosha) spec.tarbooshaModelNumber else "",
                                            tarbooshaNote = if (allowTarboosha) spec.tarbooshaNote else "",
                                            chestPocketModel = if (allowPocket) spec.chestPocketModel else "None (Clean Chest)",
                                            pocketSketchStrokes = if (allowPocket) spec.pocketSketchStrokes else emptyList(),
                                            pocketSketchNote = if (allowPocket) spec.pocketSketchNote else "",
                                            sketchGuide = preset.defaultGuide
                                        )
                                    )
                                )
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    preset.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) Color.White else NavyObsidian
                                )
                                Text(
                                    preset.labelAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) GoldLight else MutedSlate
                                )
                            }
                        }
                    }
                }

                // Finish Box (Matches Screenshot 2)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Finish", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF6F9FC),
                        border = BorderStroke(1.dp, Color(0xFFDDE3EC))
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val currentFinish = AtelierLogic.kotFinishCode(spec)
                                listOf("Sada (سادة)" to "Sada", "Bath (باث)" to "Bath").forEach { (valKey, label) ->
                                    val ar = valKey.substringAfter("(").substringBefore(")")
                                    val active = (label == "Bath" && currentFinish == "BATH") ||
                                        (label == "Sada" && currentFinish == "SADA")
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (active) NavyObsidian else Color.White,
                                        border = BorderStroke(1.dp, if (active) BurnishedGold else Color(0xFFDDE3EC)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clickable { onUpdate(piece.copy(spec = spec.copy(finishStyle = valKey))) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(label, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = if (active) Color.White else NavyObsidian)
                                            Text(ar, fontSize = 11.sp, color = if (active) GoldLight else MutedSlate)
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = Color(0xFFDDE3EC), thickness = 0.8.dp)
                            val allowTarboosha = AtelierLogic.supportsTarboosha(spec.style)
                            if (allowTarboosha) {
                                val activeTh = AtelierLogic.kotTarbooshaCode(spec)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Tarboosha · طربوشة", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MutedSlate)
                                    Text(
                                        AtelierLogic.buildKotBreadcrumb(spec),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldDark
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        Triple("TH SADA", "Tabooth", "TH SADA (Tarboosha Sada / Tabootha)"),
                                        Triple("TH SP", "Muthar", "TH SP (Tarboosha Mutarak)"),
                                        Triple("None", "No TH", "None (Clean Placket)")
                                    ).forEach { (lbl, sub, fullVal) ->
                                        val isAct = (lbl == "TH SADA" && activeTh == "TH SADA") ||
                                            (lbl == "TH SP" && activeTh == "TH SP") ||
                                            (lbl == "None" && activeTh.isEmpty())
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isAct) NavyObsidian else Color.White,
                                            border = BorderStroke(if (isAct) 1.5.dp else 1.dp, if (isAct) BurnishedGold else Color(0xFFDDE3EC)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    onUpdate(piece.copy(spec = spec.copy(tarbooshaType = fullVal)))
                                                }
                                                .testTag("kot_th_${lbl.lowercase().replace(" ", "_")}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isAct) Color.White else NavyObsidian, maxLines = 1)
                                                Text(sub, fontSize = 9.sp, color = if (isAct) GoldLight else MutedSlate, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                            val activeOpen = AtelierLogic.kotOpeningCode(spec)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Opening / Button · فتحة / أزرار (Default: Saada)", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MutedSlate)
                                if (!allowTarboosha) {
                                    Text(
                                        AtelierLogic.buildKotBreadcrumb(spec),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldDark
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    Triple("SADA", "Saada", "Saada Button (زر سادة)" to "Saada (سادة)"),
                                    Triple("PRESS", "Press", "Press Button (طقطق)" to "Hidden Snap (Tich)"),
                                    Triple("CHAIN", "Chain", "Zip / Chain (سحاب / تشين)" to "Tich + Hidden Zip")
                                ).forEach { (code, lbl, pairVals) ->
                                    val isAct = activeOpen == code
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isAct) NavyObsidian else Color.White,
                                        border = BorderStroke(if (isAct) 1.5.dp else 1.dp, if (isAct) BurnishedGold else Color(0xFFDDE3EC)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clickable {
                                                onUpdate(
                                                    piece.copy(
                                                        spec = spec.copy(
                                                            emiratiButtonType = pairVals.first,
                                                            placketType = pairVals.second
                                                        )
                                                    )
                                                )
                                            }
                                            .testTag("kot_open_${code.lowercase()}")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(lbl, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (isAct) GoldLight else NavyObsidian, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable {
                                onUpdate(piece.copy(spec = spec.copy(outStitch = !spec.outStitch)))
                            }) {
                                Checkbox(checked = spec.outStitch, onCheckedChange = { onUpdate(piece.copy(spec = spec.copy(outStitch = it))) })
                                Text(
                                    if (showTailorWages) "Out Stitch (+${db.settings.tailorPricing.outStitchExtra.toInt()})" else "Out Stitch",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ToggleBadgeChip("& Kuwaiti مع كويتي", spec.includeKuwaitiTag) {
                            onUpdate(piece.copy(spec = spec.copy(includeKuwaitiTag = !spec.includeKuwaitiTag)))
                        }
                        ToggleBadgeChip("Hand Kuwaiti هاند كويتي", spec.handKuwaiti) {
                            onUpdate(piece.copy(spec = spec.copy(handKuwaiti = !spec.handKuwaiti)))
                        }
                    }
                }

                // Size Type Row (Matches Screenshot 2)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Size Type · نوع المقاس", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    listOf("Arabic (عربي)" to "Arabic", "Kuwaiti (كويتي)" to "Kuwaiti").forEach { (valKey, label) ->
                        val active = spec.measurementSystem == valKey
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) NavyObsidian else Color.White,
                            border = BorderStroke(if (active) 2.dp else 1.dp, if (active) BurnishedGold else Color(0xFFDDE3EC)),
                            modifier = Modifier.clickable { onUpdate(piece.copy(spec = spec.copy(measurementSystem = valKey))) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (active) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(14.dp))
                                }
                                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) Color.White else NavyObsidian)
                            }
                        }
                    }
                }

                // 3-Column Measurements Grid (Matches Screenshot 2 EXACTLY!)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Inches · المقاسات", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    Text(
                        "Fill 58\"",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = GoldDark,
                        modifier = Modifier.clickable {
                            onUpdate(
                                piece.copy(
                                    measurements = meas.copy(
                                        length = "58", shoulder = "18.5", sleeve = "24.5", cuff = "5.5",
                                        armhole = "10", chest = "23", hip = "24", bottomFlare = "30",
                                        neck = "16.5", neckTotal = "17.5", seat = "25", bodyFull = "46"
                                    )
                                )
                            )
                        }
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

                AtelierConstants.PRIMARY_MEASUREMENTS.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { field ->
                            val curVal = getMeasurementField(meas, field.key)
                            val activeFrac = activeMeasurementFraction(curVal)
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFDDE3EC))
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "${field.label}${if (field.required) " *" else ""}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MutedSlate,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        if (activeFrac != null) {
                                            Text(
                                                AtelierLogic.formatFraction(curVal),
                                                fontSize = 10.sp,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = GoldDark,
                                                maxLines = 1
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                        }
                                        Text(field.ar, fontSize = 9.5.sp, color = GoldDark, maxLines = 1)
                                    }
                                    BasicTextField(
                                        value = curVal,
                                        onValueChange = { v -> onUpdate(piece.copy(measurements = setMeasurementField(meas, field.key, v))) },
                                        textStyle = TextStyle(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = NavyObsidian
                                        ),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("measure_input_${field.key}"),
                                        decorationBox = { inner ->
                                            if (curVal.isEmpty()) Text(field.placeholder, fontFamily = JetBrainsMonoFamily, fontSize = 17.sp, color = Color(0xFFCBD5E1))
                                            inner()
                                        }
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        listOf(
                                            "¼" to 0.25,
                                            "½" to 0.5,
                                            "¾" to 0.75
                                        ).forEach { (label, frac) ->
                                            val isSelected = activeFrac != null && kotlin.math.abs(activeFrac - frac) < 0.02
                                            Surface(
                                                onClick = {
                                                    val nextVal = applyMeasurementFraction(curVal, frac)
                                                    onUpdate(piece.copy(measurements = setMeasurementField(meas, field.key, nextVal)))
                                                },
                                                shape = RoundedCornerShape(7.dp),
                                                color = if (isSelected) NavyObsidian else Color(0xFFF1F5F9),
                                                border = BorderStroke(1.dp, if (isSelected) NavyObsidian else Color(0xFFCBD5E1)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .height(28.dp)
                                                    .testTag("measure_frac_${field.key}_${label}")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        label,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) GoldLight else NavyObsidian
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        repeat(2 - pair.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Visual Collar / Work Section (Matches Screenshot 3!)
                if (isKuwaitiFlow) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Kuwaiti Collar Model · موديل الياقة", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFDDE3EC)),
                            modifier = Modifier
                                .clickable { showCollarEditor = true }
                                .testTag("edit_collar_options_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit collar options", tint = GoldDark, modifier = Modifier.size(13.dp))
                                Text("Edit", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldDark)
                            }
                        }
                    }
                    VisualOptionRow(
                        options = visibleCollarOptions,
                        selectedValue = spec.collarType,
                        labelOverrides = settings.renamedCollarLabels
                    ) {
                        onUpdate(piece.copy(spec = spec.copy(collarType = it)))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Shape:", fontSize = 11.sp, color = MutedSlate)
                        AtelierConstants.COLLAR_SHAPES.forEach { shp ->
                            val active = spec.collarShape == shp
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (active) NavyObsidian else Color.White,
                                border = BorderStroke(1.dp, if (active) BurnishedGold else Color(0xFFDDE3EC)),
                                modifier = Modifier.clickable { onUpdate(piece.copy(spec = spec.copy(collarShape = shp))) }
                            ) {
                                Text(
                                    shp.substringBefore(" ("),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) Color.White else NavyObsidian,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Front Chain / Placket · الأزرار / سحاب", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFDDE3EC)),
                            modifier = Modifier
                                .clickable { showPlacketEditor = true }
                                .testTag("edit_placket_options_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit front chain and placket options", tint = GoldDark, modifier = Modifier.size(13.dp))
                                Text("Edit", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldDark)
                            }
                        }
                    }
                    PlacketVisualRow(
                        options = visiblePlacketOptions,
                        selectedValue = spec.placketType,
                        labelOverrides = settings.renamedPlacketLabels
                    ) {
                        onUpdate(piece.copy(spec = spec.copy(placketType = it)))
                    }

                    val allowChestPocket = AtelierLogic.supportsChestPocket(spec.style)
                    if (allowChestPocket) {
                        val selectedPocketOpt = AtelierConstants.chestPocketOptionForValue(spec.chestPocketModel)
                        val selectedPocketNo = AtelierConstants.chestPocketModelNumber(spec.chestPocketModel)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFFAF6EC),
                            border = BorderStroke(1.dp, Color(0xFFE7CFA0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFFE2D8C3), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(48.dp)) {
                                    PocketVectorDrawing.drawOnCompose(this, selectedPocketOpt.shape, darkBg = false)
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = NavyObsidian) {
                                        Text(
                                            "MODEL $selectedPocketNo",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = GoldLight,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        "CHEST POCKET · ${AtelierConstants.CHEST_POCKET_MODELS.size} MODELS",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    "Model $selectedPocketNo · ${selectedPocketOpt.label}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyObsidian,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (selectedPocketOpt.labelAr.isNotBlank()) {
                                    Text(
                                        selectedPocketOpt.labelAr,
                                        fontSize = 10.5.sp,
                                        color = MutedSlate,
                                        maxLines = 1
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { showPocketGridDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFFD9D1C0)),
                                modifier = Modifier.height(48.dp).testTag("open_pocket_grid_button")
                            ) {
                                Text("Grid", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                            }
                        }
                    }
                    }
                    if (allowChestPocket) {
                        ChestPocketVisualRow(
                            options = AtelierConstants.CHEST_POCKET_MODELS,
                            selectedValue = spec.chestPocketModel
                        ) {
                            onUpdate(piece.copy(spec = spec.copy(chestPocketModel = it)))
                        }
                    }

                    // Dedicated Extra Pocket Drawing (only for pocket styles) + Collar/Custom Sketch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (allowChestPocket) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (spec.pocketSketchStrokes.isNotEmpty()) BurnishedGold.copy(alpha = 0.10f) else Color.White,
                            border = BorderStroke(1.dp, if (spec.pocketSketchStrokes.isNotEmpty()) BurnishedGold else Color(0xFFDDE3EC)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showPocketSketchDialog = true }
                                .testTag("open_extra_pocket_sketch_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Brush, contentDescription = null, tint = GoldDark, modifier = Modifier.size(16.dp))
                                Column {
                                    Text(
                                        if (spec.pocketSketchStrokes.isNotEmpty()) "Edit Pocket Draw" else "+ Pocket Draw",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyObsidian,
                                        maxLines = 1
                                    )
                                    Text(
                                        if (spec.pocketSketchStrokes.isNotEmpty()) "${spec.pocketSketchStrokes.size} strokes · رسم" else "رسم جيب إضافي",
                                        fontSize = 9.5.sp,
                                        color = GoldDark,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (spec.sketchStrokes.isNotEmpty()) BurnishedGold.copy(alpha = 0.10f) else Color.White,
                            border = BorderStroke(1.dp, if (spec.sketchStrokes.isNotEmpty()) BurnishedGold else Color(0xFFDDE3EC)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showSketchDialog = true }
                                .testTag("open_pocket_sketch_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = GoldDark, modifier = Modifier.size(16.dp))
                                Column {
                                    Text(
                                        if (spec.sketchStrokes.isNotEmpty()) "Edit Collar Draw" else "+ Collar Draw",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyObsidian,
                                        maxLines = 1
                                    )
                                    Text(
                                        if (spec.sketchStrokes.isNotEmpty()) "${spec.sketchStrokes.size} strokes · رسم" else "رسم الياقة / عام",
                                        fontSize = 9.5.sp,
                                        color = GoldDark,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    if (allowChestPocket && spec.pocketSketchStrokes.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showPocketSketchDialog = true },
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Extra Pocket Drawing · رسم الجيب", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldDark)
                            KandooraSketchCanvas(
                                guide = "POCKET_ONLY",
                                strokes = spec.pocketSketchStrokes,
                                onGuideChange = {},
                                onStrokesChange = {},
                                readOnly = true,
                                canvasHeightDp = 120
                            )
                            if (spec.pocketSketchNote.isNotBlank()) {
                                Text("Pocket note: ${spec.pocketSketchNote}", fontSize = 11.sp, color = MutedSlate)
                            }
                        }
                    }
                    if (spec.sketchStrokes.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showSketchDialog = true },
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Collar / Custom Drawing · رسم الياقة", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldDark)
                            KandooraSketchCanvas(
                                guide = spec.sketchGuide,
                                strokes = spec.sketchStrokes,
                                onGuideChange = {},
                                onStrokesChange = {},
                                readOnly = true,
                                canvasHeightDp = 120
                            )
                            if (spec.drawingNotes.isNotBlank()) {
                                Text("Sketch note: ${spec.drawingNotes}", fontSize = 11.sp, color = MutedSlate)
                            }
                        }
                    }
                } else {
                    Text("Arabic Collar / Work · ثابت / مطرق", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                    EmiratiWorkVisualCards(
                        selectedWorks = spec.emiratiWorks,
                        onToggleWork = { work ->
                            val next = if (work.startsWith("Clean No Work")) {
                                emptyList()
                            } else if (spec.emiratiWorks.contains(work)) {
                                spec.emiratiWorks - work
                            } else {
                                spec.emiratiWorks.filterNot { it.startsWith("Clean No Work") } + work
                            }
                            onUpdate(piece.copy(spec = spec.copy(emiratiWorks = next)))
                        }
                    )

                    if (AtelierLogic.supportsTarboosha(spec.style)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Tarboosha Model No. · رقم موديل الطربوشة", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                            Surface(shape = RoundedCornerShape(8.dp), color = Color.White, border = BorderStroke(1.dp, Color(0xFFDDE3EC))) {
                                Text(
                                    spec.tarbooshaModelNumber.ifEmpty { "None / #" },
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("None", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10").forEach { n ->
                                val active = (n == "None" && spec.tarbooshaModelNumber.isEmpty()) || spec.tarbooshaModelNumber == n
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) NavyObsidian else Color.White,
                                    border = BorderStroke(1.dp, if (active) NavyObsidian else Color(0xFFDDE3EC)),
                                    modifier = Modifier.clickable {
                                        onUpdate(piece.copy(spec = spec.copy(tarbooshaModelNumber = if (n == "None") "" else n)))
                                    }
                                ) {
                                    Text(n, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) Color.White else NavyObsidian, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp))
                                }
                            }
                        }
                    }

                    Text("Button / Zip Type · طقطق / سادة / عروة / سحاب", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                    ButtonZipVisualGrid(spec.emiratiButtonType) {
                        onUpdate(piece.copy(spec = spec.copy(emiratiButtonType = it)))
                    }
                }

                // Mobile Pocket (Matches Screenshot 3 & 4)
                Text("Mobile Pocket · جيب جوال", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFDDE3EC))
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf(
                            "2 Side (جهتين)" to "2 Side",
                            "1 Side - Right (يمين)" to "Right",
                            "1 Side - Left (يسار)" to "Left",
                            "None (بدون)" to "None"
                        ).forEach { (valKey, label) ->
                            val active = spec.mobilePocket == valKey
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (active) NavyObsidian else Color.Transparent)
                                    .clickable { onUpdate(piece.copy(spec = spec.copy(mobilePocket = valKey))) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (active) Color.White else NavyObsidian, maxLines = 1)
                            }
                        }
                    }
                }

                if (!isKuwaitiFlow) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (spec.sketchStrokes.isNotEmpty()) BurnishedGold.copy(alpha = 0.08f) else Color.White,
                        border = BorderStroke(1.dp, if (spec.sketchStrokes.isNotEmpty()) BurnishedGold else Color(0xFFDDE3EC)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showSketchDialog = true }
                            .testTag("open_pocket_sketch_button")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Brush, contentDescription = null, tint = GoldDark, modifier = Modifier.size(16.dp))
                                    Text(
                                        if (spec.sketchStrokes.isNotEmpty()) "Edit Front / Collar Sketch · تعديل الرسم" else "Draw Front / Collar Sketch · رسم الموديل",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyObsidian
                                    )
                                }
                                Text(
                                    if (spec.sketchStrokes.isNotEmpty()) "${spec.sketchStrokes.size} strokes" else "+ Draw",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldDark
                                )
                            }
                            if (spec.sketchStrokes.isNotEmpty()) {
                                KandooraSketchCanvas(
                                    guide = spec.sketchGuide,
                                    strokes = spec.sketchStrokes,
                                    onGuideChange = {},
                                    onStrokesChange = {},
                                    readOnly = true,
                                    canvasHeightDp = 120
                                )
                                if (spec.drawingNotes.isNotBlank()) {
                                    Text(
                                        "Sketch note: ${spec.drawingNotes}",
                                        fontSize = 11.sp,
                                        color = MutedSlate
                                    )
                                }
                            }
                        }
                    }
                }

                // Fabric Section (Matches Screenshot 4)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Fabric", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                    Text("+ Add", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GoldDark, modifier = Modifier.clickable { onAddFabric() })
                }
                AtelierDropdown(
                    value = spec.fabric,
                    options = db.fabricOptions,
                    onSelect = { picked ->
                        val newRoll = AtelierLogic.findMatchingFabricProduct(db.products, picked)
                        val firstVar = newRoll?.variants?.firstOrNull()
                        val autoRate = AtelierLogic.resolveFabricRate(picked, db.products, settings, variant = firstVar, product = newRoll)
                        val autoPerPc = AtelierLogic.resolveFabricPerPieceMeters(picked, piece.measurements.length, db.products, settings, variant = firstVar, product = newRoll)
                        onUpdate(
                            piece.copy(
                                spec = spec.copy(
                                    fabric = picked,
                                    price = autoRate ?: spec.price,
                                    fabricMeters = AtelierLogic.formatMeters(autoPerPc).replace(" ", ""),
                                    fabricColorNumber = firstVar?.number ?: spec.fabricColorNumber,
                                    fabricColorName = firstVar?.colorName?.takeIf { it.isNotBlank() } ?: spec.fabricColorName,
                                    fabricColorHex = firstVar?.colorHex?.takeIf { it.isNotBlank() } ?: spec.fabricColorHex,
                                    deductedVariantId = firstVar?.id.orEmpty(),
                                    deductedVariantNumber = firstVar?.number.orEmpty()
                                )
                            )
                        )
                    }
                )
                val matchedRoll = AtelierLogic.findMatchingFabricProduct(db.products, spec.fabric)
                val isCustFab = AtelierLogic.isCustomerProvidedFabric(spec)
                val stdM = if (settings.fabricMetersStandard > 0.0) settings.fabricMetersStandard else 3.5
                val u48M = if (settings.fabricMetersUnder48 > 0.0) settings.fabricMetersUnder48 else 3.0
                val rollHasVariants = matchedRoll != null && matchedRoll.variants.isNotEmpty()
                val activeVariant = if (matchedRoll != null && rollHasVariants) {
                    AtelierLogic.findMatchingVariant(
                        product = matchedRoll,
                        variantId = spec.deductedVariantId,
                        colorNumber = spec.fabricColorNumber,
                        colorName = spec.fabricColorName
                    ) ?: matchedRoll.variants.firstOrNull()
                } else null
                val resolvedPerPc = AtelierLogic.resolveFabricPerPieceMeters(
                    fabricName = spec.fabric,
                    lengthStr = piece.measurements.length,
                    products = db.products,
                    settings = settings,
                    variant = activeVariant,
                    product = matchedRoll
                )
                val resolvedRate = AtelierLogic.resolveFabricRate(
                    fabricName = spec.fabric,
                    products = db.products,
                    settings = settings,
                    variant = activeVariant,
                    product = matchedRoll
                )
                val needMeters = if (isCustFab) 0.0 else AtelierLogic.roundMeters(resolvedPerPc * spec.quantity.coerceAtLeast(1))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AtelierDropdown(spec.fabricSource, listOf("Shop Fabric", "Customer Provided"), { onUpdate(piece.copy(spec = spec.copy(fabricSource = it))) }, modifier = Modifier.weight(1.3f))
                    val autoMetersLabel = AtelierLogic.formatMeters(resolvedPerPc).replace(" ", "")
                    OutlinedTextField(
                        value = autoMetersLabel,
                        onValueChange = { onUpdate(piece.copy(spec = spec.copy(fabricMeters = it))) },
                        label = { Text("Per Pc", fontSize = 10.sp) },
                        readOnly = true,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (resolvedRate != null && resolvedRate > 0.0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Fabric Preset Rate${if (activeVariant != null) " (#${activeVariant.number})" else ""}:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MutedSlate
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DirhamAmountText(
                                amount = resolvedRate,
                                currency = db.settings.currency,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = GoldDark
                            )
                            if (kotlin.math.abs(spec.price - resolvedRate) > 0.01) {
                                Surface(
                                    onClick = { onUpdate(piece.copy(spec = spec.copy(price = resolvedRate))) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = BurnishedGold.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, BurnishedGold)
                                ) {
                                    Text(
                                        "Apply",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldDark,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                if (!isCustFab && matchedRoll != null) {
                    val availMeters = activeVariant?.stockMeters ?: matchedRoll.stockMeters
                    val totalMeters = AtelierLogic.totalFabricMeters(matchedRoll)
                    val leftM = AtelierLogic.roundMeters(availMeters - needMeters)
                    val enough = availMeters + 1e-6 >= needMeters
                    val stdPcs = AtelierLogic.stitchablePieces(availMeters, resolvedPerPc)
                    val u48Pcs = AtelierLogic.stitchablePieces(availMeters, u48M)
                    val leftStdPcs = AtelierLogic.stitchablePieces(leftM.coerceAtLeast(0.0), resolvedPerPc)
                    val totalPcs = AtelierLogic.stitchablePiecesForProduct(matchedRoll, stdM)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (enough) Color(0xFFECFDF5) else Color(0xFFFEF2F2),
                        border = BorderStroke(1.dp, if (enough) EmeraldSuccess.copy(alpha = 0.45f) else CrimsonError.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                if (activeVariant != null) {
                                    "Color #${activeVariant.number}${if (activeVariant.colorName.isNotBlank()) " ${activeVariant.colorName}" else ""}${if (activeVariant.widthLabel.isNotBlank()) " (${activeVariant.widthLabel})" else ""}: ${AtelierLogic.formatMeters(availMeters)} · ~$stdPcs pcs (${AtelierLogic.formatMeters(resolvedPerPc)}) / ~$u48Pcs (<48\")"
                                } else {
                                    "Cloth Stock: ${AtelierLogic.formatMeters(availMeters)} · ~$stdPcs pcs (${AtelierLogic.formatMeters(resolvedPerPc)}) / ~$u48Pcs pcs (<48\", ${AtelierLogic.formatMeters(u48M)})"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (enough) EmeraldSuccess else CrimsonError
                            )
                            Text(
                                if (enough) {
                                    "This order deducts ${AtelierLogic.formatMeters(needMeters)} (${spec.quantity}×) → Left: ${AtelierLogic.formatMeters(leftM)} (~$leftStdPcs pcs)" +
                                        (if (rollHasVariants) " · Roll Total: ${AtelierLogic.formatMeters(totalMeters)} (~$totalPcs pcs)" else "")
                                } else {
                                    "Low cloth! Needs ${AtelierLogic.formatMeters(needMeters)} (${spec.quantity}×), only ${AtelierLogic.formatMeters(availMeters)} in stock."
                                },
                                fontSize = 10.5.sp,
                                color = if (enough) Color(0xFF065F46) else CrimsonError
                            )
                            if (rollHasVariants) {
                                Text(
                                    "Select Cloth Variant (Color No. · Meters · Rate):",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyObsidian,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    matchedRoll.variants.forEach { vr ->
                                        val isSel = activeVariant?.id == vr.id
                                        val dotCol = runCatching { Color(android.graphics.Color.parseColor(vr.colorHex)) }.getOrDefault(Color.White)
                                        val vPerPc = AtelierLogic.resolveFabricPerPieceMeters(spec.fabric, piece.measurements.length, db.products, settings, variant = vr, product = matchedRoll)
                                        val vPcs = AtelierLogic.stitchablePieces(vr.stockMeters, vPerPc)
                                        val vRate = AtelierLogic.resolveFabricRate(spec.fabric, db.products, settings, variant = vr, product = matchedRoll)
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSel) NavyObsidian else Color.White,
                                            border = BorderStroke(1.2.dp, if (isSel) NavyObsidian else Color(0xFFCBD5E1)),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    onUpdate(
                                                        piece.copy(
                                                            spec = spec.copy(
                                                                fabricColorNumber = vr.number,
                                                                fabricColorName = vr.colorName.ifBlank { spec.fabricColorName },
                                                                fabricColorHex = vr.colorHex.ifBlank { spec.fabricColorHex },
                                                                deductedVariantId = vr.id,
                                                                deductedVariantNumber = vr.number,
                                                                fabricMeters = AtelierLogic.formatMeters(vPerPc).replace(" ", ""),
                                                                price = vRate ?: spec.price
                                                            )
                                                        )
                                                    )
                                                }
                                                .testTag("fabric_variant_chip_${vr.number}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                FabricVariantIcon(
                                                    imageBase64 = vr.imageBase64,
                                                    colorHex = vr.colorHex,
                                                    contentDescription = "Fabric color #${vr.number} ${vr.colorName}",
                                                    shape = RoundedCornerShape(7.dp),
                                                    borderColor = if (isSel) GoldLight else if (vr.imageBase64.isNotBlank()) BurnishedGold else Color(0xFF64748B),
                                                    borderWidth = 1.dp,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                                Column {
                                                    Text(
                                                        "#${vr.number}${if (vr.colorName.isNotBlank()) " ${vr.colorName.substringAfterLast(" ")}" else ""} · ${AtelierLogic.formatMeters(vr.stockMeters)} (${vPcs}p)",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSel) Color.White else NavyObsidian
                                                    )
                                                    if (vRate != null && vRate > 0.0) {
                                                        DirhamAmountText(
                                                            amount = vRate,
                                                            currency = db.settings.currency,
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isSel) GoldLight else GoldDark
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
                } else if (!isCustFab) {
                    Text(
                        "Uses ${AtelierLogic.formatMeters(needMeters)} (${if (AtelierLogic.isUnder48Length(piece.measurements.length)) "<48\"" else "48+\""} · ${spec.quantity}×). Add a \"Cloth Roll (m)\" item in Stock linked to \"${spec.fabric}\" to track live meters.",
                        fontSize = 10.5.sp,
                        color = MutedSlate
                    )
                }

                if (!rollHasVariants || isCustFab) {
                    // Manual color swatch & number fallback when no cloth roll variants are linked
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Color · ${spec.fabricColorName}", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                        MonoText("No. #${spec.fabricColorNumber}", fontSize = 11, color = MutedSlate)
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AtelierConstants.FABRIC_SWATCHES.forEach { sw ->
                            val active = spec.fabricColorName == sw.name
                            val col = runCatching { Color(android.graphics.Color.parseColor(sw.hex)) }.getOrDefault(Color.White)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) NavyObsidian else Color.White,
                                border = BorderStroke(1.dp, if (active) NavyObsidian else Color(0xFFDDE3EC)),
                                modifier = Modifier.clickable { onUpdate(piece.copy(spec = spec.copy(fabricColorName = sw.name, fabricColorHex = sw.hex))) }
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(col).border(1.dp, Color(0xFF94A3B8), CircleShape))
                                    Text(sw.name.substringAfterLast(" "), fontSize = 11.sp, fontWeight = FontWeight.Medium, color = if (active) Color.White else NavyObsidian)
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AtelierConstants.COLOR_NUMBER_PRESETS.forEach { num ->
                            val active = spec.fabricColorNumber == num
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) NavyObsidian else Color.White,
                                border = BorderStroke(1.dp, if (active) NavyObsidian else Color(0xFFDDE3EC)),
                                modifier = Modifier.clickable {
                                    val matchingVar = matchedRoll?.variants?.let { AtelierLogic.findMatchingVariant(matchedRoll, num) }
                                    onUpdate(
                                        piece.copy(
                                            spec = spec.copy(
                                                fabricColorNumber = num,
                                                fabricColorName = matchingVar?.colorName?.takeIf { it.isNotBlank() } ?: spec.fabricColorName,
                                                fabricColorHex = matchingVar?.colorHex?.takeIf { it.isNotBlank() } ?: spec.fabricColorHex,
                                                deductedVariantId = matchingVar?.id.orEmpty(),
                                                deductedVariantNumber = matchingVar?.number.orEmpty()
                                            )
                                        )
                                    )
                                }
                            ) {
                                Text(num, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) Color.White else NavyObsidian, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                }

                // Amount & Pieces + Qty quick buttons (Matches Screenshot 4)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = if (spec.price == 0.0) "" else spec.price.toInt().toString(),
                        onValueChange = { onUpdate(piece.copy(spec = spec.copy(price = it.toDoubleOrNull() ?: 0.0))) },
                        label = { Text("Amount (${db.settings.currency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = spec.quantity.toString(),
                        onValueChange = { onUpdate(piece.copy(spec = spec.copy(quantity = (it.toIntOrNull() ?: 1).coerceAtLeast(1)))) },
                        label = { Text("Pieces") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Qty:", fontSize = 11.sp, color = MutedSlate)
                    listOf(1, 2, 3, 4, 5, 6, 8, 10).forEach { q ->
                        val active = spec.quantity == q
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) NavyObsidian else Color.White,
                            border = BorderStroke(1.dp, if (active) NavyObsidian else Color(0xFFDDE3EC)),
                            modifier = Modifier.clickable { onUpdate(piece.copy(spec = spec.copy(quantity = q))) }
                        ) {
                            Text("$q", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (active) Color.White else NavyObsidian, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                        }
                    }
                }

                // Tailor Row + Auto Button + Rate Summary (Matches Screenshot 4)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    AtelierDropdown(
                        value = spec.assignedTailor.ifBlank { "Select Tailor" },
                        options = db.tailors.filter { it.active }.map { it.name },
                        onSelect = { onUpdate(piece.copy(spec = spec.copy(assignedTailor = it))) },
                        modifier = Modifier.weight(1.4f)
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NavyObsidian,
                        modifier = Modifier.height(48.dp).clickable {
                            val fair = AtelierLogic.pickNextFairTailor(
                                orders = db.orders,
                                tailors = db.tailors,
                                style = spec.style,
                                extraItems = allDrafts.filterNot { it.spec.id == spec.id },
                                lengthStr = meas.length
                            )
                            if (fair != null) {
                                onUpdate(piece.copy(spec = spec.copy(assignedTailor = fair.name)))
                                onShowToast("Auto-assigned ${fair.name}")
                            }
                        }
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text("Auto", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                    AtelierDropdown(
                        value = spec.fit.substringBefore(" "),
                        options = AtelierConstants.FIT_PROFILES,
                        onSelect = { onUpdate(piece.copy(spec = spec.copy(fit = it))) },
                        modifier = Modifier.weight(0.9f)
                    )
                }
                if (showTailorWages) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFFF6F4EE)).padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(rateBd.parts.joinToString(" · "), fontSize = 11.sp, color = MutedSlate)
                        MonoText("Tailor Total: ${AtelierLogic.formatCompactMoney(rateBd.total * spec.quantity, db.settings.currency)}", fontSize = 11, color = GoldDark)
                    }
                }

                // Live under-48" fair monthly split indicator
                if (AtelierLogic.isUnder48Length(meas.length)) {
                    val splitPreview = AtelierLogic.previewUnder48Split(piece, db.orders, db.tailors)
                    if (splitPreview.isNotEmpty() && spec.quantity > 1 && splitPreview.size > 1) {
                        val summary = splitPreview.entries.joinToString(" · ") { (t, q) ->
                            "${t.substringBefore(" (")} ×$q"
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldSuccess.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Under 48\" Fair Monthly Split (${spec.quantity} pcs): $summary",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EmeraldSuccess,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    } else if (splitPreview.isNotEmpty()) {
                        val nextT = splitPreview.keys.first().substringBefore(" (")
                        Text(
                            text = "Under 48\" Monthly Balance: next equal tailor → $nextT",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = GoldDark
                        )
                    }
                }

                // Cuff ONLY for Kuwaiti styles (never Arabic)
                if (isKuwaitiFlow) {
                    AtelierDropdown(
                        spec.sleeveCuffType,
                        AtelierConstants.SLEEVE_CUFF_TYPES,
                        { onUpdate(piece.copy(spec = spec.copy(sleeveCuffType = it))) },
                        prefix = "Cuff: "
                    )
                }

                // Single clean Notes field
                OutlinedTextField(
                    value = spec.notes,
                    onValueChange = { onUpdate(piece.copy(spec = spec.copy(notes = it))) },
                    label = { Text("Notes") },
                    placeholder = { Text("Add tailoring notes (optional)...") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showCollarEditor) {
        OptionEditorDialog(
            title = "Edit Kuwaiti Collar Models",
            subtitle = "Keep needed models, uncheck unwanted ones, rename, or add new",
            addPlaceholder = "New collar model name...",
            defaults = AtelierConstants.COLLAR_MODELS,
            hiddenValues = settings.hiddenCollarModels,
            customValues = settings.customCollarModels,
            renamedLabels = settings.renamedCollarLabels,
            onToggleHidden = { value ->
                onUpdateSettings { prev ->
                    val next = if (prev.hiddenCollarModels.contains(value)) {
                        prev.hiddenCollarModels - value
                    } else {
                        prev.hiddenCollarModels + value
                    }
                    prev.copy(hiddenCollarModels = next)
                }
            },
            onRename = { value, newLabel ->
                onUpdateSettings { prev ->
                    prev.copy(renamedCollarLabels = prev.renamedCollarLabels + (value to newLabel))
                }
            },
            onAddCustom = { label ->
                onUpdateSettings { prev ->
                    if (prev.customCollarModels.contains(label)) prev
                    else prev.copy(customCollarModels = prev.customCollarModels + label)
                }
                onUpdate(piece.copy(spec = spec.copy(collarType = label)))
                onShowToast("Added collar: $label")
            },
            onDeleteCustom = { label ->
                onUpdateSettings { prev ->
                    prev.copy(customCollarModels = prev.customCollarModels - label)
                }
            },
            onResetDefaults = {
                onUpdateSettings { prev ->
                    prev.copy(
                        hiddenCollarModels = emptyList(),
                        renamedCollarLabels = emptyMap()
                    )
                }
                onShowToast("All default collar models restored")
            },
            onDismiss = { showCollarEditor = false }
        )
    }

    if (showPlacketEditor) {
        OptionEditorDialog(
            title = "Edit Front Chain / Placket",
            subtitle = "Keep needed options, uncheck unwanted ones, rename, or add new",
            addPlaceholder = "New chain / button / placket option...",
            defaults = AtelierConstants.PLACKET_MODELS,
            hiddenValues = settings.hiddenPlacketModels,
            customValues = settings.customPlacketModels,
            renamedLabels = settings.renamedPlacketLabels,
            onToggleHidden = { value ->
                onUpdateSettings { prev ->
                    val next = if (prev.hiddenPlacketModels.contains(value)) {
                        prev.hiddenPlacketModels - value
                    } else {
                        prev.hiddenPlacketModels + value
                    }
                    prev.copy(hiddenPlacketModels = next)
                }
            },
            onRename = { value, newLabel ->
                onUpdateSettings { prev ->
                    prev.copy(renamedPlacketLabels = prev.renamedPlacketLabels + (value to newLabel))
                }
            },
            onAddCustom = { label ->
                onUpdateSettings { prev ->
                    if (prev.customPlacketModels.contains(label)) prev
                    else prev.copy(customPlacketModels = prev.customPlacketModels + label)
                }
                onUpdate(piece.copy(spec = spec.copy(placketType = label)))
                onShowToast("Added front option: $label")
            },
            onDeleteCustom = { label ->
                onUpdateSettings { prev ->
                    prev.copy(customPlacketModels = prev.customPlacketModels - label)
                }
            },
            onResetDefaults = {
                onUpdateSettings { prev ->
                    prev.copy(
                        hiddenPlacketModels = emptyList(),
                        renamedPlacketLabels = emptyMap()
                    )
                }
                onShowToast("All default front options restored")
            },
            onDismiss = { showPlacketEditor = false }
        )
    }

    if (showSketchDialog) {
        val defaultGuide = if (spec.sketchStrokes.isEmpty()) {
            if (isKuwaitiFlow) "SAUDI_COLLAR" else "EMIRATI_FRONT"
        } else spec.sketchGuide
        SketchPadDialog(
            title = if (isKuwaitiFlow) "Collar / Custom Sketch" else "Custom Kandoora Sketch",
            initialGuide = defaultGuide,
            initialStrokes = spec.sketchStrokes,
            initialNotes = spec.drawingNotes,
            onSave = { guide, strokes, dNotes ->
                onUpdate(
                    piece.copy(
                        spec = spec.copy(
                            sketchGuide = guide,
                            sketchStrokes = strokes,
                            drawingNotes = dNotes
                        )
                    )
                )
                showSketchDialog = false
                if (strokes.isNotEmpty()) onShowToast("Sketch saved to Piece #$index")
            },
            onDismiss = { showSketchDialog = false }
        )
    }

    if (showPocketSketchDialog) {
        SketchPadDialog(
            title = "Extra Pocket Drawing · رسم جيب إضافي",
            initialGuide = "POCKET_ONLY",
            initialStrokes = spec.pocketSketchStrokes,
            initialNotes = spec.pocketSketchNote,
            onSave = { _, strokes, pNotes ->
                onUpdate(
                    piece.copy(
                        spec = spec.copy(
                            pocketSketchStrokes = strokes,
                            pocketSketchNote = pNotes
                        )
                    )
                )
                showPocketSketchDialog = false
                if (strokes.isNotEmpty()) onShowToast("Extra pocket drawing saved to Piece #$index")
            },
            onDismiss = { showPocketSketchDialog = false }
        )
    }

    if (showPocketGridDialog) {
        AlertDialog(
            onDismissRequest = { showPocketGridDialog = false },
            title = {
                Text(
                    "Chest Pocket · ${AtelierConstants.CHEST_POCKET_MODELS.size} Models",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = NavyObsidian
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AtelierConstants.CHEST_POCKET_MODELS.chunked(3).forEachIndexed { rowIdx, rowOpts ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowOpts.forEachIndexed { colIdx, opt ->
                                val modelNo = rowIdx * 3 + colIdx + 1
                                val selected = spec.chestPocketModel == opt.value
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) NavyObsidian else Color(0xFFFAF8F3),
                                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) BurnishedGold else Color(0xFFDDE3EC)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            onUpdate(piece.copy(spec = spec.copy(chestPocketModel = opt.value)))
                                            showPocketGridDialog = false
                                        }
                                        .testTag("pocket_grid_model_$modelNo")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = if (selected) BurnishedGold else NavyObsidian
                                        ) {
                                            Text(
                                                "M$modelNo",
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (selected) NavyObsidian else GoldLight,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                        Canvas(modifier = Modifier.size(48.dp)) {
                                            PocketVectorDrawing.drawOnCompose(this, opt.shape, darkBg = selected)
                                        }
                                        Text(
                                            opt.label,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Color.White else NavyObsidian,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowOpts.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPocketGridDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun GlassCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) { content() }
    }
}

@Composable
private fun HeaderPillButton(text: String, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            icon()
            Text(text, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
        }
    }
}

@Composable
private fun ToggleBadgeChip(label: String, checked: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (checked) NavyObsidian else Color.White,
        border = BorderStroke(1.dp, if (checked) BurnishedGold else Color(0xFFDDE3EC)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(
                modifier = Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).border(1.dp, if (checked) BurnishedGold else Color(0xFF94A3B8), RoundedCornerShape(4.dp)).background(if (checked) BurnishedGold else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                if (checked) Icon(Icons.Default.Check, contentDescription = null, tint = NavyObsidian, modifier = Modifier.size(10.dp))
            }
            Text(label, fontSize = 11.sp, color = if (checked) Color.White else NavyObsidian, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun PillSelect(label: String, ar: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) NavyObsidian else Color.White,
        border = BorderStroke(1.dp, if (active) BurnishedGold else Color(0xFFDDE3EC)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (active) Color.White else NavyObsidian)
            if (ar.isNotEmpty()) Text(ar, fontSize = 10.sp, color = if (active) GoldLight else MutedSlate)
        }
    }
}

@Composable
private fun AccordionChip(label: String, expanded: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFDDE3EC)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(15.dp))
            Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
        }
    }
}

private fun getMeasurementField(m: KandooraMeasurements, key: String): String = when (key) {
    "length" -> m.length; "shoulder" -> m.shoulder; "chest" -> m.chest
    "waist" -> m.waist; "hip" -> m.hip; "bottomFlare" -> m.bottomFlare
    "sleeve" -> m.sleeve; "armhole" -> m.armhole; "elbow" -> m.elbow
    "cuff" -> m.cuff; "neck" -> m.neck; "neckTotal" -> m.neckTotal; "placketLength" -> m.placketLength
    "seat" -> m.seat; "bodyFull" -> m.bodyFull
    else -> ""
}

private fun setMeasurementField(m: KandooraMeasurements, key: String, v: String): KandooraMeasurements = when (key) {
    "length" -> m.copy(length = v); "shoulder" -> m.copy(shoulder = v); "chest" -> m.copy(chest = v)
    "waist" -> m.copy(waist = v); "hip" -> m.copy(hip = v); "bottomFlare" -> m.copy(bottomFlare = v)
    "sleeve" -> m.copy(sleeve = v); "armhole" -> m.copy(armhole = v); "elbow" -> m.copy(elbow = v)
    "cuff" -> m.copy(cuff = v); "neck" -> m.copy(neck = v); "neckTotal" -> m.copy(neckTotal = v); "placketLength" -> m.copy(placketLength = v)
    "seat" -> m.copy(seat = v); "bodyFull" -> m.copy(bodyFull = v)
    else -> m
}

private fun activeMeasurementFraction(raw: String): Double? {
    val d = raw.trim().toDoubleOrNull() ?: return null
    val frac = d - kotlin.math.floor(d)
    return when {
        kotlin.math.abs(frac - 0.25) < 0.02 -> 0.25
        kotlin.math.abs(frac - 0.50) < 0.02 -> 0.5
        kotlin.math.abs(frac - 0.75) < 0.02 -> 0.75
        else -> null
    }
}

private fun applyMeasurementFraction(current: String, frac: Double): String {
    val trimmed = current.trim()
    val parsed = trimmed.toDoubleOrNull()
    val base = if (parsed != null && parsed >= 0.0) kotlin.math.floor(parsed).toInt() else 0
    val curFrac = if (parsed != null) parsed - kotlin.math.floor(parsed) else -1.0
    if (kotlin.math.abs(curFrac - frac) < 0.02) {
        return if (parsed != null) base.toString() else ""
    }
    val next = base + frac
    return if (next % 1.0 == 0.0) next.toInt().toString() else next.toString()
}

private fun createInitialPiece(db: AtelierDatabase): BespokeKandooraItemWithMeasurements {
    val fair = AtelierLogic.pickNextFairTailor(db.orders, db.tailors, "Emirati (UAE)")
    return BespokeKandooraItemWithMeasurements(
        spec = BespokeKandooraItem(
            id = AtelierLogic.uid("it"),
            finishStyle = "Sada (سادة)",
            placketType = "Saada (سادة)",
            emiratiButtonType = "Saada Button (زر سادة)",
            mobilePocket = "None (بدون)",
            sleeveCuffType = "None (بدون كف)",
            tarbooshaType = "None (Clean Placket)",
            chestPocketModel = "None (Clean Chest)",
            stitchingType = "None",
            fabricColorName = "None",
            fabricColorHex = "#FFFFFF",
            fabricColorNumber = "",
            assignedTailor = fair?.name ?: "",
            tailorPieceRate = 22.0
        ),
        measurements = KandooraMeasurements()
    )
}

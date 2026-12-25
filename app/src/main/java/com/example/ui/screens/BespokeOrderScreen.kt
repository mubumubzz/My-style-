package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.OrderStatuses
import com.example.data.PaymentModes
import com.example.data.defaultDeliveryDateStr
import com.example.data.nowIso
import com.example.ui.components.AtelierDropdown
import com.example.ui.components.ButtonZipVisualGrid
import com.example.ui.components.EmiratiWorkVisualCards
import com.example.ui.components.KandooraSketchCanvas
import com.example.ui.components.MonoText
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
    onShowToast: (String) -> Unit
) {
    var clientSearch by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var selectedStaff by remember { mutableStateOf(activeStaffName) }
    var deliveryDate by remember { mutableStateOf(defaultDeliveryDateStr(5)) }
    var isUrgent by remember { mutableStateOf(false) }
    var discountType by remember { mutableStateOf("None") }
    var discountValueStr by remember { mutableStateOf("0") }
    var advanceStr by remember { mutableStateOf("") }
    var advanceMode by remember { mutableStateOf(PaymentModes.CASH) }

    val draftPieces = remember { mutableStateListOf(createInitialPiece(db)) }
    var showCopyDialog by remember { mutableStateOf(false) }
    var showAddFabricDialog by remember { mutableStateOf(false) }
    var newFabricInput by remember { mutableStateOf("") }
    var showAddTagDialog by remember { mutableStateOf(false) }
    var newTagInput by remember { mutableStateOf("") }

    val existingCustomers = remember(db.orders) { AtelierLogic.aggregateCustomers(db.orders) }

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
                                sketchStrokes = emptyList()
                            )
                        )
                    )
                }
            }
            onPrefillConsumed()
        }
    }

    val totalPieces = draftPieces.sumOf { it.spec.quantity.coerceAtLeast(1) }
    val subtotal = draftPieces.sumOf { it.spec.price * it.spec.quantity.coerceAtLeast(1) }
    val discTypeKey = when (discountType) {
        "Percent (%)" -> "percent"
        "Fixed (AED)" -> "fixed"
        else -> ""
    }
    val discountVal = discountValueStr.toDoubleOrNull() ?: 0.0
    val discountAmt = AtelierLogic.computeDiscount(subtotal, discTypeKey, discountVal)
    val totalAmount = (subtotal - discountAmt).coerceAtLeast(0.0)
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
        deliveryDate = defaultDeliveryDateStr(5)
        isUrgent = false
        discountType = "None"
        discountValueStr = "0"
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
        val finalized = draftPieces.map { item ->
            val fair = item.spec.assignedTailor.ifBlank {
                AtelierLogic.pickNextFairTailor(db.orders, db.tailors, item.spec.style)?.name ?: ""
            }
            val bd = AtelierLogic.calculateTailorPieceRate(item, db.settings.tailorPricing)
            item.copy(spec = item.spec.copy(assignedTailor = fair, tailorPieceRate = bd.total))
        }
        val order = BespokeOrder(
            id = AtelierLogic.uid("ord"),
            invoiceNo = "K-${db.settings.nextOrderNumber}",
            customerName = customerName.trim(),
            customerPhone = customerPhone.trim(),
            staffName = selectedStaff,
            createdAtIso = nowIso(),
            deliveryDate = deliveryDate.ifBlank { defaultDeliveryDateStr(5) },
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
            isUrgent = isUrgent
        )
        onSaveOrder(order, openPrint)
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
                        "New Order",
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    MonoText(
                        "#K-${db.settings.nextOrderNumber}",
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
                    placeholder = { Text("Find returning client (name, mobile, or #K-1001)...", fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                AtelierDropdown(
                    value = "Select saved customer...",
                    options = existingCustomers.map { "${it.name} (${it.phone})" },
                    onSelect = { label ->
                        val match = existingCustomers.find { "${it.name} (${it.phone})" == label }
                        if (match != null) {
                            customerName = match.name
                            customerPhone = match.phone
                            match.lastOrder?.items?.firstOrNull()?.let { prev ->
                                draftPieces[0] = draftPieces[0].copy(measurements = prev.measurements)
                            }
                            onShowToast("Loaded ${match.name}")
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))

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

                AtelierDropdown(
                    value = selectedStaff,
                    options = db.staff.map { it.name },
                    onSelect = { selectedStaff = it },
                    prefix = "Staff: "
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = deliveryDate,
                        onValueChange = { deliveryDate = it },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isUrgent) CrimsonError else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, if (isUrgent) CrimsonError else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .height(52.dp)
                            .clickable { isUrgent = !isUrgent }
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
                    onShowToast = onShowToast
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
                        if (next == "None") discountValueStr = "0"
                        else if (discountValueStr == "0") discountValueStr = ""
                    },
                    onValueChange = { discountValueStr = it },
                    testTagPrefix = "order_discount"
                )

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
                Spacer(modifier = Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Tailor Total ($totalPieces pc)", style = MaterialTheme.typography.titleSmall, color = GoldDark)
                    MonoText(AtelierLogic.formatMoney(tailorTotalAll, db.settings.currency), fontSize = 14, color = GoldDark)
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
    onShowToast: (String) -> Unit
) {
    val spec = piece.spec
    val meas = piece.measurements
    val isKuwaitiFlow = AtelierLogic.getStyleSkillCategory(spec.style) == "kuwaiti"
    val conv = AtelierLogic.computeCutConversion(spec.style, spec.measurementSystem, meas.length)
    val rateBd = AtelierLogic.calculateTailorPieceRate(piece, db.settings.tailorPricing)

    var showPocketsTags by remember { mutableStateOf(false) }
    var showSarwal by remember { mutableStateOf(false) }
    var showSketch by remember { mutableStateOf(false) }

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
                                onUpdate(
                                    piece.copy(
                                        spec = spec.copy(
                                            style = preset.value,
                                            collarType = preset.defaultCollar,
                                            placketType = preset.defaultPlacket,
                                            sleeveCuffType = preset.defaultCuff,
                                            tarbooshaType = preset.defaultTarboosha,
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
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("None (بدون)" to "None", "Sada (سادة)" to "Saada", "Bath (باث)" to "Bath").forEach { (valKey, label) ->
                                    val ar = valKey.substringAfter("(").substringBefore(")")
                                    val active = spec.finishStyle == valKey
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (active) NavyObsidian else Color.Transparent,
                                        modifier = Modifier.clickable { onUpdate(piece.copy(spec = spec.copy(finishStyle = valKey))) }
                                    ) {
                                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (active) Color.White else NavyObsidian)
                                            Text(ar, fontSize = 11.sp, color = if (active) GoldLight else MutedSlate)
                                        }
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable {
                                onUpdate(piece.copy(spec = spec.copy(outStitch = !spec.outStitch)))
                            }) {
                                Checkbox(checked = spec.outStitch, onCheckedChange = { onUpdate(piece.copy(spec = spec.copy(outStitch = it))) })
                                Text("Out Stitch (+${db.settings.tailorPricing.outStitchExtra.toInt()})", style = MaterialTheme.typography.bodySmall)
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
                                        length = "58", shoulder = "18.5", chest = "23", waist = "22",
                                        hip = "24", bottomFlare = "30", sleeve = "24.5", armhole = "10",
                                        elbow = "8", cuff = "5.5", neck = "16.5", placketLength = "13"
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

                AtelierConstants.PRIMARY_MEASUREMENTS.chunked(3).forEach { triple ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        triple.forEach { field ->
                            val curVal = getMeasurementField(meas, field.key)
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFDDE3EC))
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            "${field.label.substringBefore(" ")}${if (field.required) " *" else ""}",
                                            fontSize = 9.5.sp,
                                            color = MutedSlate,
                                            maxLines = 1
                                        )
                                        Text(field.ar, fontSize = 9.5.sp, color = MutedSlate, maxLines = 1)
                                    }
                                    BasicTextField(
                                        value = curVal,
                                        onValueChange = { v -> onUpdate(piece.copy(measurements = setMeasurementField(meas, field.key, v))) },
                                        textStyle = TextStyle(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = NavyObsidian
                                        ),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        decorationBox = { inner ->
                                            if (curVal.isEmpty()) Text(field.placeholder, fontFamily = JetBrainsMonoFamily, fontSize = 16.sp, color = Color(0xFFCBD5E1))
                                            inner()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Visual Collar / Work Section (Matches Screenshot 3!)
                if (isKuwaitiFlow) {
                    Text("Kuwaiti Collar Model · موديل الياقة", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                    VisualOptionRow(AtelierConstants.COLLAR_MODELS, spec.collarType) {
                        onUpdate(piece.copy(spec = spec.copy(collarType = it)))
                    }
                    Text("Placket / Buttons · الأزرار", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AtelierConstants.PLACKET_MODELS.forEach { pm ->
                            PillSelect(pm.label, pm.labelAr, spec.placketType == pm.value) {
                                onUpdate(piece.copy(spec = spec.copy(placketType = pm.value)))
                            }
                        }
                    }
                    Text("Chest Pocket · جيب الصدر", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AtelierConstants.CHEST_POCKET_MODELS.forEach { cp ->
                            PillSelect(cp.label, cp.labelAr, spec.chestPocketModel == cp.value) {
                                onUpdate(piece.copy(spec = spec.copy(chestPocketModel = cp.value)))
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

                // Fabric Section (Matches Screenshot 4)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Fabric", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                    Text("+ Add", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GoldDark, modifier = Modifier.clickable { onAddFabric() })
                }
                AtelierDropdown(spec.fabric, db.fabricOptions, { onUpdate(piece.copy(spec = spec.copy(fabric = it))) })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AtelierDropdown(spec.fabricSource, listOf("Shop Fabric", "Customer Provided"), { onUpdate(piece.copy(spec = spec.copy(fabricSource = it))) }, modifier = Modifier.weight(1.3f))
                    OutlinedTextField(
                        value = spec.fabricMeters,
                        onValueChange = { onUpdate(piece.copy(spec = spec.copy(fabricMeters = it))) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Color Swatches (Matches Screenshot 4)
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
                            modifier = Modifier.clickable { onUpdate(piece.copy(spec = spec.copy(fabricColorNumber = num))) }
                        ) {
                            Text(num, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) Color.White else NavyObsidian, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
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
                            val fair = AtelierLogic.pickNextFairTailor(db.orders, db.tailors, spec.style, allDrafts)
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
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFFF6F4EE)).padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(rateBd.parts.joinToString(" · "), fontSize = 11.sp, color = MutedSlate)
                    MonoText("Tailor Total: ${AtelierLogic.formatCompactMoney(rateBd.total * spec.quantity, db.settings.currency)}", fontSize = 11, color = GoldDark)
                }

                // Cuff / Tarboosha / Stitch Dropdowns (Matches Screenshot 5)
                AtelierDropdown(spec.sleeveCuffType, AtelierConstants.SLEEVE_CUFF_TYPES, { onUpdate(piece.copy(spec = spec.copy(sleeveCuffType = it))) }, prefix = "Cuff: ")
                AtelierDropdown(spec.tarbooshaType, AtelierConstants.TARBOOSHA_TYPES, { onUpdate(piece.copy(spec = spec.copy(tarbooshaType = it))) }, prefix = "Tarboosha: ")
                AtelierDropdown(spec.stitchingType, AtelierConstants.STITCHING_TYPES, { onUpdate(piece.copy(spec = spec.copy(stitchingType = it))) }, prefix = "Stitch: ")

                OutlinedTextField(
                    value = spec.tarbooshaNote,
                    onValueChange = { onUpdate(piece.copy(spec = spec.copy(tarbooshaNote = it))) },
                    placeholder = { Text("Tarboosha note...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = spec.notes,
                    onValueChange = { onUpdate(piece.copy(spec = spec.copy(notes = it))) },
                    placeholder = { Text("Quick tailoring note (optional)...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Accordion Pills (Matches Screenshot 5 EXACTLY!)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccordionChip("Pockets & Tags (${spec.pockets.size}p · ${spec.workTags.size}t)", showPocketsTags) { showPocketsTags = !showPocketsTags }
                    AccordionChip("Sarwal & Extra Sizes", showSarwal) { showSarwal = !showSarwal }
                    AccordionChip("Sketch & Notes", showSketch) { showSketch = !showSketch }
                }

                AnimatedVisibility(visible = showPocketsTags) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Work Tags", style = MaterialTheme.typography.labelMedium)
                            Text("+ Add", color = GoldDark, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onAddWorkTag() })
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            db.workTagOptions.forEach { tag ->
                                val active = spec.workTags.contains(tag)
                                PillSelect(tag, "", active) {
                                    val next = if (active) spec.workTags - tag else spec.workTags + tag
                                    onUpdate(piece.copy(spec = spec.copy(workTags = next)))
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showSarwal) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = meas.sarwalLength, onValueChange = { onUpdate(piece.copy(measurements = meas.copy(sarwalLength = it))) }, label = { Text("Len") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = meas.sarwalWaist, onValueChange = { onUpdate(piece.copy(measurements = meas.copy(sarwalWaist = it))) }, label = { Text("Waist") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = meas.sarwalHip, onValueChange = { onUpdate(piece.copy(measurements = meas.copy(sarwalHip = it))) }, label = { Text("Hip") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = meas.sarwalBottom, onValueChange = { onUpdate(piece.copy(measurements = meas.copy(sarwalBottom = it))) }, label = { Text("Bot") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                }

                AnimatedVisibility(visible = showSketch) {
                    KandooraSketchCanvas(
                        guide = spec.sketchGuide,
                        strokes = spec.sketchStrokes,
                        onGuideChange = { onUpdate(piece.copy(spec = spec.copy(sketchGuide = it))) },
                        onStrokesChange = { onUpdate(piece.copy(spec = spec.copy(sketchStrokes = it))) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f),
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
    "cuff" -> m.cuff; "neck" -> m.neck; "placketLength" -> m.placketLength
    else -> ""
}

private fun setMeasurementField(m: KandooraMeasurements, key: String, v: String): KandooraMeasurements = when (key) {
    "length" -> m.copy(length = v); "shoulder" -> m.copy(shoulder = v); "chest" -> m.copy(chest = v)
    "waist" -> m.copy(waist = v); "hip" -> m.copy(hip = v); "bottomFlare" -> m.copy(bottomFlare = v)
    "sleeve" -> m.copy(sleeve = v); "armhole" -> m.copy(armhole = v); "elbow" -> m.copy(elbow = v)
    "cuff" -> m.copy(cuff = v); "neck" -> m.copy(neck = v); "placketLength" -> m.copy(placketLength = v)
    else -> m
}

private fun createInitialPiece(db: AtelierDatabase): BespokeKandooraItemWithMeasurements {
    val fair = AtelierLogic.pickNextFairTailor(db.orders, db.tailors, "Emirati (UAE)")
    return BespokeKandooraItemWithMeasurements(
        spec = BespokeKandooraItem(
            id = AtelierLogic.uid("it"),
            finishStyle = "None (بدون)",
            emiratiButtonType = "None (بدون أزرار)",
            mobilePocket = "None (بدون)",
            sleeveCuffType = "None (بدون كف)",
            tarbooshaType = "None (Clean Placket)",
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

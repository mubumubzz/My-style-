package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Straighten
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AtelierConstants
import com.example.data.AtelierDatabase
import com.example.data.AtelierLogic
import com.example.data.BespokeKandooraItemWithMeasurements
import com.example.data.BespokeOrder
import com.example.data.KandooraMeasurements
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyObsidian
import com.example.util.FabricVariantIcon

private fun KandooraMeasurements.getFieldValue(key: String): String = when (key) {
    "length" -> length
    "shoulder" -> shoulder
    "sleeve" -> sleeve
    "cuff" -> cuff
    "armhole" -> armhole
    "chest" -> chest
    "hip" -> hip
    "bottomFlare" -> bottomFlare
    "neck" -> neck
    "neckTotal" -> neckTotal
    "seat" -> seat
    "bodyFull" -> bodyFull
    else -> ""
}

private fun KandooraMeasurements.withFieldValue(key: String, value: String): KandooraMeasurements = when (key) {
    "length" -> copy(length = value)
    "shoulder" -> copy(shoulder = value)
    "sleeve" -> copy(sleeve = value)
    "cuff" -> copy(cuff = value)
    "armhole" -> copy(armhole = value)
    "chest" -> copy(chest = value)
    "hip" -> copy(hip = value)
    "bottomFlare" -> copy(bottomFlare = value)
    "neck" -> copy(neck = value)
    "neckTotal" -> copy(neckTotal = value)
    "seat" -> copy(seat = value)
    "bodyFull" -> copy(bodyFull = value)
    else -> this
}

private fun formatRateNumber(v: Double): String =
    if (v <= 0.0) "" else if (v % 1.0 == 0.0) v.toInt().toString() else String.format(java.util.Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')

@Composable
fun OrderMeasurementEditDialog(
    order: BespokeOrder,
    db: AtelierDatabase,
    onSave: (BespokeOrder) -> Unit,
    onDismiss: () -> Unit
) {
    var items by remember(order.id) { mutableStateOf(order.items) }
    var selectedIdx by remember(order.id) { mutableIntStateOf(0) }
    var orderNotes by remember(order.id) { mutableStateOf(order.notes) }
    var deliveryDate by remember(order.id) { mutableStateOf(order.deliveryDate) }

    val safeIdx = selectedIdx.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val activeItem = items.getOrNull(safeIdx)

    fun updateActiveItem(transform: (BespokeKandooraItemWithMeasurements) -> BespokeKandooraItemWithMeasurements) {
        items = items.mapIndexed { idx, item -> if (idx == safeIdx) transform(item) else item }
    }

    val previewSubtotal = items.sumOf { it.spec.price * it.spec.quantity.coerceAtLeast(1) }
    val previewDiscount = AtelierLogic.computeDiscount(previewSubtotal, order.discountType, order.discountValue)
    val previewTotal = (previewSubtotal - previewDiscount).coerceAtLeast(0.0)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(22.dp)),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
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
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BurnishedGold.copy(alpha = 0.16f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Straighten, contentDescription = null, tint = GoldDark, modifier = Modifier.size(20.dp))
                            }
                        }
                        Column {
                            Text(
                                "Edit Order · ${order.invoiceNo}",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "${order.customerName} · Measurements & Fabric",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("edit_order_close_button")) {
                        Icon(Icons.Default.Close, contentDescription = "Close edit order")
                    }
                }

                if (items.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items.forEachIndexed { idx, it ->
                            val sel = idx == safeIdx
                            Surface(
                                onClick = { selectedIdx = idx },
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) NavyObsidian else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, if (sel) BurnishedGold else MaterialTheme.colorScheme.outline),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        "#${idx + 1} ${it.spec.style.substringBefore(" ")} ×${it.spec.quantity}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                if (activeItem != null) {
                    val spec = activeItem.spec
                    val meas = activeItem.measurements
                    val matchedRoll = AtelierLogic.findMatchingFabricProduct(db.products, spec.fabric)
                    val activeVariant = if (matchedRoll != null && matchedRoll.variants.isNotEmpty()) {
                        AtelierLogic.findMatchingVariant(
                            product = matchedRoll,
                            variantId = spec.deductedVariantId,
                            colorNumber = spec.fabricColorNumber,
                            colorName = spec.fabricColorName
                        ) ?: matchedRoll.variants.firstOrNull()
                    } else null
                    val perPcM = AtelierLogic.resolveFabricPerPieceMeters(
                        fabricName = spec.fabric,
                        lengthStr = meas.length,
                        products = db.products,
                        settings = db.settings,
                        variant = activeVariant,
                        product = matchedRoll
                    )
                    val needM = AtelierLogic.roundMeters(perPcM * spec.quantity.coerceAtLeast(1))
                    val conv = AtelierLogic.computeCutConversion(spec.style, spec.measurementSystem, meas.length)

                    // Measurement System toggle
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("12-Point Measurements (inches)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    spec.style.substringBefore(" "),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldDark
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AtelierConstants.MEASUREMENT_SYSTEMS.forEach { sys ->
                                    SelectChip(
                                        label = sys,
                                        selected = spec.measurementSystem == sys,
                                        onClick = { updateActiveItem { it.copy(spec = it.spec.copy(measurementSystem = sys)) } },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (conv.needed) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = AmberHighlight.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, AmberHighlight.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        conv.summaryText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AmberHighlight,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                            // 12 fields in 3-column grid
                            AtelierConstants.PRIMARY_MEASUREMENTS.chunked(3).forEach { rowSpecs ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowSpecs.forEach { field ->
                                        OutlinedTextField(
                                            value = meas.getFieldValue(field.key),
                                            onValueChange = { nv ->
                                                updateActiveItem {
                                                    it.copy(measurements = it.measurements.withFieldValue(field.key, nv))
                                                }
                                            },
                                            label = {
                                                Text(
                                                    "${field.index}. ${field.label}",
                                                    fontSize = 9.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            placeholder = { Text(field.placeholder, fontSize = 11.sp) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("edit_meas_${field.key}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Fabric, Variant, Cloth Measure & Rate Section
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Fabric, Variant & Rate", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            val allFabrics = remember(db.fabricOptions, db.settings.deletedFabricOptions, spec.fabric) {
                                val deletedSet = db.settings.deletedFabricOptions.map { it.trim().lowercase() }.toSet()
                                (listOf(spec.fabric) + db.fabricOptions + AtelierConstants.DEFAULT_FABRICS)
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() && (it.equals(spec.fabric.trim(), ignoreCase = true) || it.lowercase() !in deletedSet) }
                                    .distinctBy { it.lowercase() }
                            }
                            AtelierDropdown(
                                value = spec.fabric,
                                options = allFabrics,
                                onSelect = { picked ->
                                    val newRoll = AtelierLogic.findMatchingFabricProduct(db.products, picked)
                                    val firstVar = newRoll?.variants?.firstOrNull()
                                    val autoRate = AtelierLogic.resolveFabricRate(picked, db.products, db.settings, variant = firstVar, product = newRoll)
                                    val autoPerPc = AtelierLogic.resolveFabricPerPieceMeters(picked, meas.length, db.products, db.settings, variant = firstVar, product = newRoll)
                                    updateActiveItem {
                                        it.copy(
                                            spec = it.spec.copy(
                                                fabric = picked,
                                                price = autoRate ?: it.spec.price,
                                                fabricMeters = AtelierLogic.formatMeters(autoPerPc).replace(" ", ""),
                                                fabricColorNumber = firstVar?.number ?: it.spec.fabricColorNumber,
                                                fabricColorName = firstVar?.colorName?.takeIf { n -> n.isNotBlank() } ?: it.spec.fabricColorName,
                                                fabricColorHex = firstVar?.colorHex?.takeIf { h -> h.isNotBlank() } ?: it.spec.fabricColorHex,
                                                deductedVariantId = firstVar?.id.orEmpty(),
                                                deductedVariantNumber = firstVar?.number.orEmpty()
                                            )
                                        )
                                    }
                                },
                                prefix = "Fabric: "
                            )
                            if (matchedRoll != null && matchedRoll.variants.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    matchedRoll.variants.forEach { vr ->
                                        val isSel = activeVariant?.id == vr.id
                                        val dotCol = runCatching { Color(android.graphics.Color.parseColor(vr.colorHex)) }.getOrDefault(Color.White)
                                        val vRate = AtelierLogic.resolveFabricRate(spec.fabric, db.products, db.settings, variant = vr, product = matchedRoll)
                                        Surface(
                                            onClick = {
                                                val vMeters = AtelierLogic.resolveFabricPerPieceMeters(spec.fabric, meas.length, db.products, db.settings, variant = vr, product = matchedRoll)
                                                updateActiveItem {
                                                    it.copy(
                                                        spec = it.spec.copy(
                                                            fabricColorNumber = vr.number,
                                                            fabricColorName = vr.colorName.ifBlank { it.spec.fabricColorName },
                                                            fabricColorHex = vr.colorHex.ifBlank { it.spec.fabricColorHex },
                                                            deductedVariantId = vr.id,
                                                            deductedVariantNumber = vr.number,
                                                            price = vRate ?: it.spec.price,
                                                            fabricMeters = AtelierLogic.formatMeters(vMeters).replace(" ", "")
                                                        )
                                                    )
                                                }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSel) NavyObsidian else MaterialTheme.colorScheme.surfaceContainerLowest,
                                            border = BorderStroke(1.2.dp, if (isSel) BurnishedGold else MaterialTheme.colorScheme.outline),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                FabricVariantIcon(
                                                    imageBase64 = vr.imageBase64,
                                                    colorHex = vr.colorHex,
                                                    contentDescription = "Fabric color #${vr.number} ${vr.colorName}",
                                                    shape = RoundedCornerShape(6.dp),
                                                    borderColor = if (isSel) GoldLight else if (vr.imageBase64.isNotBlank()) BurnishedGold else Color(0xFF64748B),
                                                    borderWidth = 1.dp,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Column {
                                                    Text(
                                                        "#${vr.number} ${vr.colorName.substringAfterLast(" ")} · ${AtelierLogic.formatMeters(vr.stockMeters)}",
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface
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
                            Text(
                                "Cloth Measure: ${AtelierLogic.formatMeters(perPcM)} / pc · Total ${AtelierLogic.formatMeters(needM)} (${spec.quantity}×)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EmeraldSuccess
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = formatRateNumber(spec.price),
                                    onValueChange = { nv ->
                                        val clean = nv.filter { it.isDigit() || it == '.' }
                                        updateActiveItem {
                                            it.copy(spec = it.spec.copy(price = clean.toDoubleOrNull() ?: 0.0))
                                        }
                                    },
                                    label = { Text("Rate / Pc (${db.settings.currency})", fontSize = 10.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .testTag("edit_order_rate")
                                )
                                OutlinedTextField(
                                    value = spec.quantity.toString(),
                                    onValueChange = { nv ->
                                        val q = (nv.filter { it.isDigit() }.toIntOrNull() ?: 1).coerceAtLeast(1)
                                        updateActiveItem { it.copy(spec = it.spec.copy(quantity = q)) }
                                    },
                                    label = { Text("Pieces", fontSize = 10.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(0.8f)
                                        .testTag("edit_order_qty")
                                )
                            }
                            OutlinedTextField(
                                value = spec.notes,
                                onValueChange = { nv -> updateActiveItem { it.copy(spec = it.spec.copy(notes = nv)) } },
                                label = { Text("Piece Tailoring Notes", fontSize = 11.sp) },
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = deliveryDate,
                    onValueChange = { deliveryDate = it },
                    label = { Text("Due Date (YYYY-MM-DD)", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = orderNotes,
                    onValueChange = { orderNotes = it },
                    label = { Text("Order Notes", fontSize = 11.sp) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Updated Order Total", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    DirhamAmountText(
                        amount = previewTotal,
                        currency = db.settings.currency,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GoldDark,
                        fontFamily = JetBrainsMonoFamily
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            onSave(
                                order.copy(
                                    items = items,
                                    notes = orderNotes.trim(),
                                    deliveryDate = deliveryDate.trim().ifBlank { order.deliveryDate }
                                )
                            )
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = GoldLight),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("edit_order_save_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Measurements", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

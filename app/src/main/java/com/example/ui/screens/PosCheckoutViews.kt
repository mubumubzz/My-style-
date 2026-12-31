package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AtelierLogic
import com.example.data.HeldPosBill
import com.example.data.PaymentModes
import com.example.data.RetailCartLine
import com.example.data.RetailSale
import com.example.ui.components.DirhamAmountText
import com.example.ui.components.DirhamSymbol
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.TicketBadgeBg
import com.example.ui.theme.TicketGreen
import com.example.ui.theme.TicketIndigo
import com.example.ui.theme.TicketNoteOrange
import com.example.ui.theme.TicketSlateText
import com.example.ui.theme.TicketWhatsApp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun formatCleanNum(v: Double): String {
    if (!v.isFinite() || v <= 0.0) return ""
    return if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
}

@Composable
fun PosCartFullScreen(
    cart: List<RetailCartLine>,
    currency: String,
    vatRate: Double,
    customerName: String,
    customerPhone: String,
    discountPctStr: String,
    discountAmtStr: String,
    removeTax: Boolean,
    shippingStr: String,
    billNote: String,
    heldBillsCount: Int,
    onCustomerChange: (String, String) -> Unit,
    onUpdateQty: (Int, Int) -> Unit,
    onUpdatePrice: (Int, Double) -> Unit,
    onUpdateItemNote: (Int, String) -> Unit,
    onDiscountPctChange: (String) -> Unit,
    onDiscountAmtChange: (String) -> Unit,
    onRemoveTaxChange: (Boolean) -> Unit,
    onShippingChange: (String) -> Unit,
    onBillNoteChange: (String) -> Unit,
    onClearCart: () -> Unit,
    onHoldBill: () -> Unit,
    onOpenHeldBills: () -> Unit,
    onOpenPayment: () -> Unit,
    onBack: () -> Unit,
    loyaltyEnabled: Boolean = false,
    loyaltyAvailablePoints: Int = 0,
    loyaltyAvailableValueAed: Double = 0.0,
    loyaltyRedeemedPoints: Int = 0,
    loyaltyMinRedeem: Int = 10,
    loyaltyMaxRedeem: Int = 0,
    loyaltyMaxRedeemValueAed: Double = 0.0,
    loyaltyRedeemUnitValue: Double = 1.0,
    loyaltyEstimatedEarned: Int = 0,
    loyaltyRedeemValueAed: Double = 0.0,
    savedCustomers: List<AtelierLogic.SavedCustomerOption> = emptyList(),
    onRedeemLoyalty: () -> Unit = {},
    onClearLoyalty: () -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val itemTotalCount = cart.sumOf { it.qty }
    val subtotal = cart.sumOf { it.price * it.qty }
    val discountAmt = (discountAmtStr.toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal)
    val shippingAmt = (shippingStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val afterDiscount = (subtotal - discountAmt).coerceAtLeast(0.0)
    val vatAmt = if (removeTax) 0.0 else AtelierLogic.extractIncludedVat(afterDiscount, vatRate)
    val grandTotal = (afterDiscount + shippingAmt).coerceAtLeast(0.0)

    var showMenu by remember { mutableStateOf(false) }
    var showCustomerDialog by remember { mutableStateOf(false) }
    var showBillNoteDialog by remember { mutableStateOf(false) }
    var editingItemNoteIdx by remember { mutableStateOf<Int?>(null) }

    val customerChipLabel = if (customerName.isBlank()) "Assigned" else customerName.take(16)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8F9FC))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar matching IMG_1156
            Surface(
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pos_cart_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to catalog",
                            tint = NavyObsidian
                        )
                    }
                    Text(
                        "Cart",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = NavyObsidian
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Cart options", tint = NavyObsidian)
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Held Bills ($heldBillsCount)") },
                                onClick = {
                                    showMenu = false
                                    onOpenHeldBills()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Clear Cart", color = CrimsonError) },
                                enabled = cart.isNotEmpty(),
                                onClick = {
                                    showMenu = false
                                    onClearCart()
                                }
                            )
                        }
                    }
                    Spacer(
                        modifier = Modifier
                            .width(1.dp)
                            .height(26.dp)
                            .background(Color(0xFFE2E8F0))
                    )
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { showCustomerDialog = true }
                            .padding(horizontal = 12.dp)
                            .testTag("pos_cart_customer_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.AccountCircle,
                            contentDescription = "Customer",
                            tint = TicketIndigo,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            customerChipLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = NavyObsidian,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = TicketSlateText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Scrollable Cart Items + Split Bar + Bill Details
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (cart.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Cart is empty",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = NavyObsidian
                            )
                            Text(
                                "Tap + Add more items to pick products from catalog",
                                fontSize = 12.sp,
                                color = TicketSlateText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    cart.forEachIndexed { idx, line ->
                        PosCartItemCard(
                            line = line,
                            currency = currency,
                            onPriceChange = { newPrice -> onUpdatePrice(idx, newPrice) },
                            onQtyChange = { delta -> onUpdateQty(idx, delta) },
                            onEditNote = { editingItemNoteIdx = idx }
                        )
                    }
                }

                // Split bar: + Add more items | + Add Note (matches IMG_1156)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFF94A3B8)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { onBack() }
                                .padding(horizontal = 10.dp)
                                .testTag("pos_add_more_items_button"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AddCircleOutline,
                                contentDescription = null,
                                tint = TicketSlateText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Add more items",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = TicketSlateText,
                                maxLines = 1
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(30.dp)
                                .background(Color(0xFFCBD5E1))
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .border(
                                    width = 1.dp,
                                    color = TicketNoteOrange.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp)
                                )
                                .clickable { showBillNoteDialog = true }
                                .padding(horizontal = 10.dp)
                                .testTag("pos_add_bill_note_button"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AddCircleOutline,
                                contentDescription = null,
                                tint = TicketNoteOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (billNote.isBlank()) "Add Note" else "Edit Note",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TicketNoteOrange,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (billNote.isNotBlank()) {
                    Text(
                        "Bill Note: $billNote",
                        fontSize = 12.sp,
                        color = TicketNoteOrange,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                HorizontalDivider(color = Color(0xFFE2E8F0))

                // Bill Details heading
                Text(
                    "Bill Details",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = NavyObsidian
                )

                // Elevated Bill Details Card matching IMG_1156
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Item Total
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Item Total", fontSize = 14.sp, color = TicketSlateText)
                            Text(
                                "$itemTotalCount",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = NavyObsidian,
                                fontFamily = JetBrainsMonoFamily
                            )
                        }

                        // Sub Total
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Sub Total", fontSize = 14.sp, color = TicketSlateText)
                            DirhamAmountText(
                                amount = subtotal,
                                currency = currency,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = NavyObsidian,
                                fontFamily = JetBrainsMonoFamily
                            )
                        }

                        // Discount — Dual synced % and Dirham Symbol inputs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Discount", fontSize = 14.sp, color = TicketSlateText)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PrefixNumberBox(
                                    value = discountPctStr,
                                    onValueChange = onDiscountPctChange,
                                    prefix = {
                                        Text(
                                            "%",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    },
                                    boxWidth = 84.dp,
                                    testTag = "pos_discount_percent_input"
                                )
                                PrefixNumberBox(
                                    value = discountAmtStr,
                                    onValueChange = onDiscountAmtChange,
                                    prefix = {
                                        DirhamSymbol(size = 14.dp, tint = Color.White)
                                    },
                                    boxWidth = 96.dp,
                                    testTag = "pos_discount_amount_input"
                                )
                            }
                        }

                        if (loyaltyEnabled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFAF3E0))
                                    .border(1.dp, Color(0xFFC5A059).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        if (loyaltyRedeemedPoints > 0) {
                                            "★ Redeemed $loyaltyRedeemedPoints pts = -${AtelierLogic.formatMoney(loyaltyRedeemValueAed, currency)}"
                                        } else {
                                            "★ $loyaltyAvailablePoints pts = ${AtelierLogic.formatMoney(loyaltyAvailableValueAed, currency)}"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyObsidian
                                    )
                                    Text(
                                        if (loyaltyRedeemedPoints > 0) {
                                            "Balance $loyaltyAvailablePoints pts · Earn +$loyaltyEstimatedEarned pts"
                                        } else {
                                            "1 pt = ${AtelierLogic.formatMoney(loyaltyRedeemUnitValue, currency)} · Earn +$loyaltyEstimatedEarned pts" +
                                                if (loyaltyAvailablePoints > 0 && loyaltyMaxRedeem == 0) " · Min $loyaltyMinRedeem pts" else ""
                                        },
                                        fontSize = 10.5.sp,
                                        color = Color(0xFF8A6825)
                                    )
                                }
                                if (loyaltyRedeemedPoints > 0) {
                                    TextButton(
                                        onClick = onClearLoyalty,
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("pos_loyalty_clear_button")
                                    ) {
                                        Text("Clear", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CrimsonError)
                                    }
                                } else if (loyaltyMaxRedeem > 0) {
                                    Surface(
                                        onClick = onRedeemLoyalty,
                                        shape = RoundedCornerShape(8.dp),
                                        color = NavyObsidian,
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("pos_loyalty_redeem_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                            Text(
                                                "Redeem ${AtelierLogic.formatMoney(loyaltyMaxRedeemValueAed, currency)}",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFE7CFA0),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Tax Amount
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Tax Amount", fontSize = 14.sp, color = TicketSlateText)
                            DirhamAmountText(
                                amount = vatAmt,
                                currency = currency,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = NavyObsidian,
                                fontFamily = JetBrainsMonoFamily
                            )
                        }

                        // Remove tax toggle row matching IMG_1156
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    "Remove tax",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TicketSlateText
                                )
                                Text(
                                    "No tax on this sale. Prices stay the same.",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            Switch(
                                checked = removeTax,
                                onCheckedChange = onRemoveTaxChange,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = TicketIndigo,
                                    uncheckedThumbColor = Color(0xFF475569),
                                    uncheckedTrackColor = Color(0xFFE2E8F0)
                                ),
                                modifier = Modifier.testTag("pos_remove_tax_switch")
                            )
                        }

                        // Shipping
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Shipping", fontSize = 14.sp, color = TicketSlateText)
                            PrefixNumberBox(
                                value = shippingStr,
                                onValueChange = onShippingChange,
                                prefix = {
                                    DirhamSymbol(size = 14.dp, tint = Color.White)
                                },
                                boxWidth = 106.dp,
                                testTag = "pos_shipping_input"
                            )
                        }

                        HorizontalDivider(color = Color(0xFFE2E8F0))

                        // Grand Total
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Grand Total",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = NavyObsidian
                            )
                            DirhamAmountText(
                                amount = grandTotal,
                                currency = currency,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = NavyObsidian,
                                fontFamily = JetBrainsMonoFamily
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            // Bottom pinned Hold Bill & Payment buttons matching IMG_1156
            Surface(
                color = Color.White,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onHoldBill,
                        enabled = cart.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.2.dp, if (cart.isNotEmpty()) TicketIndigo else Color(0xFFCBD5E1)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = TicketIndigo,
                            disabledContentColor = Color(0xFF94A3B8)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pos_hold_bill_button")
                    ) {
                        Text(
                            if (heldBillsCount > 0) "Hold Bill ($heldBillsCount Held)" else "Hold Bill",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = onOpenPayment,
                        enabled = cart.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TicketGreen,
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFF94A3B8),
                            disabledContentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("pos_payment_button")
                    ) {
                        Text(
                            "Payment",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showCustomerDialog) {
        var tmpName by remember(customerName) { mutableStateOf(customerName) }
        var tmpPhone by remember(customerPhone) { mutableStateOf(customerPhone) }
        var autoFilledByPhone by remember { mutableStateOf(false) }
        val typedDigits = tmpPhone.filter { it.isDigit() }
        val typedNameLow = tmpName.trim().lowercase()
        val exactMatch = remember(tmpPhone, savedCustomers) {
            AtelierLogic.findSavedCustomerByPhone(tmpPhone, savedCustomers)
        }
        val suggestions = remember(tmpPhone, tmpName, savedCustomers) {
            when {
                typedDigits.isNotEmpty() -> savedCustomers.filter { opt ->
                    opt.phoneDigits.contains(typedDigits) ||
                        (typedDigits.length >= 4 && opt.phoneDigits.endsWith(typedDigits.takeLast(9)))
                }.take(6)
                typedNameLow.isNotBlank() -> savedCustomers.filter { opt ->
                    opt.name.lowercase().contains(typedNameLow)
                }.take(5)
                else -> savedCustomers.take(5)
            }
        }
        AlertDialog(
            onDismissRequest = { showCustomerDialog = false },
            title = { Text("Assign Customer", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tmpPhone,
                        onValueChange = { nextPhone ->
                            tmpPhone = nextPhone
                            val hit = AtelierLogic.findSavedCustomerByPhone(nextPhone, savedCustomers)
                            if (hit != null && hit.name.isNotBlank() && (tmpName.isBlank() || autoFilledByPhone)) {
                                tmpName = hit.name
                                autoFilledByPhone = true
                            } else if (hit == null && autoFilledByPhone) {
                                tmpName = ""
                                autoFilledByPhone = false
                            }
                        },
                        label = { Text("Mobile / WhatsApp") },
                        placeholder = { Text("Type number to search saved...") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pos_customer_phone_input")
                    )
                    if (exactMatch != null && exactMatch.name.isNotBlank()) {
                        Text(
                            "Saved match: ${exactMatch.name}" +
                                if (loyaltyEnabled && exactMatch.loyaltyPoints > 0) " · ★ ${exactMatch.loyaltyPoints} pts" else "",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldSuccess
                        )
                    }
                    if (suggestions.isNotEmpty() && !(exactMatch != null && suggestions.size == 1 && tmpName.trim().equals(exactMatch.name, true))) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 175.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            suggestions.forEach { opt ->
                                Surface(
                                    onClick = {
                                        tmpPhone = opt.phone
                                        tmpName = opt.name
                                        autoFilledByPhone = false
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                            Text(
                                                opt.phone.ifBlank { "No phone" },
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = JetBrainsMonoFamily,
                                                color = NavyObsidian,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                opt.name.ifBlank { "Walk-In Customer" } + " · ${opt.count} bill${if (opt.count == 1) "" else "s"}",
                                                fontSize = 11.sp,
                                                color = TicketSlateText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (loyaltyEnabled && opt.loyaltyPoints > 0) {
                                            val pVal = kotlin.math.round(opt.loyaltyPoints * loyaltyRedeemUnitValue * 100.0) / 100.0
                                            Text(
                                                "★ ${opt.loyaltyPoints} pts\n${AtelierLogic.formatMoney(pVal, currency)}",
                                                fontSize = 10.sp,
                                                lineHeight = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF8A6825),
                                                textAlign = TextAlign.End
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = tmpName,
                        onValueChange = {
                            tmpName = it
                            autoFilledByPhone = false
                        },
                        label = { Text("Customer Name") },
                        placeholder = { Text("Auto-fills from saved phone or type") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pos_customer_name_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val finalPhone = tmpPhone.trim()
                        val matched = AtelierLogic.findSavedCustomerByPhone(finalPhone, savedCustomers)
                        val finalName = tmpName.trim().ifBlank { matched?.name.orEmpty() }
                        onCustomerChange(finalName, finalPhone)
                        showCustomerDialog = false
                    },
                    modifier = Modifier.testTag("pos_customer_save_button")
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    onCustomerChange("", "")
                    showCustomerDialog = false
                }) { Text("Walk-In") }
            }
        )
    }

    if (showBillNoteDialog) {
        var tmpNote by remember(billNote) { mutableStateOf(billNote) }
        AlertDialog(
            onDismissRequest = { showBillNoteDialog = false },
            title = { Text("Bill Note", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = tmpNote,
                    onValueChange = { tmpNote = it },
                    label = { Text("Order / Delivery Note") },
                    placeholder = { Text("Optional note on invoice") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onBillNoteChange(tmpNote.trim())
                    showBillNoteDialog = false
                }) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showBillNoteDialog = false }) { Text("Cancel") }
            }
        )
    }

    editingItemNoteIdx?.let { idx ->
        val current = cart.getOrNull(idx)
        if (current != null) {
            var tmpItemNote by remember(idx, current.note) { mutableStateOf(current.note) }
            AlertDialog(
                onDismissRequest = { editingItemNoteIdx = null },
                title = { Text("Note · ${current.name}", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                text = {
                    OutlinedTextField(
                        value = tmpItemNote,
                        onValueChange = { tmpItemNote = it },
                        label = { Text("Item Note") },
                        placeholder = { Text("e.g., Gift wrap, alteration") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        onUpdateItemNote(idx, tmpItemNote.trim())
                        editingItemNoteIdx = null
                    }) { Text("Save", fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { editingItemNoteIdx = null }) { Text("Cancel") }
                }
            )
        } else {
            editingItemNoteIdx = null
        }
    }
}

@Composable
private fun PosCartItemCard(
    line: RetailCartLine,
    currency: String,
    onPriceChange: (Double) -> Unit,
    onQtyChange: (Int) -> Unit,
    onEditNote: () -> Unit
) {
    var priceText by remember(line.productId, line.selectedSizeVariantId, line.price) {
        mutableStateOf(formatCleanNum(line.price).ifEmpty { "0" })
    }
    val initial = line.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "P"

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(TicketBadgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        initial,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = NavyObsidian
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        line.name,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = NavyObsidian,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val specText = AtelierLogic.formatCartLineSpec(line)
                    if (specText.isNotBlank()) {
                        Text(
                            text = specText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = JetBrainsMonoFamily,
                            color = TicketIndigo,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (line.note.isBlank()) "+ Add Note" else "Note: ${line.note}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = TicketNoteOrange,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onEditNote() }
                    )
                }
                DirhamAmountText(
                    amount = line.price * line.qty,
                    currency = currency,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TicketSlateText,
                    fontFamily = JetBrainsMonoFamily
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Editable unit price box with Dirham logo (matches IMG_1156)
                Row(
                    modifier = Modifier
                        .height(44.dp)
                        .widthIn(min = 112.dp, max = 148.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DirhamSymbol(size = 15.dp, tint = TicketSlateText)
                    BasicTextField(
                        value = priceText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() || it == '.' }
                            priceText = clean
                            clean.toDoubleOrNull()?.let { p -> if (p >= 0.0) onPriceChange(p) }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(
                            color = NavyObsidian,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFamily
                        ),
                        cursorBrush = SolidColor(TicketIndigo),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Rounded pill quantity stepper matching IMG_1156
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clickable { onQtyChange(-1) },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, Color(0xFFE2E8F0), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Remove,
                                    contentDescription = "Decrease quantity",
                                    tint = TicketIndigo,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            "${line.qty}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = NavyObsidian,
                            fontFamily = JetBrainsMonoFamily,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clickable { onQtyChange(1) },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, Color(0xFFE2E8F0), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = "Increase quantity",
                                    tint = TicketIndigo,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrefixNumberBox(
    value: String,
    onValueChange: (String) -> Unit,
    prefix: @Composable () -> Unit,
    boxWidth: androidx.compose.ui.unit.Dp,
    testTag: String
) {
    Row(
        modifier = Modifier
            .width(boxWidth)
            .height(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
            .background(Color.White),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(38.dp)
                .background(Color(0xFF64748B)),
            contentAlignment = Alignment.Center
        ) {
            prefix()
        }
        BasicTextField(
            value = value,
            onValueChange = { raw ->
                val clean = raw.filter { it.isDigit() || it == '.' }
                onValueChange(clean)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = TextStyle(
                color = NavyObsidian,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = JetBrainsMonoFamily,
                textAlign = TextAlign.End
            ),
            cursorBrush = SolidColor(TicketIndigo),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    if (value.isEmpty()) {
                        Text(
                            "0.0",
                            fontSize = 13.sp,
                            color = Color(0xFF94A3B8),
                            fontFamily = JetBrainsMonoFamily
                        )
                    }
                    inner()
                }
            },
            modifier = Modifier
                .weight(1f)
                .testTag(testTag)
        )
    }
}

@Composable
fun PosPaymentSheetDialog(
    total: Double,
    currency: String,
    paymentMode: String,
    paidAmountStr: String,
    cashTenderedStr: String,
    splitCashStr: String,
    splitCardStr: String,
    onPaymentModeChange: (String) -> Unit,
    onPaidAmountChange: (String) -> Unit,
    onCashTenderedChange: (String) -> Unit,
    onSplitCashChange: (String) -> Unit,
    onSplitCardChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val rawPaid = paidAmountStr.toDoubleOrNull() ?: total
    val paidVal = rawPaid.coerceIn(0.0, total)
    val dueVal = (total - paidVal).coerceAtLeast(0.0)
    val rawTendered = cashTenderedStr.toDoubleOrNull() ?: paidVal
    val tenderedVal = if (paymentMode == PaymentModes.CASH && rawPaid > paidVal) maxOf(rawTendered, rawPaid) else rawTendered
    val changeVal = (tenderedVal - paidVal).coerceAtLeast(0.0)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(22.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Collect Payment", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                    DirhamAmountText(
                        amount = total,
                        currency = currency,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TicketGreen,
                        fontFamily = JetBrainsMonoFamily
                    )
                }

                // Segmented modes
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF1F5F9)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            PaymentModes.CASH to "Cash",
                            PaymentModes.CARD to "Card",
                            PaymentModes.BANK_TRANSFER to "Bank",
                            PaymentModes.SPLIT to "Split"
                        ).forEach { (mode, label) ->
                            val sel = paymentMode == mode
                            Surface(
                                onClick = { onPaymentModeChange(mode) },
                                shape = RoundedCornerShape(9.dp),
                                color = if (sel) Color.White else Color.Transparent,
                                shadowElevation = if (sel) 1.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        label,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (sel) NavyObsidian else TicketSlateText
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = paidAmountStr,
                    onValueChange = { onPaidAmountChange(it.filter { ch -> ch.isDigit() || ch == '.' }) },
                    label = { Text("Paid Amount (leave full or enter partial / 0 for credit)") },
                    leadingIcon = { DirhamSymbol(size = 16.dp, tint = TicketSlateText) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Due Balance", fontSize = 13.sp, color = TicketSlateText)
                    DirhamAmountText(
                        amount = dueVal,
                        currency = currency,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (dueVal > 0.01) CrimsonError else EmeraldSuccess,
                        fontFamily = JetBrainsMonoFamily
                    )
                }

                if (paymentMode == PaymentModes.CASH && paidVal > 0.0) {
                    OutlinedTextField(
                        value = cashTenderedStr,
                        onValueChange = { onCashTenderedChange(it.filter { ch -> ch.isDigit() || ch == '.' }) },
                        label = { Text("Cash Received (Tendered)") },
                        leadingIcon = { DirhamSymbol(size = 16.dp, tint = TicketSlateText) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (changeVal > 0.009) Color(0xFFECFDF5) else Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, if (changeVal > 0.009) Color(0xFFA7F3D0) else Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Change Due",
                                fontSize = 14.sp,
                                color = if (changeVal > 0.009) EmeraldSuccess else TicketSlateText,
                                fontWeight = FontWeight.Bold
                            )
                            DirhamAmountText(
                                amount = changeVal,
                                currency = currency,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (changeVal > 0.009) EmeraldSuccess else NavyObsidian,
                                fontFamily = JetBrainsMonoFamily
                            )
                        }
                    }
                } else if (paymentMode == PaymentModes.SPLIT) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = splitCashStr,
                            onValueChange = { onSplitCashChange(it.filter { ch -> ch.isDigit() || ch == '.' }) },
                            label = { Text("Cash") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = splitCardStr,
                            onValueChange = { onSplitCardChange(it.filter { ch -> ch.isDigit() || ch == '.' }) },
                            label = { Text("Card") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Button(
                    onClick = onConfirm,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TicketGreen, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pos_complete_sale_button")
                ) {
                    Text(
                        if (dueVal > 0.01) "Complete Sale (Due)" else "Complete Payment",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Back to Cart", color = TicketSlateText)
                }
            }
        }
    }
}

/**
 * Payment Successful scalloped receipt ticket matching IMG_1158_2250b2dc.png.
 */
@Composable
fun PosPaymentSuccessScreen(
    sale: RetailSale,
    currency: String,
    onNextSale: () -> Unit,
    onPrintReceipt: () -> Unit,
    onSendInvoice: () -> Unit
) {
    BackHandler(onBack = onNextSale)

    val effPaid = if (sale.paidAmount >= 0.0) sale.paidAmount else (sale.totalAmount - sale.dueAmount).coerceAtLeast(0.0)
    val effDue = sale.dueAmount.coerceAtLeast(0.0)
    val effCashTendered = if (sale.paymentMode.equals("Cash", true)) maxOf(sale.cashTendered, effPaid + sale.changeDue) else 0.0
    val effChangeDue = if (sale.paymentMode.equals("Cash", true)) maxOf(sale.changeDue, (effCashTendered - effPaid).coerceAtLeast(0.0)) else 0.0
    val showChangeBreakdown = sale.paymentMode.equals("Cash", true) && (effCashTendered > effPaid + 0.009 || effChangeDue > 0.009)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyObsidian)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
        ) {
            // Scalloped ticket card with bottom circular cutouts
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val cornerR = 20.dp.toPx()
                val scallopR = 12.dp.toPx()

                val basePath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(0f, 0f, w, h),
                            topLeft = CornerRadius(cornerR, cornerR),
                            topRight = CornerRadius(cornerR, cornerR),
                            bottomLeft = CornerRadius(cornerR, cornerR),
                            bottomRight = CornerRadius(cornerR, cornerR)
                        )
                    )
                }
                val cutouts = Path().apply {
                    val count = 9
                    val usableW = w - cornerR * 2
                    val step = usableW / (count - 1).coerceAtLeast(1)
                    for (i in 0 until count) {
                        val cx = cornerR + i * step
                        addOval(
                            Rect(
                                left = cx - scallopR,
                                top = h - scallopR * 0.9f,
                                right = cx + scallopR,
                                bottom = h + scallopR * 1.1f
                            )
                        )
                    }
                }
                val ticketPath = Path.combine(PathOperation.Difference, basePath, cutouts)
                drawPath(ticketPath, color = Color.White)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 30.dp, bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 12-point green scalloped seal badge matching IMG_1158
                    Box(
                        modifier = Modifier.size(92.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val outerR = size.minDimension / 2f
                            val innerR = outerR * 0.84f
                            val points = 12
                            val sealPath = Path()
                            for (i in 0 until points * 2) {
                                val r = if (i % 2 == 0) outerR else innerR
                                val angle = (i * PI / points) - (PI / 2.0)
                                val x = cx + (r * cos(angle)).toFloat()
                                val y = cy + (r * sin(angle)).toFloat()
                                if (i == 0) sealPath.moveTo(x, y) else sealPath.lineTo(x, y)
                            }
                            sealPath.close()
                            drawPath(sealPath, color = TicketGreen)
                        }
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Payment successful",
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        "Payment Successful",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TicketGreen,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        sale.billNo,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = NavyObsidian,
                        fontFamily = JetBrainsMonoFamily
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        sale.customerName.ifBlank { "Walk-In Customer" },
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = NavyObsidian,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Exact perforation row with left & right semicircular notches + dashed line
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .padding(vertical = 3.dp)
                ) {
                    val w = size.width
                    val cy = size.height / 2f
                    val notchR = 13.dp.toPx()
                    drawCircle(color = NavyObsidian, radius = notchR, center = Offset(0f, cy))
                    drawCircle(color = NavyObsidian, radius = notchR, center = Offset(w, cy))
                    drawLine(
                        color = Color(0xFFCBD5E1),
                        start = Offset(notchR + 10.dp.toPx(), cy),
                        end = Offset(w - notchR - 10.dp.toPx(), cy),
                        strokeWidth = 1.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Summary rows using official Dirham logo (NO plain AED text)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SuccessTicketAmountRow("Total Amount", sale.totalAmount, currency, NavyObsidian)
                        SuccessTicketAmountRow("Paid Amount", effPaid, currency, NavyObsidian)
                        if (showChangeBreakdown) {
                            SuccessTicketAmountRow("Cash Received", effCashTendered, currency, NavyObsidian)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFECFDF5),
                                border = BorderStroke(1.dp, Color(0xFFA7F3D0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Change Due",
                                        fontSize = 15.sp,
                                        color = EmeraldSuccess,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    DirhamAmountText(
                                        amount = effChangeDue,
                                        currency = currency,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = EmeraldSuccess,
                                        fontFamily = JetBrainsMonoFamily
                                    )
                                }
                            }
                        }
                        SuccessTicketAmountRow(
                            "Due",
                            effDue,
                            currency,
                            if (effDue > 0.01) CrimsonError else EmeraldSuccess
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                // 3 stacked full-width action buttons matching IMG_1158
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onNextSale,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TicketIndigo, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("pos_success_next_sale_button")
                    ) {
                        Text("Next Sale", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onPrintReceipt,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.2.dp, TicketIndigo),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TicketIndigo),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("pos_success_print_receipt_button")
                    ) {
                        Text("Print Receipt", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = onSendInvoice,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TicketIndigo, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("pos_success_send_invoice_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(TicketWhatsApp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Phone,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Invoice", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }
}

@Composable
private fun SuccessTicketAmountRow(
    label: String,
    amount: Double,
    currency: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontSize = 15.sp,
            color = TicketSlateText,
            fontWeight = FontWeight.Medium
        )
        DirhamAmountText(
            amount = amount,
            currency = currency,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            fontFamily = JetBrainsMonoFamily
        )
    }
}

@Composable
fun HeldBillsDialog(
    heldBills: List<HeldPosBill>,
    currency: String,
    onResume: (HeldPosBill) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Held Bills (${heldBills.size})", fontWeight = FontWeight.Bold) },
        text = {
            if (heldBills.isEmpty()) {
                Text("No held bills saved yet.", color = TicketSlateText, fontSize = 13.sp)
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    heldBills.forEach { bill ->
                        val sub = bill.items.sumOf { it.price * it.qty }
                        val disc = AtelierLogic.computeDiscount(sub, bill.discountType, bill.discountValue)
                        val tot = (sub - disc + bill.shippingAmount).coerceAtLeast(0.0)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onResume(bill) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bill.label, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = NavyObsidian, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${bill.items.sumOf { it.qty }} items · ${bill.customerName.ifBlank { "Walk-In" }}",
                                        fontSize = 11.5.sp,
                                        color = TicketSlateText
                                    )
                                }
                                DirhamAmountText(
                                    amount = tot,
                                    currency = currency,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyObsidian,
                                    fontFamily = JetBrainsMonoFamily
                                )
                                IconButton(onClick = { onDelete(bill.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete held bill", tint = CrimsonError, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

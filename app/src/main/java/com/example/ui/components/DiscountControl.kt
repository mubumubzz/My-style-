package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AtelierLogic
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyObsidian

/**
 * Shared segmented discount picker supporting Fixed (AED) and Percent (%) discounts.
 * `discountType` uses labels: "None", "Fixed (AED)", "Percent (%)".
 */
@Composable
fun DiscountControl(
    discountType: String,
    discountValueStr: String,
    discountAmount: Double,
    currency: String,
    onTypeChange: (String) -> Unit,
    onValueChange: (String) -> Unit,
    testTagPrefix: String = "discount",
    modifier: Modifier = Modifier
) {
    val options = listOf(
        "None" to "No Discount",
        "Fixed (AED)" to "Fixed ($currency)",
        "Percent (%)" to "Percent (%)"
    )
    val isFixed = discountType == "Fixed (AED)"
    val isPercent = discountType == "Percent (%)"
    val isActive = isFixed || isPercent

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Discount ($currency / %)",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (discountAmount > 0.0) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = EmeraldSoft
                ) {
                    Text(
                        text = "-${AtelierLogic.formatMoney(discountAmount, currency)}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccess,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // 3-Way Segmented Toggle: No Discount | Fixed (AED) | Percent (%)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEach { (key, label) ->
                    val selected = discountType == key
                    Surface(
                        onClick = { onTypeChange(key) },
                        shape = RoundedCornerShape(9.dp),
                        color = if (selected) NavyObsidian else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("${testTagPrefix}_${key.substringBefore(" ").lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (isActive) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = if (discountValueStr == "0") "" else discountValueStr,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) {
                            val clamped = if (isPercent) {
                                val num = cleaned.toDoubleOrNull()
                                if (num != null && num > 100.0) "100" else cleaned
                            } else {
                                cleaned
                            }
                            onValueChange(clamped)
                        }
                    },
                    label = { Text(if (isPercent) "Discount Percent (%)" else "Discount Amount ($currency)", fontSize = 12.sp) },
                    placeholder = { Text(if (isPercent) "e.g. 10" else "e.g. 50") },
                    trailingIcon = {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(BurnishedGold.copy(alpha = 0.18f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isPercent) "%" else currency,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = NavyObsidian
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_input")
                )
            }

            // Quick preset chips
            val presets = if (isPercent) listOf("5", "10", "15", "20", "25") else listOf("20", "50", "100", "150", "200")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { preset ->
                    val active = discountValueStr == preset
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) NavyObsidian else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, if (active) BurnishedGold else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .height(34.dp)
                            .clickable { onValueChange(preset) }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isPercent) "$preset%" else "$currency $preset",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else NavyObsidian
                            )
                        }
                    }
                }
            }
        }
    }
}

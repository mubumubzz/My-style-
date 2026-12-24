package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.VisualModelOption
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.GoldDark
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.NavySlate

/** Crisp white rounded dropdown matching the website screenshots */
@Composable
fun AtelierDropdown(
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    prefix: String = ""
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clickable { expanded = true },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (prefix.isNotEmpty()) "$prefix$value" else value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = "Select option",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}

/** Arabic / Emirati visual collar & work cards matching screenshot 3 */
@Composable
fun EmiratiWorkVisualCards(
    selectedWorks: List<String>,
    onToggleWork: (String) -> Unit
) {
    data class CardSpec(val value: String, val label: String, val ar: String, val iconType: String)
    val items = listOf(
        CardSpec("Clean No Work (سادة بدون)", "None (Plain)", "بدون", "none"),
        CardSpec("Thabit (ثابت)", "Thabit", "ثابت", "thabit"),
        CardSpec("Mutharraqoon (مطرقون)", "Mutharraq", "مطرق", "mutharraq"),
        CardSpec("Tarboosha (طربوشة)", "Tarboosha", "طربوشة", "tarboosha"),
        CardSpec("Tawthoon (تاوتون)", "Tawthoon", "تاوتون", "tawthoon"),
        CardSpec("Farkha (فروخة)", "Farkha", "فروخة", "farkha"),
        CardSpec("Hand Tatreez (تطريز يدوي)", "Tatreez", "تطريز", "tatreez"),
        CardSpec("Talli / Zari (تلي / زري)", "Talli / Zari", "تلي / زري", "talli")
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.forEach { card ->
            val selected = if (card.iconType == "none") {
                selectedWorks.isEmpty() || selectedWorks.contains(card.value)
            } else {
                selectedWorks.contains(card.value)
            }
            Surface(
                modifier = Modifier
                    .width(122.dp)
                    .clickable { onToggleWork(card.value) },
                shape = RoundedCornerShape(16.dp),
                color = if (selected) NavyObsidian else MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) BurnishedGold else MaterialTheme.colorScheme.outline
                )
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) NavySlate else Color(0xFFFAF8F3))
                    ) {
                        Canvas(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                            drawEmiratiNeckIcon(card.iconType, selected)
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (selected) BurnishedGold else Color.Transparent)
                                .border(1.dp, if (selected) BurnishedGold else Color(0xFFCBD5E1), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = NavyObsidian, modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            card.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            card.ar,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) BurnishedGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawEmiratiNeckIcon(type: String, selected: Boolean) {
    val cx = size.width / 2f
    val strokeColor = if (selected) Color(0xFFCBD5E1) else NavyObsidian
    val gold = Color(0xFFC5A059)

    // Neckline base arc
    val neckPath = Path().apply {
        moveTo(cx - 28f, size.height * 0.22f)
        lineTo(cx - 12f, size.height * 0.30f)
        quadraticTo(cx, size.height * 0.44f, cx + 12f, size.height * 0.30f)
        lineTo(cx + 28f, size.height * 0.22f)
    }
    drawPath(neckPath, strokeColor, style = Stroke(width = 2.2f, cap = StrokeCap.Round))

    when (type) {
        "none" -> {
            drawLine(gold, Offset(cx, size.height * 0.36f), Offset(cx, size.height * 0.80f), strokeWidth = 2f)
            drawLine(gold, Offset(cx + 12f, size.height * 0.42f), Offset(cx - 12f, size.height * 0.78f), strokeWidth = 2.2f)
        }
        "thabit" -> {
            drawLine(gold, Offset(cx, size.height * 0.36f), Offset(cx, size.height * 0.62f), strokeWidth = 3f)
            drawRect(gold.copy(alpha = 0.25f), Offset(cx - 7f, size.height * 0.60f), Size(14f, 18f))
            drawRect(gold, Offset(cx - 7f, size.height * 0.60f), Size(14f, 18f), style = Stroke(2f))
        }
        "mutharraq", "talli" -> {
            val border = Path().apply {
                moveTo(cx - 18f, size.height * 0.28f)
                quadraticTo(cx, size.height * 0.56f, cx + 18f, size.height * 0.28f)
            }
            drawPath(border, gold, style = Stroke(width = 2.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f))))
            drawRect(gold.copy(alpha = 0.18f), Offset(cx - 6f, size.height * 0.42f), Size(12f, 24f))
            drawRect(gold, Offset(cx - 6f, size.height * 0.42f), Size(12f, 24f), style = Stroke(2f))
        }
        "tarboosha", "farkha" -> {
            drawLine(gold, Offset(cx, size.height * 0.36f), Offset(cx, size.height * 0.62f), strokeWidth = 2.5f)
            drawLine(gold, Offset(cx, size.height * 0.38f), Offset(cx - 12f, size.height * 0.72f), strokeWidth = 2f)
            drawCircle(gold, 5f, Offset(cx - 12f, size.height * 0.76f))
        }
        else -> {
            drawLine(gold, Offset(cx, size.height * 0.36f), Offset(cx, size.height * 0.80f), strokeWidth = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 3f)))
        }
    }
}

/** 2-column Button / Zip Type cards matching screenshot 3 exactly */
@Composable
fun ButtonZipVisualGrid(
    selectedType: String,
    onSelect: (String) -> Unit
) {
    data class BtnSpec(val value: String, val label: String, val ar: String, val iconType: String)
    val options = listOf(
        BtnSpec("None (بدون أزرار)", "None", "بدون", "none"),
        BtnSpec("Press Button (طقطق)", "Press", "طقطق", "press"),
        BtnSpec("Saada Button (زر سادة)", "Saada", "زر سادة", "saada"),
        BtnSpec("Dori Button (عروة / خيط)", "Dori", "عروة", "dori"),
        BtnSpec("Zip / Chain (سحاب / تشين)", "Zip / Chain", "سحاب / تشين", "zip"),
        BtnSpec("Both (Press + Dori)", "Both", "الاثنين", "both")
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { opt ->
                    val selected = selectedType == opt.value
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelect(opt.value) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) NavyObsidian else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) BurnishedGold else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) NavySlate else Color(0xFFFAF8F3)),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(30.dp)) {
                                    drawButtonTypeIcon(opt.iconType, selected)
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    opt.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    opt.ar,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) BurnishedGold else Color.Transparent)
                                    .border(1.dp, if (selected) BurnishedGold else Color(0xFFCBD5E1), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = NavyObsidian, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawButtonTypeIcon(type: String, selected: Boolean) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val gold = Color(0xFFC5A059)
    val soft = if (selected) Color.White else NavyObsidian
    when (type) {
        "none" -> {
            drawCircle(gold, radius = size.minDimension * 0.36f, style = Stroke(2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))))
            drawLine(gold, Offset(cx - 10f, cy + 10f), Offset(cx + 10f, cy - 10f), strokeWidth = 2f)
        }
        "press" -> {
            drawCircle(gold, radius = size.minDimension * 0.36f, style = Stroke(2.2f))
            drawCircle(gold, radius = size.minDimension * 0.18f, style = Stroke(2f))
            drawCircle(soft, radius = 3f)
        }
        "saada" -> {
            drawCircle(gold, radius = size.minDimension * 0.36f, style = Stroke(2.2f))
            drawCircle(gold, radius = 2.5f, center = Offset(cx - 5f, cy))
            drawCircle(gold, radius = 2.5f, center = Offset(cx + 5f, cy))
        }
        "dori" -> {
            val loop = Path().apply {
                moveTo(cx - 11f, cy)
                quadraticTo(cx, cy - 12f, cx + 11f, cy)
                quadraticTo(cx, cy + 12f, cx - 11f, cy)
            }
            drawPath(loop, gold, style = Stroke(2.2f))
            drawCircle(gold, radius = 4f, center = Offset(cx + 2f, cy))
        }
        "zip" -> {
            drawLine(gold, Offset(cx, 4f), Offset(cx, size.height - 4f), strokeWidth = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 3f)))
            drawRoundRect(gold, Offset(cx - 5f, 6f), Size(10f, 12f), CornerRadius(3f, 3f))
        }
        "both" -> {
            drawCircle(gold, radius = 6f, center = Offset(cx - 6f, cy - 6f), style = Stroke(2f))
            drawCircle(soft, radius = 2f, center = Offset(cx - 6f, cy - 6f))
            val loop = Path().apply {
                moveTo(cx - 2f, cy + 7f)
                quadraticTo(cx + 6f, cy - 1f, cx + 12f, cy + 7f)
                quadraticTo(cx + 6f, cy + 15f, cx - 2f, cy + 7f)
            }
            drawPath(loop, gold, style = Stroke(2f))
        }
    }
}

/** Visual picker row for Kuwaiti collars using real photos from the repo */
@Composable
fun VisualOptionRow(
    options: List<VisualModelOption>,
    selectedValue: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { opt ->
            val selected = selectedValue == opt.value
            Surface(
                modifier = Modifier
                    .width(108.dp)
                    .clickable { onSelect(opt.value) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) NavyObsidian else MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(
                    if (selected) 2.dp else 1.dp,
                    if (selected) BurnishedGold else MaterialTheme.colorScheme.outline
                )
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (opt.photoRes != null) {
                        Image(
                            painter = painterResource(opt.photoRes),
                            contentDescription = opt.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Text(
                        opt.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        opt.labelAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) BurnishedGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

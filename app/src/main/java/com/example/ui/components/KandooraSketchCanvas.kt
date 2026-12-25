package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AtelierConstants
import com.example.data.SketchPoint
import com.example.data.SketchStroke
import com.example.ui.theme.BurnishedGold

private val PEN_COLORS = listOf(
    0xFF0F172AL to "Ink",
    0xFF9A742EL to "Gold",
    0xFF1D4ED8L to "Blue",
    0xFFDC2626L to "Red"
)

@Composable
fun KandooraSketchCanvas(
    guide: String,
    strokes: List<SketchStroke>,
    onGuideChange: (String) -> Unit,
    onStrokesChange: (List<SketchStroke>) -> Unit,
    readOnly: Boolean = false,
    canvasHeightDp: Int = if (readOnly) 180 else 240,
    modifier: Modifier = Modifier
) {
    var penColor by remember { mutableStateOf(0xFF0F172AL) }
    var isEraser by remember { mutableStateOf(false) }
    val activePoints = remember { mutableStateListOf<SketchPoint>() }

    Column(modifier = modifier.fillMaxWidth()) {
        if (!readOnly) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AtelierConstants.SKETCH_GUIDES.forEach { (key, label) ->
                    SelectChip(
                        label = label,
                        selected = guide == key,
                        onClick = { onGuideChange(key) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PEN_COLORS.forEach { (hex, label) ->
                        val selected = !isEraser && penColor == hex
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) BurnishedGold else Color.LightGray,
                                    shape = CircleShape
                                )
                                .clickable {
                                    penColor = hex
                                    isEraser = false
                                }
                                .testTag("pen_color_$label")
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isEraser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (isEraser) BurnishedGold else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.clickable { isEraser = !isEraser }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CleaningServices, contentDescription = "Eraser", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Erase", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Row {
                    IconButton(
                        onClick = {
                            if (strokes.isNotEmpty()) onStrokesChange(strokes.dropLast(1))
                        },
                        enabled = strokes.isNotEmpty()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo stroke")
                    }
                    IconButton(
                        onClick = { onStrokesChange(emptyList()) },
                        enabled = strokes.isNotEmpty()
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Clear sketch")
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(canvasHeightDp.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFFFFEFB))
                .border(1.dp, Color(0xFFD9D1C0), RoundedCornerShape(14.dp))
                .then(
                    if (!readOnly) {
                        Modifier.pointerInput(guide, penColor, isEraser, strokes) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    activePoints.clear()
                                    activePoints.add(
                                        SketchPoint(
                                            (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                            (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        )
                                    )
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val p = change.position
                                    activePoints.add(
                                        SketchPoint(
                                            (p.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                            (p.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        )
                                    )
                                },
                                onDragEnd = {
                                    if (activePoints.size >= 2) {
                                        onStrokesChange(
                                            strokes + SketchStroke(
                                                points = activePoints.toList(),
                                                colorHex = if (isEraser) 0xFFFFFEFB else penColor,
                                                width = if (isEraser) 18f else 5f,
                                                isEraser = isEraser
                                            )
                                        )
                                    }
                                    activePoints.clear()
                                }
                            )
                        }
                    } else Modifier
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawGuideGrid()
                drawGarmentGuide(guide)
                strokes.forEach { stroke ->
                    drawSketchPath(stroke.points, Color(stroke.colorHex), stroke.width)
                }
                if (activePoints.size >= 2) {
                    drawSketchPath(
                        activePoints.toList(),
                        Color(if (isEraser) 0xFFFFFEFB else penColor),
                        if (isEraser) 18f else 5f
                    )
                }
            }
            if (strokes.isEmpty() && !readOnly) {
                Text(
                    text = "Draw tailor notes directly on the kandoora pattern",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawGuideGrid() {
    val gridColor = Color(0xFFF1ECE1)
    val step = 32f
    var x = 0f
    while (x < size.width) {
        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += step
    }
    var y = 0f
    while (y < size.height) {
        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += step
    }
}

private fun DrawScope.drawGarmentGuide(guide: String) {
    val line = Color(0xFF94A3B8)
    val gold = Color(0xFFC5A059)
    val cx = size.width / 2f
    val w = size.width
    val h = size.height
    when (guide) {
        "POCKET_ONLY" -> {
            // Large clean chest pocket guide with top stitch and flap/pen guide
            val px = cx - w * 0.23f
            val py = h * 0.16f
            val pw = w * 0.46f
            val ph = h * 0.66f
            val pocket = Path().apply {
                moveTo(px, py)
                lineTo(px + pw, py)
                lineTo(px + pw, py + ph * 0.78f)
                quadraticTo(px + pw, py + ph, cx, py + ph)
                quadraticTo(px, py + ph, px, py + ph * 0.78f)
                close()
            }
            drawPath(pocket, line, style = Stroke(width = 3.5f))
            // Inner stitch guide line
            drawLine(gold, Offset(px + 10f, py + ph * 0.16f), Offset(px + pw - 10f, py + ph * 0.16f), strokeWidth = 2.5f)
            // Center vertical reference dot for custom V-point / flap / pen slot
            drawLine(
                gold.copy(alpha = 0.45f),
                Offset(cx, py + 8f),
                Offset(cx, py + ph - 8f),
                strokeWidth = 1.5f
            )
            // Optional pen pocket hint on left edge
            drawLine(
                line.copy(alpha = 0.45f),
                Offset(px + pw * 0.24f, py + ph * 0.16f),
                Offset(px + pw * 0.24f, py + ph * 0.72f),
                strokeWidth = 1.5f
            )
        }
        "EMIRATI_FRONT" -> {
            // Silhouette of collarless Emirati kandoora
            val path = Path().apply {
                moveTo(cx - w * 0.14f, h * 0.12f)
                quadraticTo(cx, h * 0.24f, cx + w * 0.14f, h * 0.12f)
                lineTo(cx + w * 0.36f, h * 0.22f)
                lineTo(cx + w * 0.42f, h * 0.50f)
                lineTo(cx + w * 0.31f, h * 0.53f)
                lineTo(cx + w * 0.25f, h * 0.34f)
                lineTo(cx + w * 0.28f, h * 0.90f)
                lineTo(cx - w * 0.28f, h * 0.90f)
                lineTo(cx - w * 0.25f, h * 0.34f)
                lineTo(cx - w * 0.31f, h * 0.53f)
                lineTo(cx - w * 0.42f, h * 0.50f)
                lineTo(cx - w * 0.36f, h * 0.22f)
                close()
            }
            drawPath(path, line, style = Stroke(width = 3f))
            // Placket + hanging tarboosha
            drawLine(gold, Offset(cx, h * 0.18f), Offset(cx, h * 0.48f), strokeWidth = 3f)
            drawLine(gold, Offset(cx, h * 0.22f), Offset(cx - w * 0.05f, h * 0.44f), strokeWidth = 2.5f)
            drawCircle(gold, radius = 6f, center = Offset(cx - w * 0.05f, h * 0.455f))
        }
        "SAUDI_COLLAR" -> {
            // Upright band collar & chest pocket
            drawRoundRect(
                color = line,
                topLeft = Offset(cx - w * 0.20f, h * 0.12f),
                size = Size(w * 0.40f, h * 0.15f),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = 3.5f)
            )
            drawCircle(gold, radius = 6f, center = Offset(cx + w * 0.05f, h * 0.195f))
            drawCircle(gold, radius = 6f, center = Offset(cx + w * 0.11f, h * 0.195f))
            // Placket
            drawRect(
                color = line,
                topLeft = Offset(cx - w * 0.045f, h * 0.27f),
                size = Size(w * 0.09f, h * 0.58f),
                style = Stroke(width = 3f)
            )
            // Chest pocket
            val pocket = Path().apply {
                moveTo(cx + w * 0.14f, h * 0.42f)
                lineTo(cx + w * 0.30f, h * 0.42f)
                lineTo(cx + w * 0.30f, h * 0.62f)
                lineTo(cx + w * 0.22f, h * 0.68f)
                lineTo(cx + w * 0.14f, h * 0.62f)
                close()
            }
            drawPath(pocket, gold, style = Stroke(width = 3f))
        }
        "OMANI_NECK" -> {
            // Omani round embroidered neckline + side farkha
            drawArc(
                color = line,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - w * 0.22f, h * 0.06f),
                size = Size(w * 0.44f, h * 0.34f),
                style = Stroke(width = 3.5f)
            )
            drawArc(
                color = gold,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - w * 0.26f, h * 0.04f),
                size = Size(w * 0.52f, h * 0.42f),
                style = Stroke(width = 2.5f)
            )
            drawLine(gold, Offset(cx, h * 0.40f), Offset(cx, h * 0.86f), strokeWidth = 4f)
            drawLine(gold, Offset(cx - w * 0.12f, h * 0.24f), Offset(cx - w * 0.24f, h * 0.58f), strokeWidth = 3f)
            drawCircle(gold, radius = 8f, center = Offset(cx - w * 0.24f, h * 0.60f))
        }
        "CUFF_POCKET" -> {
            // Cuff outline on left, pocket outline on right
            drawRoundRect(
                color = line,
                topLeft = Offset(w * 0.10f, h * 0.28f),
                size = Size(w * 0.32f, h * 0.42f),
                cornerRadius = CornerRadius(14f, 14f),
                style = Stroke(width = 3f)
            )
            drawLine(gold, Offset(w * 0.10f, h * 0.56f), Offset(w * 0.42f, h * 0.56f), strokeWidth = 2.5f)
            drawCircle(gold, radius = 7f, center = Offset(w * 0.26f, h * 0.63f))
            drawRoundRect(
                color = line,
                topLeft = Offset(w * 0.58f, h * 0.25f),
                size = Size(w * 0.30f, h * 0.48f),
                cornerRadius = CornerRadius(16f, 16f),
                style = Stroke(width = 3f)
            )
            drawLine(gold, Offset(w * 0.62f, h * 0.33f), Offset(w * 0.84f, h * 0.33f), strokeWidth = 3f)
        }
    }
}

private fun DrawScope.drawSketchPath(points: List<SketchPoint>, color: Color, width: Float) {
    if (points.size < 2) return
    val path = Path().apply {
        moveTo(points[0].x * size.width, points[0].y * size.height)
        for (i in 1 until points.size) {
            lineTo(points[i].x * size.width, points[i].y * size.height)
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

@Composable
fun SimpleBarcode(code: String, modifier: Modifier = Modifier) {
    val safeCode = code.ifBlank { "890200101" }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(Color.White)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            val totalBars = safeCode.length * 4 + 8
            val unit = size.width / totalBars.coerceAtLeast(1)
            var x = unit * 2
            safeCode.forEachIndexed { idx, ch ->
                val v = ch.code
                val w1 = if (v % 2 == 0) unit * 1.4f else unit * 0.8f
                val w2 = if ((v + idx) % 3 == 0) unit * 1.6f else unit * 0.7f
                drawRect(Color.Black, topLeft = Offset(x, 0f), size = Size(w1, size.height))
                x += w1 + unit * 0.9f
                if (x + w2 < size.width) {
                    drawRect(Color.Black, topLeft = Offset(x, 0f), size = Size(w2, size.height))
                    x += w2 + unit * 0.8f
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        MonoText(text = safeCode, fontSize = 11, color = Color(0xFF334155))
    }
}

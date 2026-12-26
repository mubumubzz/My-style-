package com.example.ui.components

import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AtelierConstants
import com.example.data.SketchStroke
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.GoldDark
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NavyObsidian

/**
 * Shared exact vector renderer for all 16 hand-drawn Kuwaiti pocket styles.
 * Draws identically on Jetpack Compose Canvas AND Android PDF Canvas so
 * Bespoke Order, Tailor KOT, Print Preview, and real PDF prints match 100%.
 */
object PocketVectorDrawing {
    private val NAVY_INT = AndroidColor.parseColor("#0F172A")
    private val GOLD_INT = AndroidColor.parseColor("#B0883D")
    private val LIGHT_INK_INT = AndroidColor.parseColor("#E2E8F0")
    private val LIGHT_GOLD_INT = AndroidColor.parseColor("#E5C987")

    fun drawOnCompose(scope: DrawScope, shape: String, darkBg: Boolean = false) {
        val c = scope.drawContext.canvas.nativeCanvas
        drawOnAndroidCanvas(
            c = c,
            shape = shape,
            left = 0f,
            top = 0f,
            width = scope.size.width,
            height = scope.size.height,
            darkBg = darkBg
        )
    }

    fun drawOnAndroidCanvas(
        c: AndroidCanvas,
        shape: String,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        darkBg: Boolean = false
    ) {
        val pad = minOf(width, height) * 0.14f
        val boxW = width - pad * 2f
        val boxH = height - pad * 2f
        val pw = minOf(boxW * 0.78f, boxH * 0.80f)
        val ph = pw * 1.12f
        val x0 = left + (width - pw) / 2f
        val y0 = top + (height - ph) / 2f
        val x1 = x0 + pw
        val y1 = y0 + ph
        val bandY = y0 + ph * 0.23f
        val cx = (x0 + x1) / 2f

        val strokeW = maxOf(1.6f, pw * 0.048f)
        val detailW = maxOf(1.2f, pw * 0.036f)
        val mainColor = if (darkBg) LIGHT_INK_INT else NAVY_INT
        val accentColor = if (darkBg) LIGHT_GOLD_INT else GOLD_INT

        val pMain = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = mainColor
            style = AndroidPaint.Style.STROKE
            this.strokeWidth = strokeW
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
        val pDetail = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = AndroidPaint.Style.STROKE
            this.strokeWidth = detailW
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
        val pFillDot = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = AndroidPaint.Style.FILL
        }

        // Helper: clip to rectangular pocket body below bandY
        fun drawClippedRectBody(block: () -> Unit) {
            val save = c.save()
            val clip = AndroidPath().apply { addRect(x0, bandY, x1, y1, AndroidPath.Direction.CW) }
            c.clipPath(clip)
            block()
            c.restoreToCount(save)
        }

        fun drawRectOutlineWithBand() {
            c.drawRect(x0, y0, x1, y1, pMain)
            c.drawLine(x0, bandY, x1, bandY, pMain)
        }

        when (shape) {
            // R1-1: Straight pocket + top band + single narrow vertical center strip (slightly right)
            "p_r1_1" -> {
                drawRectOutlineWithBand()
                val sx = cx + pw * 0.04f
                val g = pw * 0.09f
                c.drawLine(sx - g / 2f, bandY, sx - g / 2f, y1, pDetail)
                c.drawLine(sx + g / 2f, bandY, sx + g / 2f, y1, pDetail)
            }

            // R1-2: Straight pocket + top band + double vertical center band
            "p_r1_2" -> {
                drawRectOutlineWithBand()
                val g = pw * 0.08f
                c.drawLine(cx - g * 1.5f, bandY, cx - g * 1.5f, y1, pDetail)
                c.drawLine(cx - g * 0.5f, bandY, cx - g * 0.5f, y1, pDetail)
                c.drawLine(cx + g * 0.5f, bandY, cx + g * 0.5f, y1, pDetail)
                c.drawLine(cx + g * 1.5f, bandY, cx + g * 1.5f, y1, pDetail)
            }

            // R1-3: Curved upper arch rising left->right + vertical double line on right half
            "p_r1_3" -> {
                drawRectOutlineWithBand()
                drawClippedRectBody {
                    val arch = AndroidPath().apply {
                        moveTo(x0, bandY + ph * 0.24f)
                        quadTo(x0 + pw * 0.28f, bandY + ph * 0.02f, x1, bandY + ph * 0.01f)
                    }
                    c.drawPath(arch, pMain)
                    val rx = x0 + pw * 0.68f
                    val g = pw * 0.075f
                    c.drawLine(rx - g * 1.4f, bandY + ph * 0.03f, rx - g * 1.4f, y1, pDetail)
                    c.drawLine(rx - g * 0.3f, bandY + ph * 0.02f, rx - g * 0.3f, y1, pDetail)
                    c.drawLine(rx + g * 0.8f, bandY + ph * 0.01f, rx + g * 0.8f, y1, pDetail)
                }
            }

            // R1-4: Curved upper arch rising left->right + slanted center double-line strip
            "p_r1_4" -> {
                drawRectOutlineWithBand()
                drawClippedRectBody {
                    val arch = AndroidPath().apply {
                        moveTo(x0, bandY + ph * 0.28f)
                        quadTo(x0 + pw * 0.25f, bandY + ph * 0.03f, x1, bandY + ph * 0.02f)
                    }
                    c.drawPath(arch, pMain)
                    val g = pw * 0.095f
                    c.drawLine(x0 + pw * 0.56f, bandY + ph * 0.04f, x0 + pw * 0.40f, y1, pDetail)
                    c.drawLine(x0 + pw * 0.56f + g, bandY + ph * 0.04f, x0 + pw * 0.40f + g, y1, pDetail)
                }
            }

            // R1-5: Kuwaiti Round U-bottom + straight top band + tiny stitch dot on left
            "p_r1_5" -> {
                val uPath = AndroidPath().apply {
                    moveTo(x0 + pw * 0.04f, y0)
                    lineTo(x1 - pw * 0.04f, y0)
                    lineTo(x1 - pw * 0.04f, y0 + ph * 0.56f)
                    quadTo(x1 - pw * 0.04f, y1, cx, y1)
                    quadTo(x0 + pw * 0.04f, y1, x0 + pw * 0.04f, y0 + ph * 0.56f)
                    close()
                }
                c.drawPath(uPath, pMain)
                c.drawLine(x0 + pw * 0.04f, bandY, x1 - pw * 0.04f, bandY, pMain)
                c.drawCircle(x0 + pw * 0.26f, bandY + ph * 0.09f, maxOf(1.6f, pw * 0.045f), pFillDot)
            }

            // R1-6: Straight pocket + top band + single vertical strip on left side
            "p_r1_6" -> {
                drawRectOutlineWithBand()
                val lx = x0 + pw * 0.28f
                val g = pw * 0.09f
                c.drawLine(lx - g / 2f, bandY, lx - g / 2f, y1, pDetail)
                c.drawLine(lx + g / 2f, bandY, lx + g / 2f, y1, pDetail)
            }

            // R2-1: Square pocket + dipping wave/M V-point top lip
            "p_r2_1" -> {
                c.drawRect(x0, y0, x1, y1, pMain)
                val wave = AndroidPath().apply {
                    moveTo(x0, y0 + ph * 0.20f)
                    cubicTo(
                        x0 + pw * 0.25f, y0 + ph * 0.14f,
                        cx - pw * 0.10f, y0 + ph * 0.34f,
                        cx, y0 + ph * 0.42f
                    )
                    cubicTo(
                        cx + pw * 0.10f, y0 + ph * 0.34f,
                        x1 - pw * 0.25f, y0 + ph * 0.14f,
                        x1, y0 + ph * 0.20f
                    )
                }
                c.drawPath(wave, pDetail)
            }

            // R2-2: Square pocket + deep rounded U-curve top arch + center vertical strip
            "p_r2_2" -> {
                c.drawRect(x0, y0, x1, y1, pMain)
                val uTopY = y0 + ph * 0.06f
                val uBotY = y0 + ph * 0.40f
                val arch = AndroidPath().apply {
                    moveTo(x0, uTopY)
                    quadTo(x0 + pw * 0.06f, uBotY, cx, uBotY)
                    quadTo(x1 - pw * 0.06f, uBotY, x1, uTopY)
                }
                c.drawPath(arch, pMain)
                val g = pw * 0.09f
                c.drawLine(cx - g / 2f, uBotY, cx - g / 2f, y1, pDetail)
                c.drawLine(cx + g / 2f, uBotY, cx + g / 2f, y1, pDetail)
            }

            // R2-3: Straight pocket + top band + centered crisp narrow double-line strip
            "p_r2_3" -> {
                drawRectOutlineWithBand()
                val g = pw * 0.09f
                c.drawLine(cx - g / 2f, bandY, cx - g / 2f, y1, pDetail)
                c.drawLine(cx + g / 2f, bandY, cx + g / 2f, y1, pDetail)
            }

            // R2-4: Straight top band + gentle arch + center slanted double-line leaning left
            "p_r2_4" -> {
                drawRectOutlineWithBand()
                drawClippedRectBody {
                    val arch = AndroidPath().apply {
                        moveTo(x0, bandY + ph * 0.18f)
                        quadTo(cx, bandY + ph * 0.01f, x1, bandY + ph * 0.05f)
                    }
                    c.drawPath(arch, pMain)
                    val g = pw * 0.095f
                    c.drawLine(cx + pw * 0.05f, bandY + ph * 0.05f, cx - pw * 0.09f, y1, pDetail)
                    c.drawLine(cx + pw * 0.05f + g, bandY + ph * 0.05f, cx - pw * 0.09f + g, y1, pDetail)
                }
            }

            // R2-5: Straight top band + curved upper arch + double diagonal cross stripes
            "p_r2_5" -> {
                drawRectOutlineWithBand()
                drawClippedRectBody {
                    val arch = AndroidPath().apply {
                        moveTo(x0, bandY + ph * 0.25f)
                        quadTo(cx * 0.96f, bandY + ph * 0.02f, x1, bandY + ph * 0.03f)
                    }
                    c.drawPath(arch, pMain)
                    c.drawLine(x1 - pw * 0.16f, bandY + ph * 0.05f, x0, y1 - ph * 0.12f, pDetail)
                    c.drawLine(x1, bandY + ph * 0.10f, x0 + pw * 0.12f, y1, pDetail)
                    c.drawLine(x1, bandY + ph * 0.24f, x0 + pw * 0.28f, y1, pDetail)
                }
            }

            // R3-1: Straight top band + single diagonal cross stripe top-right -> bottom-left
            "p_r3_1" -> {
                drawRectOutlineWithBand()
                drawClippedRectBody {
                    val d = pw * 0.14f
                    c.drawLine(x1 - d * 0.4f, bandY, x0, y1 - d * 0.6f, pDetail)
                    c.drawLine(x1, bandY + d * 0.5f, x0 + d * 0.5f, y1, pDetail)
                }
            }

            // R3-2: Straight top band + double diagonal cross stripes top-right -> bottom-left
            "p_r3_2" -> {
                drawRectOutlineWithBand()
                drawClippedRectBody {
                    c.drawLine(x1 - pw * 0.18f, bandY, x0, y1 - ph * 0.18f, pDetail)
                    c.drawLine(x1, bandY + ph * 0.04f, x0 + pw * 0.08f, y1, pDetail)
                    c.drawLine(x1, bandY + ph * 0.18f, x0 + pw * 0.26f, y1, pDetail)
                }
            }

            // R3-3: Straight pocket + bottom-right corner steep double slant
            "p_r3_3" -> {
                drawRectOutlineWithBand()
                drawClippedRectBody {
                    c.drawLine(x1, bandY + ph * 0.28f, cx - pw * 0.02f, y1, pDetail)
                    c.drawLine(x1, bandY + ph * 0.42f, cx + pw * 0.14f, y1, pDetail)
                    c.drawLine(x1, bandY + ph * 0.54f, x1 - pw * 0.20f, y1, pDetail)
                }
            }

            // R3-4: Straight pocket + upper-left corner steep double slant
            "p_r3_4" -> {
                drawRectOutlineWithBand()
                drawClippedRectBody {
                    c.drawLine(x0 + pw * 0.36f, bandY, x0, bandY + ph * 0.38f, pDetail)
                    c.drawLine(x0 + pw * 0.52f, bandY, x0, bandY + ph * 0.54f, pDetail)
                }
            }

            // R3-5: Classic Plain Straight pocket (horizontal top band only)
            else -> {
                drawRectOutlineWithBand()
            }
        }
    }

    /** Renders saved freehand sketch strokes cleanly on an Android PDF Canvas. */
    fun drawSketchStrokesOnAndroidCanvas(
        c: AndroidCanvas,
        strokes: List<SketchStroke>,
        isPocketGuide: Boolean,
        left: Float,
        top: Float,
        width: Float,
        height: Float
    ) {
        c.drawRoundRect(
            RectF(left, top, left + width, top + height),
            8f,
            8f,
            AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#FFFEFB")
                style = AndroidPaint.Style.FILL
            }
        )
        c.drawRoundRect(
            RectF(left, top, left + width, top + height),
            8f,
            8f,
            AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#D9D1C0")
                style = AndroidPaint.Style.STROKE
                strokeWidth = 1.2f
            }
        )
        if (isPocketGuide) {
            val gp = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#CBD5E1")
                style = AndroidPaint.Style.STROKE
                strokeWidth = 1.4f
            }
            val cx = left + width / 2f
            val px = cx - width * 0.23f
            val py = top + height * 0.16f
            val pw = width * 0.46f
            val ph = height * 0.66f
            val outline = AndroidPath().apply {
                moveTo(px, py)
                lineTo(px + pw, py)
                lineTo(px + pw, py + ph * 0.78f)
                quadTo(px + pw, py + ph, cx, py + ph)
                quadTo(px, py + ph, px, py + ph * 0.78f)
                close()
            }
            c.drawPath(outline, gp)
            c.drawLine(px + 4f, py + ph * 0.16f, px + pw - 4f, py + ph * 0.16f, gp)
        }
        strokes.forEach { stroke ->
            if (stroke.points.size < 2) return@forEach
            val path = AndroidPath().apply {
                moveTo(left + stroke.points[0].x * width, top + stroke.points[0].y * height)
                for (i in 1 until stroke.points.size) {
                    lineTo(left + stroke.points[i].x * width, top + stroke.points[i].y * height)
                }
            }
            val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = stroke.colorHex.toInt()
                style = AndroidPaint.Style.STROKE
                strokeWidth = maxOf(1.2f, stroke.width * 0.45f)
                strokeCap = AndroidPaint.Cap.ROUND
                strokeJoin = AndroidPaint.Join.ROUND
            }
            c.drawPath(path, paint)
        }
    }
}

/** Compact visual badge showing the selected Chest Pocket drawing + label (used on KOT & Print Preview) */
@Composable
fun SelectedChestPocketCard(
    chestPocketValue: String,
    modifier: Modifier = Modifier,
    labelPrefix: String = ""
) {
    val opt = AtelierConstants.chestPocketOptionForValue(chestPocketValue)
    val modelNo = AtelierConstants.chestPocketModelNumber(chestPocketValue)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFFAF8F3),
        border = BorderStroke(1.2.dp, Color(0xFFD9D1C0))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    PocketVectorDrawing.drawOnCompose(this, opt.shape, darkBg = false)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = NavyObsidian
                    ) {
                        Text(
                            "MODEL $modelNo",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = BurnishedGold
                        )
                    }
                    Text("${labelPrefix}CHEST POCKET · جيب الصدر", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = GoldDark)
                }
                Text("Model $modelNo · ${opt.label}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                Text(opt.labelAr, fontSize = 11.sp, color = MutedSlate)
            }
        }
    }
}

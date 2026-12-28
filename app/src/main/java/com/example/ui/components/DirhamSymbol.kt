package com.example.ui.components

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import java.util.Locale

/**
 * Official Central Bank of the UAE (2025) Dirham currency symbol.
 * Monochrome D-shape with two centered horizontal parallel bars, no gradients/shadows.
 */
@Composable
fun DirhamSymbol(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tint: Color = Color.Unspecified
) {
    Image(
        painter = painterResource(id = R.drawable.ic_uae_dirham),
        contentDescription = "AED",
        colorFilter = if (tint != Color.Unspecified) ColorFilter.tint(tint) else null,
        modifier = modifier.size(size)
    )
}

/**
 * Renders a monetary amount using the official CBUAE UAE Dirham symbol
 * placed directly to the left of the numeric value (per CBUAE LTR guidelines).
 */
@Composable
fun DirhamAmountText(
    amount: Double,
    modifier: Modifier = Modifier,
    currency: String = "AED",
    decimals: Int = 2,
    prefix: String = "",
    color: Color = Color.Unspecified,
    fontSize: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    style: TextStyle = LocalTextStyle.current
) {
    val safe = if (amount.isFinite()) amount else 0.0
    val numText = if (decimals <= 0) {
        String.format(Locale.US, "%,.0f", safe)
    } else {
        String.format(Locale.US, "%,.${decimals}f", safe)
    }
    val resolvedSizeSp = when {
        fontSize != androidx.compose.ui.unit.TextUnit.Unspecified -> fontSize.value
        style.fontSize != androidx.compose.ui.unit.TextUnit.Unspecified -> style.fontSize.value
        else -> 14f
    }
    val iconDp = maxOf(12f, resolvedSizeSp * 0.96f).dp
    val resolvedColor = if (color != Color.Unspecified) color else style.color
    val isAed = currency.isBlank() || currency.equals("AED", ignoreCase = true)

    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "$prefix$currency $numText"
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (prefix.isNotEmpty()) {
            Text(
                text = prefix,
                style = style,
                color = resolvedColor,
                fontSize = fontSize,
                fontWeight = fontWeight,
                fontFamily = fontFamily,
                maxLines = 1
            )
        }
        if (isAed) {
            DirhamSymbol(size = iconDp, tint = resolvedColor)
        } else {
            Text(
                text = "$currency ",
                style = style,
                color = resolvedColor,
                fontSize = fontSize,
                fontWeight = fontWeight,
                fontFamily = fontFamily,
                maxLines = 1
            )
        }
        Text(
            text = numText,
            style = style,
            color = resolvedColor,
            fontSize = fontSize,
            fontWeight = fontWeight,
            fontFamily = fontFamily,
            maxLines = 1
        )
    }
}

/** Draws the official CBUAE 2025 Dirham symbol onto an Android PDF Canvas. */
object DirhamCanvasDrawer {
    fun drawSymbol(canvas: Canvas, left: Float, top: Float, size: Float, color: Int) {
        val s = size / 100f
        fun px(x: Float) = left + x * s
        fun py(y: Float) = top + y * s

        val dPath = Path().apply {
            fillType = Path.FillType.EVEN_ODD
            moveTo(px(12.4f), py(10f))
            lineTo(px(43f), py(10f))
            cubicTo(px(72f), py(10f), px(84f), py(26f), px(84f), py(50f))
            cubicTo(px(84f), py(74f), px(72f), py(90f), px(43f), py(90f))
            lineTo(px(12.4f), py(90f))
            cubicTo(px(15.4f), py(86.2f), px(16f), py(80.5f), px(16f), py(74f))
            lineTo(px(16f), py(26f))
            cubicTo(px(16f), py(19.5f), px(15.4f), py(13.8f), px(12.4f), py(10f))
            close()
            moveTo(px(27.6f), py(14.5f))
            lineTo(px(27.6f), py(85.5f))
            lineTo(px(35f), py(85.5f))
            cubicTo(px(60f), py(85.5f), px(70.3f), py(73f), px(70.3f), py(50f))
            cubicTo(px(70.3f), py(27f), px(60f), py(14.5f), px(35f), py(14.5f))
            close()
        }
        fun flutteringBar(yTipL: Float, yTop: Float, yBot: Float, yTipR: Float) = Path().apply {
            moveTo(px(4f), py(yTipL))
            cubicTo(px(5.6f), py(yTop - 0.5f), px(8.2f), py(yTop), px(11.5f), py(yTop))
            lineTo(px(86.8f), py(yTop))
            cubicTo(px(91.5f), py(yTop), px(95.4f), py(yTop + 2f), px(96f), py(yTipR - 3.6f))
            lineTo(px(96f), py(yTipR))
            cubicTo(px(94.5f), py(yBot + 0.4f), px(91.5f), py(yBot), px(87.5f), py(yBot))
            lineTo(px(13f), py(yBot))
            cubicTo(px(7.6f), py(yBot), px(4.2f), py(yBot - 2.6f), px(4f), py(yTipL + 2.9f))
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        canvas.drawPath(dPath, paint)
        canvas.drawPath(flutteringBar(35.9f, 38.3f, 46.0f, 48.0f), paint)
        canvas.drawPath(flutteringBar(51.9f, 54.2f, 61.9f, 63.9f), paint)
    }

    fun measureAmountWidth(
        amount: Double,
        paint: Paint,
        currency: String = "AED",
        prefix: String = "",
        decimals: Int = 2
    ): Float {
        val safe = if (amount.isFinite()) amount else 0.0
        val numStr = if (decimals <= 0) String.format(Locale.US, "%,.0f", safe)
        else String.format(Locale.US, "%,.${decimals}f", safe)
        val isAed = currency.isBlank() || currency.equals("AED", ignoreCase = true)
        val symSize = maxOf(5.5f, paint.textSize * 0.92f)
        val gap = maxOf(1.6f, paint.textSize * 0.16f)
        val pfxW = if (prefix.isNotEmpty()) paint.measureText(prefix) else 0f
        val symW = if (isAed) symSize + gap else paint.measureText("$currency ")
        return pfxW + symW + paint.measureText(numStr)
    }

    /**
     * Draws "[Đ] 150.00" aligned left (at x), right (ending at x), or centered (around x).
     * Matches CBUAE guideline: symbol placed directly left of numeric amount.
     */
    fun drawAmount(
        canvas: Canvas,
        amount: Double,
        x: Float,
        baselineY: Float,
        paint: Paint,
        currency: String = "AED",
        prefix: String = "",
        decimals: Int = 2,
        alignRight: Boolean = false,
        alignCenter: Boolean = false
    ) {
        val safe = if (amount.isFinite()) amount else 0.0
        val numStr = if (decimals <= 0) String.format(Locale.US, "%,.0f", safe)
        else String.format(Locale.US, "%,.${decimals}f", safe)
        val isAed = currency.isBlank() || currency.equals("AED", ignoreCase = true)
        val symSize = maxOf(5.5f, paint.textSize * 0.92f)
        val gap = maxOf(1.6f, paint.textSize * 0.16f)
        val origAlign = paint.textAlign
        paint.textAlign = Paint.Align.LEFT

        val pfxW = if (prefix.isNotEmpty()) paint.measureText(prefix) else 0f
        val symW = if (isAed) symSize + gap else paint.measureText("$currency ")
        val numW = paint.measureText(numStr)
        val totalW = pfxW + symW + numW

        var cursor = when {
            alignCenter -> x - totalW / 2f
            alignRight -> x - totalW
            else -> x
        }
        if (prefix.isNotEmpty()) {
            canvas.drawText(prefix, cursor, baselineY, paint)
            cursor += pfxW
        }
        if (isAed) {
            drawSymbol(canvas, cursor, baselineY - symSize * 0.86f, symSize, paint.color)
            cursor += symSize + gap
        } else {
            canvas.drawText("$currency ", cursor, baselineY, paint)
            cursor += symW
        }
        canvas.drawText(numStr, cursor, baselineY, paint)
        paint.textAlign = origAlign
    }
}

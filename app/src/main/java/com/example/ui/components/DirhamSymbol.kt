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
            moveTo(px(22f), py(12f))
            lineTo(px(52f), py(12f))
            cubicTo(px(73f), py(12f), px(84f), py(28f), px(84f), py(50f))
            cubicTo(px(84f), py(72f), px(73f), py(88f), px(52f), py(88f))
            lineTo(px(22f), py(88f))
            close()
            moveTo(px(35f), py(23f))
            lineTo(px(35f), py(77f))
            lineTo(px(50f), py(77f))
            cubicTo(px(64f), py(77f), px(71f), py(65f), px(71f), py(50f))
            cubicTo(px(71f), py(35f), px(64f), py(23f), px(50f), py(23f))
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        canvas.drawPath(dPath, paint)
        canvas.drawRect(px(6f), py(37f), px(92f), py(45f), paint)
        canvas.drawRect(px(6f), py(55f), px(92f), py(63f), paint)
    }

    /**
     * Draws "[Đ] 150.00" aligned either left (at x) or right (ending at x).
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
        alignRight: Boolean = false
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

        var cursor = if (alignRight) x - totalW else x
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

package com.example.util

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.oned.Code128Writer
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object CodeGenerators {
    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
        val safeContent = content.ifBlank { "MYSTYLE" }
        val hints = mapOf(
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M
        )
        return try {
            val matrix = MultiFormatWriter().encode(
                safeContent,
                BarcodeFormat.QR_CODE,
                sizePx,
                sizePx,
                hints
            )
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(sizePx * sizePx)
            for (y in 0 until sizePx) {
                val offset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[offset + x] = if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE
                }
            }
            bmp.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
            bmp
        } catch (_: Exception) {
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
                eraseColor(AndroidColor.WHITE)
            }
        }
    }

    /**
     * Generates a razor-sharp, thermal-printer-friendly Code-128 bitmap.
     * Uses exact integer module scaling + generous quiet zone + pure #000000 on #FFFFFF
     * so printed bars stay thick, dark, and scan reliably on first try.
     *
     * @param thicknessLevel 1 = Standard, 2 = Bold (default), 3 = Extra Bold Thermal
     */
    fun generateBarcode128Bitmap(
        content: String,
        widthPx: Int = 960,
        heightPx: Int = 220,
        thicknessLevel: Int = 2
    ): Bitmap {
        val safeContent = content
            .filter { it.code in 32..126 }
            .ifBlank { "K-1001" }
        val lvl = thicknessLevel.coerceIn(1, 3)
        return try {
            // Encode exact 1-pixel-per-module binary pattern first for crisp integer scaling
            val moduleMatrix = Code128Writer().encode(
                safeContent,
                BarcodeFormat.CODE_128,
                0,
                1,
                mapOf(EncodeHintType.MARGIN to 0)
            )
            val rawModules = moduleMatrix.width.coerceAtLeast(1)
            val quietModules = when (lvl) {
                3 -> 12
                2 -> 10
                else -> 8
            }
            val totalModules = rawModules + quietModules * 2
            val minModPx = when (lvl) {
                3 -> 6
                2 -> 4
                else -> 3
            }
            val targetModPx = (widthPx / totalModules).coerceAtLeast(minModPx)
            val outW = (totalModules * targetModPx).coerceAtLeast(1)
            val outH = when (lvl) {
                3 -> heightPx.coerceAtLeast(240)
                2 -> heightPx.coerceAtLeast(200)
                else -> heightPx.coerceAtLeast(160)
            }
            val rowPixels = IntArray(outW) { AndroidColor.WHITE }
            val startX = quietModules * targetModPx
            for (mx in 0 until rawModules) {
                if (moduleMatrix.get(mx, 0)) {
                    val bx0 = startX + mx * targetModPx
                    val bx1 = (bx0 + targetModPx).coerceAtMost(outW)
                    for (px in bx0 until bx1) {
                        rowPixels[px] = AndroidColor.BLACK
                    }
                }
            }
            val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val allPixels = IntArray(outW * outH)
            for (y in 0 until outH) {
                System.arraycopy(rowPixels, 0, allPixels, y * outW, outW)
            }
            bmp.setPixels(allPixels, 0, outW, 0, 0, outW, outH)
            bmp
        } catch (_: Exception) {
            // Fallback to ZXing MultiFormatWriter
            try {
                val matrix = MultiFormatWriter().encode(
                    safeContent,
                    BarcodeFormat.CODE_128,
                    widthPx.coerceAtLeast(640),
                    heightPx.coerceAtLeast(180),
                    mapOf(EncodeHintType.MARGIN to 12)
                )
                val w = matrix.width
                val h = matrix.height
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val pixels = IntArray(w * h)
                for (y in 0 until h) {
                    val offset = y * w
                    for (x in 0 until w) {
                        pixels[offset + x] = if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE
                    }
                }
                bmp.setPixels(pixels, 0, w, 0, 0, w, h)
                bmp
            } catch (_: Exception) {
                Bitmap.createBitmap(widthPx.coerceAtLeast(320), heightPx.coerceAtLeast(120), Bitmap.Config.ARGB_8888).apply {
                    eraseColor(AndroidColor.WHITE)
                }
            }
        }
    }
}

@Composable
fun RealQrCodeImage(
    content: String,
    size: Dp = 120.dp,
    modifier: Modifier = Modifier
) {
    val bmp = remember(content) { CodeGenerators.generateQrBitmap(content, 480) }
    Image(
        bitmap = bmp.asImageBitmap(),
        contentDescription = "QR code for $content",
        filterQuality = FilterQuality.None,
        modifier = modifier
            .size(size)
            .background(Color.White)
    )
}

@Composable
fun RealBarcode128Image(
    code: String,
    height: Dp = 60.dp,
    showLabel: Boolean = true,
    thicknessLevel: Int = 2,
    modifier: Modifier = Modifier
) {
    val bmp = remember(code, thicknessLevel) {
        CodeGenerators.generateBarcode128Bitmap(
            content = code,
            widthPx = 960,
            heightPx = 220,
            thicknessLevel = thicknessLevel
        )
    }
    Column(
        modifier = modifier.background(Color.White),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "Barcode for $code",
            contentScale = ContentScale.FillBounds,
            filterQuality = FilterQuality.None,
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = code,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.Black,
                letterSpacing = 1.6.sp
            )
        }
    }
}

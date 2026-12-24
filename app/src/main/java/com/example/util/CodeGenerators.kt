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
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object CodeGenerators {
    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
        val safeContent = content.ifBlank { "MYSTYLE" }
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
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

    fun generateBarcode128Bitmap(content: String, widthPx: Int = 640, heightPx: Int = 180): Bitmap {
        val safeContent = content
            .filter { it.code in 32..126 }
            .ifBlank { "K-1001" }
        val hints = mapOf(EncodeHintType.MARGIN to 4)
        return try {
            val matrix = MultiFormatWriter().encode(
                safeContent,
                BarcodeFormat.CODE_128,
                widthPx,
                heightPx,
                hints
            )
            val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(widthPx * heightPx)
            for (y in 0 until heightPx) {
                val offset = y * widthPx
                for (x in 0 until widthPx) {
                    pixels[offset + x] = if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE
                }
            }
            bmp.setPixels(pixels, 0, widthPx, 0, 0, widthPx, heightPx)
            bmp
        } catch (_: Exception) {
            Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888).apply {
                eraseColor(AndroidColor.WHITE)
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
    val bmp = remember(content) { CodeGenerators.generateQrBitmap(content, 400) }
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
    height: Dp = 52.dp,
    showLabel: Boolean = true,
    modifier: Modifier = Modifier
) {
    val bmp = remember(code) { CodeGenerators.generateBarcode128Bitmap(code, 640, 160) }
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
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                letterSpacing = 1.5.sp
            )
        }
    }
}

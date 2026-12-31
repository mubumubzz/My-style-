package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AtelierConstants
import com.example.data.ShopSettings
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Shared logo helper so a single custom shop logo (saved as compact Base64 data URL
 * inside ShopSettings.logoBase64) renders identically across Android Header, Lock Screen,
 * Print Previews, PDF Prints/Reports, HTML Exports, and Google Sheets Cloud Sync.
 */
object LogoHelper {
    private const val MAX_LOGO_DIM = 220
    private const val MAX_PRODUCT_PHOTO_DIM = 360

    @Volatile
    private var cachedDefaultDataUrl: String? = null

    private val bitmapCache = object : LruCache<String, Bitmap>(48) {}

    private fun cacheKey(raw: String): String =
        "${raw.length}:${raw.hashCode()}:${raw.take(24)}:${raw.takeLast(24)}"

    fun encodePickedLogoToDataUrl(context: Context, uri: Uri): String? {
        return try {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            while (max(bounds.outWidth / sample, bounds.outHeight / sample) > MAX_LOGO_DIM * 2) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts) ?: return null

            val scaled = scaleDownIfNeeded(decoded, MAX_LOGO_DIM)
            val pngOut = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.PNG, 92, pngOut)
            val pngBytes = pngOut.toByteArray()

            // Keep compact for JSON backup & Google Sheets cell chunking (~38KB target max)
            val (finalBytes, mime) = if (pngBytes.size <= 38_000) {
                pngBytes to "image/png"
            } else {
                val jpgOut = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 78, jpgOut)
                jpgOut.toByteArray() to "image/jpeg"
            }
            if (scaled !== decoded) decoded.recycle()
            val b64 = Base64.encodeToString(finalBytes, Base64.NO_WRAP)
            "data:$mime;base64,$b64"
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Compresses a picked product photo into a compact JPEG Base64 data URL
     * (max 360px longest edge) so it syncs reliably in JSON backup & Google Sheets.
     */
    fun encodePickedProductPhotoToDataUrl(context: Context, uri: Uri): String? {
        return try {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            while (max(bounds.outWidth / sample, bounds.outHeight / sample) > MAX_PRODUCT_PHOTO_DIM * 2) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts) ?: return null

            val scaled = scaleDownIfNeeded(decoded, MAX_PRODUCT_PHOTO_DIM)
            val jpgOut = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 78, jpgOut)
            var bytes = jpgOut.toByteArray()
            if (bytes.size > 48_000) {
                val smaller = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 60, smaller)
                bytes = smaller.toByteArray()
            }
            if (scaled !== decoded) decoded.recycle()
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            "data:image/jpeg;base64,$b64"
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Compresses a captured camera Bitmap (e.g. fabric swatch photo) into a compact JPEG data URL.
     */
    fun encodeBitmapToDataUrl(bitmap: Bitmap, maxDim: Int = 280): String? {
        return try {
            val scaled = scaleDownIfNeeded(bitmap, maxDim)
            val jpgOut = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 78, jpgOut)
            var bytes = jpgOut.toByteArray()
            if (bytes.size > 38_000) {
                val smaller = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 58, smaller)
                bytes = smaller.toByteArray()
            }
            if (scaled !== bitmap) scaled.recycle()
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            "data:image/jpeg;base64,$b64"
        } catch (_: Exception) {
            null
        }
    }

    fun decodeLogoBitmap(logoBase64: String): Bitmap? {
        if (logoBase64.isBlank()) return null
        val key = cacheKey(logoBase64)
        bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
        return try {
            val clean = if (logoBase64.contains("base64,")) {
                logoBase64.substringAfter("base64,")
            } else {
                logoBase64
            }.trim()
            if (clean.isEmpty()) return null
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bmp != null) bitmapCache.put(key, bmp)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    fun loadShopLogoBitmap(context: Context, settings: ShopSettings): Bitmap? {
        decodeLogoBitmap(settings.logoBase64)?.let { return it }
        return try {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_my_style_icon)
        } catch (_: Exception) {
            null
        }
    }

    fun defaultIconDataUrl(context: Context): String {
        cachedDefaultDataUrl?.let { return it }
        return try {
            val bmp = BitmapFactory.decodeResource(context.resources, R.drawable.img_my_style_icon)
                ?: return ""
            val scaled = scaleDownIfNeeded(bmp, 160)
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.PNG, 90, out)
            val url = "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (scaled !== bmp) scaled.recycle()
            cachedDefaultDataUrl = url
            url
        } catch (_: Exception) {
            ""
        }
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        val longest = max(w, h)
        if (longest <= maxDim) return src
        val ratio = maxDim.toFloat() / longest.toFloat()
        val nw = (w * ratio).toInt().coerceAtLeast(1)
        val nh = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, nw, nh, true)
    }
}

@Composable
fun ShopLogoImage(
    settings: ShopSettings,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    useFullDefaultLogo: Boolean = false
) {
    val customBitmap = remember(settings.logoBase64) {
        LogoHelper.decodeLogoBitmap(settings.logoBase64)
    }
    if (customBitmap != null) {
        Image(
            bitmap = customBitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(
                if (useFullDefaultLogo) R.drawable.img_my_style_logo else R.drawable.img_my_style_icon
            ),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

@Composable
fun ProductPhotoImage(
    imageBase64: String,
    imageKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val customBitmap = remember(imageBase64) {
        LogoHelper.decodeLogoBitmap(imageBase64)
    }
    if (customBitmap != null) {
        Image(
            bitmap = customBitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(AtelierConstants.drawableForKey(imageKey)),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

/**
 * Displays a fabric color variant's icon: uses the actual captured fabric photo
 * when available, otherwise gracefully falls back to the color swatch hex.
 */
@Composable
fun FabricVariantIcon(
    imageBase64: String,
    colorHex: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    borderColor: Color = Color(0xFF64748B),
    borderWidth: Dp = 1.dp
) {
    val bmp = remember(imageBase64) {
        if (imageBase64.isNotBlank()) LogoHelper.decodeLogoBitmap(imageBase64) else null
    }
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(shape)
                .border(borderWidth, borderColor, shape)
        )
    } else {
        val swatchColor = remember(colorHex) {
            runCatching { Color(android.graphics.Color.parseColor(colorHex.ifBlank { "#FFFFFF" })) }
                .getOrDefault(Color.White)
        }
        Box(
            modifier = modifier
                .clip(shape)
                .background(swatchColor)
                .border(borderWidth, borderColor, shape)
        )
    }
}

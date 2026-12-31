package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Soft drifting ambient glow orbs layered behind the Liquid Crystal frosted UI.
 * Tuned separately for Light (champagne gold, crystal ice-blue, pearl lavender)
 * and Dark (burnished gold, royal sapphire, subtle cyan) modes.
 */
@Composable
fun AmbientLightBackground(
    darkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "ambient_light")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_phase"
    )

    val goldGlow = if (darkTheme) Color(0xFFDFB86B).copy(alpha = 0.24f) else Color(0xFFE7C582).copy(alpha = 0.42f)
    val crystalBlueGlow = if (darkTheme) Color(0xFF3B82F6).copy(alpha = 0.26f) else Color(0xFF93C5FD).copy(alpha = 0.44f)
    val pearlAccentGlow = if (darkTheme) Color(0xFF22D3EE).copy(alpha = 0.16f) else Color(0xFFC4B5FD).copy(alpha = 0.30f)
    val warmLowerGlow = if (darkTheme) Color(0xFF6366F1).copy(alpha = 0.18f) else Color(0xFFFDE68A).copy(alpha = 0.28f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val base = minOf(w, h)
        val dx = sin(phase)
        val dy = cos(phase)

        // Top-right warm champagne gold ambient glow
        val c1 = Offset(w * (0.86f + 0.05f * dx), h * (0.14f + 0.03f * dy))
        val r1 = base * 0.85f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(goldGlow, Color.Transparent),
                center = c1,
                radius = r1
            ),
            radius = r1,
            center = c1
        )

        // Top-left / mid-left cool crystal sapphire glow
        val c2 = Offset(w * (0.12f - 0.05f * dy), h * (0.34f + 0.04f * dx))
        val r2 = base * 0.92f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(crystalBlueGlow, Color.Transparent),
                center = c2,
                radius = r2
            ),
            radius = r2,
            center = c2
        )

        // Lower-right soft cyan / pearl lavender glow
        val c3 = Offset(w * (0.78f - 0.04f * dx), h * (0.78f - 0.04f * dy))
        val r3 = base * 0.88f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(pearlAccentGlow, Color.Transparent),
                center = c3,
                radius = r3
            ),
            radius = r3,
            center = c3
        )

        // Bottom-left gentle warm balance glow
        val c4 = Offset(w * (0.18f + 0.04f * dy), h * (0.88f + 0.03f * dx))
        val r4 = base * 0.70f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(warmLowerGlow, Color.Transparent),
                center = c4,
                radius = r4
            ),
            radius = r4,
            center = c4
        )
    }
}

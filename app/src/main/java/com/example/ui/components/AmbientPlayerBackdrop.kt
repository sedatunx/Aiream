package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.artwork.CoverSpec
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Banding-free, full-height ambient backdrop derived from the active station's cover palette.
 * Computes smooth float-space radial + vertical glows with triangular-PDF dithering before
 * quantizing to 8-bit ARGB so OLED/LCD displays show zero contour stripes.
 */
@Composable
fun AmbientPlayerBackdrop(
    coverSpec: CoverSpec,
    baseColor: Color,
    isOledMode: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = isOledMode || baseColor.luminance() < 0.5f

    Crossfade(
        targetState = coverSpec,
        animationSpec = tween(durationMillis = 420),
        modifier = modifier,
        label = "ambient_backdrop_crossfade"
    ) { spec ->
        val imageBitmap = remember(spec.seed, baseColor, isOledMode, isDark) {
            renderDitheredAmbientBitmap(
                spec = spec,
                baseColor = baseColor,
                isOledMode = isOledMode,
                isDark = isDark
            ).asImageBitmap()
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val dstW = max(1, size.width.roundToInt())
            val dstH = max(1, size.height.roundToInt())
            drawImage(
                image = imageBitmap,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(imageBitmap.width, imageBitmap.height),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(dstW, dstH),
                filterQuality = FilterQuality.High
            )
        }
    }
}

private fun renderDitheredAmbientBitmap(
    spec: CoverSpec,
    baseColor: Color,
    isOledMode: Boolean,
    isDark: Boolean
): Bitmap {
    val w = 180
    val h = 320
    val pixels = IntArray(w * h)

    val baseR = baseColor.red
    val baseG = baseColor.green
    val baseB = baseColor.blue

    // Blend intensities tuned for expansive atmospheric coverage without sacrificing text contrast
    val washPeak = when {
        isOledMode -> 0.52f
        isDark -> 0.60f
        else -> 0.42f
    }
    val glowStrengthA = when {
        isOledMode -> 0.34f
        isDark -> 0.36f
        else -> 0.24f
    }
    val glowStrengthB = when {
        isOledMode -> 0.28f
        isDark -> 0.32f
        else -> 0.22f
    }
    val glowStrengthC = when {
        isOledMode -> 0.16f
        isDark -> 0.22f
        else -> 0.16f
    }
    val fadeEndY = if (isOledMode) 0.90f else 1.00f

    val bgStart = spec.bgStart
    val bgEnd = spec.bgEnd
    val accA = spec.accentA
    val accB = spec.accentB
    val accC = spec.accentC

    // Deterministic fast integer hash PRNG (SplitMix-style) for triangular dithering
    var state = spec.seed xor 0x5DEECE66DL
    fun nextFloat(): Float {
        state += 0x9E3779B97F4A7C15UL.toLong()
        var z = state
        z = (z xor (z ushr 30)) * (-0x40A7B892E31B1A47L)
        z = (z xor (z ushr 27)) * (-0x6B2FB644EC6EE7B7L)
        z = z xor (z ushr 31)
        return ((z ushr 40) and 0xFFFFFFL).toFloat() / 16777216f
    }

    val aspectY = h.toFloat() / w.toFloat()
    val invW = 1f / (w - 1)
    val invH = 1f / (h - 1)
    val ditherScale = 1.4f / 255f

    for (y in 0 until h) {
        val v = y * invH
        // Smooth cubic/quintic vertical envelope extending deep behind cover + controls
        val tNorm = (v / fadeEndY).coerceIn(0f, 1f)
        val env = smootherStep(1f - tNorm)
        val washAlpha = washPeak * (env * 0.88f + 0.12f * (1f - tNorm))

        // Transition vertical wash tint from bgStart -> bgEnd
        val bgMix = (v * 1.15f).coerceIn(0f, 1f)
        val wR = bgStart.red + (bgEnd.red - bgStart.red) * bgMix
        val wG = bgStart.green + (bgEnd.green - bgStart.green) * bgMix
        val wB = bgStart.blue + (bgEnd.blue - bgStart.blue) * bgMix

        val rowOffset = y * w
        for (x in 0 until w) {
            val u = x * invW

            // Start from base background
            var r = baseR + (wR - baseR) * washAlpha
            var g = baseG + (wG - baseG) * washAlpha
            var b = baseB + (wB - baseB) * washAlpha

            // Upper-left soft ambient orb (accentA)
            val dxA = u - 0.18f
            val dyA = (v - 0.22f) * aspectY * 0.62f
            val d2A = dxA * dxA + dyA * dyA
            val aOrb = exp(-d2A * 3.1f) * glowStrengthA * (0.45f + 0.55f * env)
            r = r + (accA.red - r) * aOrb
            g = g + (accA.green - g) * aOrb
            b = b + (accA.blue - b) * aOrb

            // Mid-right soft ambient orb (accentB)
            val dxB = u - 0.84f
            val dyB = (v - 0.44f) * aspectY * 0.58f
            val d2B = dxB * dxB + dyB * dyB
            val bOrb = exp(-d2B * 2.8f) * glowStrengthB * (0.35f + 0.65f * env)
            r = r + (accB.red - r) * bOrb
            g = g + (accB.green - g) * bOrb
            b = b + (accB.blue - b) * bOrb

            // Lower-center subtle glow behind title, status pill & transport controls (accentC)
            val dxC = u - 0.46f
            val dyC = (v - 0.66f) * aspectY * 0.64f
            val d2C = dxC * dxC + dyC * dyC
            val cOrb = exp(-d2C * 3.4f) * glowStrengthC * env
            r = r + (accC.red - r) * cOrb
            g = g + (accC.green - g) * cOrb
            b = b + (accC.blue - b) * cOrb

            // Subtle radial vignette around extreme bottom edge in OLED mode to guarantee pure #000000
            if (isOledMode && v > 0.72f) {
                val bottomFade = smootherStep(((v - 0.72f) / 0.28f).coerceIn(0f, 1f))
                val keep = 1f - bottomFade
                r *= keep
                g *= keep
                b *= keep
            }

            // Triangular PDF dither in [-1, +1] * ditherScale eliminates 8-bit contour banding
            val dither = (nextFloat() + nextFloat() - 1f) * ditherScale
            val ri = ((r + dither) * 255f).roundToInt().coerceIn(0, 255)
            val gi = ((g + dither) * 255f).roundToInt().coerceIn(0, 255)
            val bi = ((b + dither) * 255f).roundToInt().coerceIn(0, 255)

            pixels[rowOffset + x] = (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
        }
    }

    return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
}

private fun smootherStep(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return c * c * c * (c * (c * 6f - 15f) + 10f)
}

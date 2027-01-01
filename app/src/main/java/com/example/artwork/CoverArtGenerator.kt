package com.example.artwork

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class CoverPatternFamily {
    WAVES,
    CONCENTRIC_RINGS,
    BLOBS,
    EQUALIZER_BARS,
    MATERIAL_SHAPES,
    DOT_GRID,
    SUNBURST,
    LAYERED_ARCS
}

data class CoverSpec(
    val pattern: CoverPatternFamily,
    val bgStart: Color,
    val bgEnd: Color,
    val accentA: Color,
    val accentB: Color,
    val accentC: Color,
    val angleDeg: Float,
    val scale: Float,
    val shiftX: Float,
    val shiftY: Float,
    val density: Int,
    val variant: Int,
    val seed: Long
)

/**
 * Deterministic cover art generator seeded strictly from `streamUrl`.
 * Uses FNV-1a 64-bit hash + SplitMix64 PRNG so every station always gets
 * the exact same artwork across launches, CPU architectures, and JVM versions.
 */
object CoverArtGenerator {

    private val bitmapCache = LruCache<String, Bitmap>(48)

    private data class PaletteSeed(
        val bgStart: Long,
        val bgEnd: Long,
        val accentA: Long,
        val accentB: Long,
        val accentC: Long
    )

    // Curated rich, luminous palettes (high contrast against white initial letter)
    private val palettes = listOf(
        PaletteSeed(0xFF1F0942, 0xFF5D12A8, 0xFFFF5FF0, 0xFF9F4BFF, 0xFFFFC1FA),
        PaletteSeed(0xFF0A1D4D, 0xFF1B5CD9, 0xFF47CFFF, 0xFF7D9BFF, 0xFFC4F3FF),
        PaletteSeed(0xFF063229, 0xFF0B7B60, 0xFF3EF2B6, 0xFF83FF8F, 0xFFD2FFEB),
        PaletteSeed(0xFF431100, 0xFFBE3C00, 0xFFFF9A3D, 0xFFFFD059, 0xFFFFE9B8),
        PaletteSeed(0xFF3D0619, 0xFFAD1641, 0xFFFF5F87, 0xFFFF9EB5, 0xFFFFD9E3),
        PaletteSeed(0xFF101340, 0xFF3E2CA8, 0xFF738DFF, 0xFFDE66FF, 0xFFCBE1FF),
        PaletteSeed(0xFF032D38, 0xFF007A8C, 0xFF34E5E5, 0xFF73B5FF, 0xFFC7FCFF),
        PaletteSeed(0xFF2D1242, 0xFF8C1C6B, 0xFFFF5899, 0xFFFFB266, 0xFFFFDCEB),
        PaletteSeed(0xFF142A09, 0xFF367819, 0xFF8BF04F, 0xFF42E3B4, 0xFFE0FFC9),
        PaletteSeed(0xFF2B1906, 0xFF914F0F, 0xFFFFC247, 0xFFFF7A45, 0xFFFFEFC4),
        PaletteSeed(0xFF1C0C30, 0xFF49247A, 0xFFBA68FF, 0xFF5AE8FF, 0xFFF0DBFF),
        PaletteSeed(0xFF0F2136, 0xFF274E78, 0xFF66B8FF, 0xFF7CF0D5, 0xFFD1EBFF)
    )

    fun specFor(streamUrl: String): CoverSpec {
        val hash = fnv1a64(streamUrl)
        val rng = SeededRandom(hash)
        val patterns = CoverPatternFamily.entries
        val pattern = patterns[rng.nextInt(patterns.size)]
        val base = palettes[rng.nextInt(palettes.size)]

        // Slight hue/brightness perturbation from seed for hundreds of unique variations
        val bgStart = shiftColor(Color(base.bgStart), rng.nextFloat(-0.08f, 0.08f), rng.nextFloat(-0.04f, 0.06f))
        val bgEnd = shiftColor(Color(base.bgEnd), rng.nextFloat(-0.10f, 0.10f), rng.nextFloat(-0.05f, 0.08f))
        val accentA = shiftColor(Color(base.accentA), rng.nextFloat(-0.09f, 0.09f), rng.nextFloat(-0.04f, 0.06f))
        val accentB = shiftColor(Color(base.accentB), rng.nextFloat(-0.10f, 0.10f), rng.nextFloat(-0.04f, 0.06f))
        val accentC = shiftColor(Color(base.accentC), rng.nextFloat(-0.06f, 0.06f), rng.nextFloat(-0.03f, 0.05f))

        return CoverSpec(
            pattern = pattern,
            bgStart = bgStart,
            bgEnd = bgEnd,
            accentA = accentA,
            accentB = accentB,
            accentC = accentC,
            angleDeg = rng.nextFloat(0f, 360f),
            scale = rng.nextFloat(0.84f, 1.24f),
            shiftX = rng.nextFloat(-0.16f, 0.16f),
            shiftY = rng.nextFloat(-0.16f, 0.16f),
            density = rng.nextInt(4, 9),
            variant = rng.nextInt(0, 4),
            seed = hash
        )
    }

    private fun fnv1a64(input: String): Long {
        var hash = -0x340d631b7bdddcdbL // 0xcbf29ce484222325L
        for (i in input.indices) {
            hash = hash xor input[i].code.toLong()
            hash *= 0x100000001b3L
        }
        return hash
    }

    private class SeededRandom(private var state: Long) {
        fun nextLong(): Long {
            state += -0x61c8864680b583ebL
            var z = state
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
            z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
            return z xor (z ushr 31)
        }

        fun nextFloat(): Float = ((nextLong() ushr 40).toFloat() / (1L shl 24).toFloat())

        fun nextFloat(min: Float, max: Float): Float = min + nextFloat() * (max - min)

        fun nextInt(bound: Int): Int = ((nextLong() and Long.MAX_VALUE) % bound).toInt()

        fun nextInt(minInclusive: Int, maxExclusive: Int): Int =
            minInclusive + nextInt((maxExclusive - minInclusive).coerceAtLeast(1))
    }

    private fun shiftColor(color: Color, hueShift: Float, lightShift: Float): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), hsv)
        hsv[0] = ((hsv[0] + hueShift * 180f) % 360f + 360f) % 360f
        hsv[2] = (hsv[2] + lightShift).coerceIn(0.08f, 1f)
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    fun getOrCreateBitmap(
        streamUrl: String,
        sizePx: Int = 512
    ): Bitmap {
        val key = "$streamUrl|$sizePx"
        bitmapCache.get(key)?.let { return it }
        val bitmap = renderBitmap(specFor(streamUrl), sizePx)
        bitmapCache.put(key, bitmap)
        return bitmap
    }

    private fun renderBitmap(
        spec: CoverSpec,
        sizePx: Int
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)
        val s = sizePx.toFloat()
        val cx = s * (0.5f + spec.shiftX * 0.45f)
        val cy = s * (0.5f + spec.shiftY * 0.45f)
        val rng = SeededRandom(spec.seed xor 0x5A5A5A5AL)

        // Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            val rad = Math.toRadians(spec.angleDeg.toDouble())
            val dx = (cos(rad) * s * 0.5f).toFloat()
            val dy = (sin(rad) * s * 0.5f).toFloat()
            shader = LinearGradient(
                s * 0.5f - dx, s * 0.5f - dy,
                s * 0.5f + dx, s * 0.5f + dy,
                spec.bgStart.toArgb(),
                spec.bgEnd.toArgb(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, s, s, bgPaint)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (spec.pattern) {
            CoverPatternFamily.WAVES -> {
                val layers = 4 + (spec.density % 3)
                for (i in 0 until layers) {
                    val progress = i.toFloat() / layers
                    val path = AndroidPath()
                    val baseY = s * (0.25f + progress * 0.68f)
                    val amp = s * (0.055f + (spec.variant % 3) * 0.018f) * spec.scale
                    val phase = spec.angleDeg * 0.04f + i * 1.15f
                    val freq = 1.6f + (spec.density % 3) * 0.55f
                    path.moveTo(0f, s)
                    path.lineTo(0f, baseY)
                    val steps = 20
                    for (step in 0..steps) {
                        val t = step.toFloat() / steps
                        val x = t * s
                        val y = baseY + sin(t * freq * PI * 2 + phase).toFloat() * amp
                        path.lineTo(x, y)
                    }
                    path.lineTo(s, s)
                    path.close()
                    paint.style = Paint.Style.FILL
                    paint.color = blendColor(spec.accentA, spec.accentB, progress).copy(alpha = 0.28f + progress * 0.34f).toArgb()
                    canvas.drawPath(path, paint)
                }
            }

            CoverPatternFamily.CONCENTRIC_RINGS -> {
                val count = 4 + (spec.density % 4)
                val maxR = s * 0.72f * spec.scale
                paint.style = Paint.Style.STROKE
                for (i in 1..count) {
                    val r = maxR * (i.toFloat() / count)
                    paint.strokeWidth = s * (0.032f + (i % 2) * 0.015f)
                    paint.color = (if (i % 2 == 0) spec.accentA else spec.accentB)
                        .copy(alpha = 0.78f - i * 0.07f).toArgb()
                    canvas.drawCircle(cx, cy, r, paint)
                }
                paint.style = Paint.Style.FILL
                paint.color = spec.accentC.copy(alpha = 0.32f).toArgb()
                canvas.drawCircle(cx, cy, s * 0.14f, paint)
            }

            CoverPatternFamily.BLOBS -> {
                for (i in 0..2) {
                    val bx = s * (0.28f + rng.nextFloat() * 0.44f)
                    val by = s * (0.28f + rng.nextFloat() * 0.44f)
                    val r = s * (0.22f + i * 0.08f) * spec.scale
                    val path = buildOrganicBlobAndroidPath(bx, by, r, spec.seed + i * 17L, 7)
                    paint.style = Paint.Style.FILL
                    val c = when (i) {
                        0 -> spec.accentA.copy(alpha = 0.56f)
                        1 -> spec.accentB.copy(alpha = 0.48f)
                        else -> spec.accentC.copy(alpha = 0.30f)
                    }
                    paint.color = c.toArgb()
                    canvas.drawPath(path, paint)
                }
            }

            CoverPatternFamily.EQUALIZER_BARS -> {
                val bars = 6 + (spec.density % 4)
                val padX = s * 0.13f
                val totalW = s - padX * 2f
                val slotW = totalW / bars
                val barW = slotW * 0.56f
                paint.style = Paint.Style.FILL
                for (i in 0 until bars) {
                    val hRatio = 0.22f + rng.nextFloat() * 0.62f
                    val barH = s * hRatio
                    val left = padX + i * slotW + (slotW - barW) * 0.5f
                    val top = (s - barH) * (0.52f + spec.shiftY * 0.25f)
                    val col = blendColor(spec.accentA, spec.accentB, i.toFloat() / (bars - 1).coerceAtLeast(1))
                    paint.color = col.copy(alpha = 0.68f).toArgb()
                    canvas.drawRoundRect(RectF(left, top, left + barW, top + barH), barW * 0.5f, barW * 0.5f, paint)
                }
            }

            CoverPatternFamily.MATERIAL_SHAPES -> {
                val lobes = when (spec.variant) {
                    0 -> 4 // Clover
                    1 -> 6 // Flower
                    2 -> 8 // Cookie
                    else -> 5 // Soft star
                }
                val outerR = s * 0.36f * spec.scale
                val innerDepth = if (spec.variant == 2) 0.12f else 0.26f
                canvas.save()
                canvas.rotate(spec.angleDeg, s * 0.5f, s * 0.5f)
                paint.style = Paint.Style.FILL
                paint.color = spec.accentB.copy(alpha = 0.38f).toArgb()
                canvas.drawPath(buildScallopedAndroidPath(s * 0.5f, s * 0.5f, outerR * 1.18f, lobes, innerDepth), paint)
                canvas.rotate(180f / lobes, s * 0.5f, s * 0.5f)
                paint.color = spec.accentA.copy(alpha = 0.62f).toArgb()
                canvas.drawPath(buildScallopedAndroidPath(s * 0.5f, s * 0.5f, outerR * 0.88f, lobes, innerDepth * 0.85f), paint)
                canvas.restore()
            }

            CoverPatternFamily.DOT_GRID -> {
                val grid = 5 + (spec.density % 2)
                canvas.save()
                canvas.rotate((spec.angleDeg % 45f) - 22f, s * 0.5f, s * 0.5f)
                val step = s * 0.88f / grid
                val start = s * 0.06f + step * 0.5f
                paint.style = Paint.Style.FILL
                for (row in 0 until grid) {
                    for (col in 0 until grid) {
                        val dx = start + col * step
                        val dy = start + row * step
                        val dist = kotlin.math.hypot((dx - cx).toDouble(), (dy - cy).toDouble()).toFloat() / (s * 0.72f)
                        val r = step * (0.44f - (dist * 0.28f)).coerceIn(0.11f, 0.42f)
                        paint.color = blendColor(spec.accentA, spec.accentC, dist.coerceIn(0f, 1f))
                            .copy(alpha = 0.72f).toArgb()
                        canvas.drawCircle(dx, dy, r, paint)
                    }
                }
                canvas.restore()
            }

            CoverPatternFamily.SUNBURST -> {
                val rays = 8 + (spec.density % 5) * 2
                val radius = s * 0.85f
                val slice = 360f / rays
                paint.style = Paint.Style.FILL
                for (i in 0 until rays step 2) {
                    val startAngle = spec.angleDeg + i * slice
                    paint.color = (if ((i / 2) % 2 == 0) spec.accentA else spec.accentB)
                        .copy(alpha = 0.44f).toArgb()
                    canvas.drawArc(
                        RectF(cx - radius, cy - radius, cx + radius, cy + radius),
                        startAngle, slice * 0.56f, true, paint
                    )
                }
                paint.color = spec.accentC.copy(alpha = 0.52f).toArgb()
                canvas.drawCircle(cx, cy, s * 0.19f * spec.scale, paint)
            }

            CoverPatternFamily.LAYERED_ARCS -> {
                val arcs = 4 + (spec.density % 3)
                paint.style = Paint.Style.STROKE
                paint.strokeCap = Paint.Cap.ROUND
                for (i in 0 until arcs) {
                    val r = s * (0.19f + i * 0.105f) * spec.scale
                    val sweep = 115f + (i * 29f) % 130f
                    val start = spec.angleDeg + i * 67f
                    paint.strokeWidth = s * (0.068f - i * 0.005f).coerceAtLeast(0.032f)
                    paint.color = blendColor(spec.accentA, spec.accentB, i.toFloat() / arcs)
                        .copy(alpha = 0.76f - i * 0.08f).toArgb()
                    canvas.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), start, sweep, false, paint)
                }
            }
        }

        return bitmap
    }

    private fun buildOrganicBlobAndroidPath(cx: Float, cy: Float, baseR: Float, seed: Long, lobes: Int): AndroidPath {
        val rng = SeededRandom(seed)
        val path = AndroidPath()
        val pts = Array(lobes) { i ->
            val theta = (i.toDouble() / lobes) * PI * 2.0
            val rad = baseR * rng.nextFloat(0.72f, 1.18f)
            (cx + cos(theta) * rad).toFloat() to (cy + sin(theta) * rad).toFloat()
        }
        val firstMidX = (pts.last().first + pts[0].first) * 0.5f
        val firstMidY = (pts.last().second + pts[0].second) * 0.5f
        path.moveTo(firstMidX, firstMidY)
        for (i in pts.indices) {
            val p = pts[i]
            val next = pts[(i + 1) % pts.size]
            val mx = (p.first + next.first) * 0.5f
            val my = (p.second + next.second) * 0.5f
            path.quadTo(p.first, p.second, mx, my)
        }
        path.close()
        return path
    }

    private fun buildScallopedAndroidPath(cx: Float, cy: Float, outerR: Float, lobes: Int, depth: Float): AndroidPath {
        val path = AndroidPath()
        val steps = 72
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps) * PI * 2.0
            val r = outerR * (1f - depth * (0.5f - 0.5f * cos(theta * lobes).toFloat()))
            val x = (cx + cos(theta) * r).toFloat()
            val y = (cy + sin(theta) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    internal fun buildOrganicBlobPath(cx: Float, cy: Float, baseR: Float, seed: Long, lobes: Int): Path {
        val rng = SeededRandom(seed)
        val path = Path()
        val pts = Array(lobes) { i ->
            val theta = (i.toDouble() / lobes) * PI * 2.0
            val rad = baseR * rng.nextFloat(0.72f, 1.18f)
            Offset((cx + cos(theta) * rad).toFloat(), (cy + sin(theta) * rad).toFloat())
        }
        val firstMid = Offset((pts.last().x + pts[0].x) * 0.5f, (pts.last().y + pts[0].y) * 0.5f)
        path.moveTo(firstMid.x, firstMid.y)
        for (i in pts.indices) {
            val p = pts[i]
            val next = pts[(i + 1) % pts.size]
            path.quadraticTo(p.x, p.y, (p.x + next.x) * 0.5f, (p.y + next.y) * 0.5f)
        }
        path.close()
        return path
    }

    internal fun buildScallopedPath(cx: Float, cy: Float, outerR: Float, lobes: Int, depth: Float): Path {
        val path = Path()
        val steps = 64
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps) * PI * 2.0
            val r = outerR * (1f - depth * (0.5f - 0.5f * cos(theta * lobes).toFloat()))
            val x = (cx + cos(theta) * r).toFloat()
            val y = (cy + sin(theta) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    internal fun blendColor(a: Color, b: Color, t: Float): Color {
        val clamped = t.coerceIn(0f, 1f)
        return Color(
            red = a.red + (b.red - a.red) * clamped,
            green = a.green + (b.green - a.green) * clamped,
            blue = a.blue + (b.blue - a.blue) * clamped,
            alpha = 1f
        )
    }

    internal fun wavePoints(width: Float, height: Float, progress: Float, spec: CoverSpec, layerIndex: Int): Path {
        val path = Path()
        val baseY = height * (0.25f + progress * 0.68f)
        val amp = height * (0.055f + (spec.variant % 3) * 0.018f) * spec.scale
        val phase = spec.angleDeg * 0.04f + layerIndex * 1.15f
        val freq = 1.6f + (spec.density % 3) * 0.55f
        path.moveTo(0f, height)
        path.lineTo(0f, baseY)
        val steps = 16
        for (step in 0..steps) {
            val t = step.toFloat() / steps
            val x = t * width
            val y = baseY + sin(t * freq * PI * 2 + phase).toFloat() * amp
            path.lineTo(x, y)
        }
        path.lineTo(width, height)
        path.close()
        return path
    }

    internal fun barRatios(spec: CoverSpec, count: Int): FloatArray {
        val rng = SeededRandom(spec.seed xor 0x5A5A5A5AL)
        return FloatArray(count) { 0.22f + rng.nextFloat() * 0.62f }
    }

    internal fun blobOffsets(spec: CoverSpec): Array<Triple<Float, Float, Float>> {
        val rng = SeededRandom(spec.seed xor 0x5A5A5A5AL)
        return Array(3) { i ->
            Triple(
                0.28f + rng.nextFloat() * 0.44f,
                0.28f + rng.nextFloat() * 0.44f,
                (0.22f + i * 0.08f) * spec.scale
            )
        }
    }
}

/**
 * Lightweight, zero-animation, zero-blur procedural station cover art.
 * Caches paths & brushes inside `drawWithCache` so LazyColumn scrolling stays locked at 60/120 fps.
 */
@Composable
fun StationCoverArt(
    stationName: String,
    streamUrl: String,
    modifier: Modifier = Modifier
) {
    val spec = remember(streamUrl) { CoverArtGenerator.specFor(streamUrl) }

    Box(
        modifier = modifier
            .semantics { contentDescription = stationName }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val s = min(w, h)
                val cx = w * (0.5f + spec.shiftX * 0.45f)
                val cy = h * (0.5f + spec.shiftY * 0.45f)

                val rad = Math.toRadians(spec.angleDeg.toDouble())
                val dx = (cos(rad) * w * 0.5f).toFloat()
                val dy = (sin(rad) * h * 0.5f).toFloat()
                val bgBrush = Brush.linearGradient(
                    colors = listOf(spec.bgStart, spec.bgEnd),
                    start = Offset(w * 0.5f - dx, h * 0.5f - dy),
                    end = Offset(w * 0.5f + dx, h * 0.5f + dy)
                )

                val cachedWavePaths = if (spec.pattern == CoverPatternFamily.WAVES) {
                    val layers = 4 + (spec.density % 3)
                    List(layers) { i ->
                        val p = i.toFloat() / layers
                        CoverArtGenerator.wavePoints(w, h, p, spec, i) to
                            CoverArtGenerator.blendColor(spec.accentA, spec.accentB, p)
                                .copy(alpha = 0.28f + p * 0.34f)
                    }
                } else emptyList()

                val cachedBlobs = if (spec.pattern == CoverPatternFamily.BLOBS) {
                    val meta = CoverArtGenerator.blobOffsets(spec)
                    meta.mapIndexed { i, (px, py, pr) ->
                        val c = when (i) {
                            0 -> spec.accentA.copy(alpha = 0.56f)
                            1 -> spec.accentB.copy(alpha = 0.48f)
                            else -> spec.accentC.copy(alpha = 0.30f)
                        }
                        CoverArtGenerator.buildOrganicBlobPath(w * px, h * py, s * pr, spec.seed + i * 17L, 7) to c
                    }
                } else emptyList()

                val cachedBarRatios = if (spec.pattern == CoverPatternFamily.EQUALIZER_BARS) {
                    CoverArtGenerator.barRatios(spec, 6 + (spec.density % 4))
                } else FloatArray(0)

                val cachedMaterialOuter: Path?
                val cachedMaterialInner: Path?
                val materialLobes = when (spec.variant) {
                    0 -> 4
                    1 -> 6
                    2 -> 8
                    else -> 5
                }
                if (spec.pattern == CoverPatternFamily.MATERIAL_SHAPES) {
                    val outerR = s * 0.36f * spec.scale
                    val innerDepth = if (spec.variant == 2) 0.12f else 0.26f
                    cachedMaterialOuter = CoverArtGenerator.buildScallopedPath(w * 0.5f, h * 0.5f, outerR * 1.18f, materialLobes, innerDepth)
                    cachedMaterialInner = CoverArtGenerator.buildScallopedPath(w * 0.5f, h * 0.5f, outerR * 0.88f, materialLobes, innerDepth * 0.85f)
                } else {
                    cachedMaterialOuter = null
                    cachedMaterialInner = null
                }

                onDrawBehind {
                    drawRect(brush = bgBrush)

                    when (spec.pattern) {
                        CoverPatternFamily.WAVES -> {
                            for ((path, color) in cachedWavePaths) {
                                drawPath(path = path, color = color)
                            }
                        }

                        CoverPatternFamily.CONCENTRIC_RINGS -> {
                            val count = 4 + (spec.density % 4)
                            val maxR = s * 0.72f * spec.scale
                            for (i in 1..count) {
                                val r = maxR * (i.toFloat() / count)
                                val sw = s * (0.032f + (i % 2) * 0.015f)
                                val color = (if (i % 2 == 0) spec.accentA else spec.accentB)
                                    .copy(alpha = 0.78f - i * 0.07f)
                                drawCircle(color = color, radius = r, center = Offset(cx, cy), style = Stroke(width = sw))
                            }
                            drawCircle(color = spec.accentC.copy(alpha = 0.32f), radius = s * 0.14f, center = Offset(cx, cy))
                        }

                        CoverPatternFamily.BLOBS -> {
                            for ((path, color) in cachedBlobs) {
                                drawPath(path = path, color = color)
                            }
                        }

                        CoverPatternFamily.EQUALIZER_BARS -> {
                            val bars = cachedBarRatios.size
                            val padX = w * 0.13f
                            val slotW = (w - padX * 2f) / bars
                            val barW = slotW * 0.56f
                            for (i in 0 until bars) {
                                val barH = h * cachedBarRatios[i]
                                val left = padX + i * slotW + (slotW - barW) * 0.5f
                                val top = (h - barH) * (0.52f + spec.shiftY * 0.25f)
                                val color = CoverArtGenerator.blendColor(
                                    spec.accentA,
                                    spec.accentB,
                                    i.toFloat() / (bars - 1).coerceAtLeast(1)
                                ).copy(alpha = 0.70f)
                                drawRoundRect(
                                    color = color,
                                    topLeft = Offset(left, top),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
                                )
                            }
                        }

                        CoverPatternFamily.MATERIAL_SHAPES -> {
                            rotate(degrees = spec.angleDeg, pivot = Offset(w * 0.5f, h * 0.5f)) {
                                if (cachedMaterialOuter != null) {
                                    drawPath(cachedMaterialOuter, color = spec.accentB.copy(alpha = 0.38f))
                                }
                                rotate(degrees = 180f / materialLobes, pivot = Offset(w * 0.5f, h * 0.5f)) {
                                    if (cachedMaterialInner != null) {
                                        drawPath(cachedMaterialInner, color = spec.accentA.copy(alpha = 0.62f))
                                    }
                                }
                            }
                        }

                        CoverPatternFamily.DOT_GRID -> {
                            val grid = 5 + (spec.density % 2)
                            rotate(degrees = (spec.angleDeg % 45f) - 22f, pivot = Offset(w * 0.5f, h * 0.5f)) {
                                val step = s * 0.88f / grid
                                val start = s * 0.06f + step * 0.5f
                                for (row in 0 until grid) {
                                    for (col in 0 until grid) {
                                        val px = start + col * step
                                        val py = start + row * step
                                        val dist = kotlin.math.hypot((px - cx).toDouble(), (py - cy).toDouble()).toFloat() / (s * 0.72f)
                                        val r = step * (0.44f - (dist * 0.28f)).coerceIn(0.11f, 0.42f)
                                        val color = CoverArtGenerator.blendColor(
                                            spec.accentA,
                                            spec.accentC,
                                            dist.coerceIn(0f, 1f)
                                        ).copy(alpha = 0.74f)
                                        drawCircle(color = color, radius = r, center = Offset(px, py))
                                    }
                                }
                            }
                        }

                        CoverPatternFamily.SUNBURST -> {
                            val rays = 8 + (spec.density % 5) * 2
                            val radius = s * 0.85f
                            val slice = 360f / rays
                            for (i in 0 until rays step 2) {
                                val color = (if ((i / 2) % 2 == 0) spec.accentA else spec.accentB).copy(alpha = 0.44f)
                                drawArc(
                                    color = color,
                                    startAngle = spec.angleDeg + i * slice,
                                    sweepAngle = slice * 0.56f,
                                    useCenter = true,
                                    topLeft = Offset(cx - radius, cy - radius),
                                    size = Size(radius * 2f, radius * 2f)
                                )
                            }
                            drawCircle(color = spec.accentC.copy(alpha = 0.52f), radius = s * 0.19f * spec.scale, center = Offset(cx, cy))
                        }

                        CoverPatternFamily.LAYERED_ARCS -> {
                            val arcs = 4 + (spec.density % 3)
                            for (i in 0 until arcs) {
                                val r = s * (0.19f + i * 0.105f) * spec.scale
                                val sweep = 115f + (i * 29f) % 130f
                                val start = spec.angleDeg + i * 67f
                                val sw = s * (0.068f - i * 0.005f).coerceAtLeast(0.032f)
                                val color = CoverArtGenerator.blendColor(
                                    spec.accentA,
                                    spec.accentB,
                                    i.toFloat() / arcs
                                ).copy(alpha = 0.76f - i * 0.08f)
                                drawArc(
                                    color = color,
                                    startAngle = start,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = Offset(cx - r, cy - r),
                                    size = Size(r * 2f, r * 2f),
                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }

                }
            }
            .fillMaxSize()
    )
}

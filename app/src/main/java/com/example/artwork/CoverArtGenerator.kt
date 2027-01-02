package com.example.artwork

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.util.LruCache
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
 * Deterministic Bauhaus rosette cover art generator seeded strictly from `streamUrl`.
 * Uses FNV-1a 64-bit hash + SplitMix64 PRNG so every station always gets the exact same
 * multi-hue geometric artwork on a signature Aiream midnight-plum badge canvas.
 */
object CoverArtGenerator {

    private val bitmapCache = LruCache<String, Bitmap>(48)

    /** Shared Aiream midnight-plum badge surface matching the launcher icon. */
    internal val BADGE_BASE = Color(0xFF1D152C)
    private val BADGE_INNER_RADIUS_RATIO = 0.372f

    private data class PaletteSeed(
        val bgStart: Long,
        val bgEnd: Long,
        val accentA: Long,
        val accentB: Long,
        val accentC: Long
    )

    // Curated multi-hue Bauhaus palettes (coral, amber, mint, cyan, violet, rose, cobalt, gold)
    private val palettes = listOf(
        PaletteSeed(0xFF2B1040, 0xFF6B2A6B, 0xFFFF6B57, 0xFFFFC15E, 0xFF4AD2C5),
        PaletteSeed(0xFF141E4A, 0xFF2F4796, 0xFF5FA8FF, 0xFFCE7CFF, 0xFFFF7EB6),
        PaletteSeed(0xFF103235, 0xFF1A6B69, 0xFF5CE1B8, 0xFFFFD166, 0xFF57B8FF),
        PaletteSeed(0xFF3A1328, 0xFF7D2448, 0xFFFF7597, 0xFF64E6B8, 0xFFFFC971),
        PaletteSeed(0xFF1F1646, 0xFF4D2B8A, 0xFF9B72FF, 0xFF4CD6FF, 0xFFFF758F),
        PaletteSeed(0xFF3B1A12, 0xFF8A3720, 0xFFFF7849, 0xFF63D2FF, 0xFFFFD86F),
        PaletteSeed(0xFF13263E, 0xFF29567A, 0xFF60CFFF, 0xFF8DF0A8, 0xFFC59BFF),
        PaletteSeed(0xFF2E123B, 0xFF72246C, 0xFFFF6E9A, 0xFF7A9EFF, 0xFF7AF2D0),
        PaletteSeed(0xFF1E2B14, 0xFF3C6426, 0xFF95EB6B, 0xFFFFC857, 0xFF52D1FF),
        PaletteSeed(0xFF2E1820, 0xFF6B2D3E, 0xFFFF8A65, 0xFFA29BFE, 0xFF55EFC4),
        PaletteSeed(0xFF1A1438, 0xFF442A78, 0xFFB388FF, 0xFFFF80AB, 0xFF64FFDA),
        PaletteSeed(0xFF17223B, 0xFF2D4C6E, 0xFFFFB74D, 0xFF4FC3F7, 0xFFEA80FC)
    )

    fun specFor(streamUrl: String): CoverSpec {
        val hash = fnv1a64(streamUrl)
        val rng = SeededRandom(hash)
        val patterns = CoverPatternFamily.entries
        val pattern = patterns[rng.nextInt(patterns.size)]
        val base = palettes[rng.nextInt(palettes.size)]

        val bgStart = shiftColor(Color(base.bgStart), rng.nextFloat(-0.07f, 0.07f), rng.nextFloat(-0.03f, 0.05f))
        val bgEnd = shiftColor(Color(base.bgEnd), rng.nextFloat(-0.08f, 0.08f), rng.nextFloat(-0.04f, 0.06f))
        val accentA = shiftColor(Color(base.accentA), rng.nextFloat(-0.07f, 0.07f), rng.nextFloat(-0.03f, 0.05f))
        val accentB = shiftColor(Color(base.accentB), rng.nextFloat(-0.07f, 0.07f), rng.nextFloat(-0.03f, 0.05f))
        val accentC = shiftColor(Color(base.accentC), rng.nextFloat(-0.07f, 0.07f), rng.nextFloat(-0.03f, 0.05f))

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

    internal fun fourthAccent(spec: CoverSpec): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(spec.accentA.toArgb(), hsv)
        hsv[0] = (hsv[0] + 150f + (spec.variant * 24f)) % 360f
        hsv[1] = (hsv[1] * 0.92f).coerceIn(0.45f, 0.92f)
        hsv[2] = hsv[2].coerceIn(0.78f, 0.98f)
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    private fun fnv1a64(input: String): Long {
        var hash = -0x340d631b7bdddcdbL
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
        hsv[2] = (hsv[2] + lightShift).coerceIn(0.10f, 1f)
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
        val cx = s * 0.5f
        val cy = s * 0.5f
        val innerR = s * BADGE_INNER_RADIUS_RATIO
        val accentD = fourthAccent(spec)
        val palette = listOf(spec.accentA, spec.accentB, spec.accentC, accentD)
        val badgeColor = blendColor(BADGE_BASE, spec.bgStart, 0.22f)

        // Cohesive midnight-plum badge canvas with very subtle edge glow tint
        canvas.drawColor(badgeColor.toArgb())
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, s * 0.54f,
                intArrayOf(spec.accentA.copy(alpha = 0.14f).toArgb(), Color.Transparent.toArgb()),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, s, s, haloPaint)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val circleClip = AndroidPath().apply {
            addCircle(cx, cy, innerR, AndroidPath.Direction.CW)
        }

        when (spec.pattern) {
            CoverPatternFamily.WAVES -> {
                // Diagonal rainbow sinuous ribbon waves clipped cleanly inside circle
                canvas.save()
                canvas.clipPath(circleClip)
                canvas.rotate((spec.angleDeg % 90f) - 45f, cx, cy)
                val stripeCount = 6
                val ribbonShader = LinearGradient(
                    cx - innerR, cy - innerR,
                    cx + innerR, cy + innerR,
                    intArrayOf(spec.accentA.toArgb(), spec.accentB.toArgb(), spec.accentC.toArgb(), accentD.toArgb()),
                    floatArrayOf(0f, 0.35f, 0.70f, 1f),
                    Shader.TileMode.CLAMP
                )
                paint.style = Paint.Style.STROKE
                paint.strokeCap = Paint.Cap.ROUND
                paint.strokeWidth = innerR * 0.145f
                paint.shader = ribbonShader
                val span = innerR * 1.95f
                val stepY = span / (stripeCount - 1)
                for (i in 0 until stripeCount) {
                    val baseY = (cy - span * 0.5f) + i * stepY
                    val path = AndroidPath()
                    val pts = 28
                    for (j in 0..pts) {
                        val t = j.toFloat() / pts
                        val x = (cx - innerR * 1.18f) + t * (innerR * 2.36f)
                        val y = baseY + sin(t * PI * 3.0 + spec.variant * 0.8 + i * 0.18).toFloat() * (innerR * 0.105f)
                        if (j == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    canvas.drawPath(path, paint)
                }
                paint.shader = null
                canvas.restore()
            }

            CoverPatternFamily.CONCENTRIC_RINGS -> {
                // Split-hue segmented concentric rings alternating with dark plum gaps
                val ringCount = 4 + (spec.density % 2)
                val minR = innerR * 0.24f
                val maxR = innerR * 0.96f
                val pitch = (maxR - minR) / ringCount.coerceAtLeast(1)
                val strokeW = pitch * 0.62f
                paint.style = Paint.Style.STROKE
                paint.strokeCap = Paint.Cap.BUTT
                paint.strokeWidth = strokeW
                for (i in 0 until ringCount) {
                    val r = minR + i * pitch + pitch * 0.35f
                    val rot = spec.angleDeg + i * 52f
                    val colors = intArrayOf(
                        palette[i % 4].toArgb(),
                        palette[(i + 1) % 4].toArgb(),
                        palette[(i + 2) % 4].toArgb(),
                        palette[(i + 3) % 4].toArgb(),
                        palette[i % 4].toArgb()
                    )
                    paint.shader = SweepGradient(cx, cy, colors, null)
                    canvas.save()
                    canvas.rotate(rot, cx, cy)
                    canvas.drawCircle(cx, cy, r, paint)
                    canvas.restore()
                }
                paint.shader = null
                // Center hollow dot
                paint.style = Paint.Style.FILL
                paint.color = badgeColor.toArgb()
                canvas.drawCircle(cx, cy, minR * 0.68f, paint)
            }

            CoverPatternFamily.BLOBS -> {
                // Swirled iridescent layered halo donut with crisp dark center hole
                val outerR = innerR * 0.94f
                val holeR = innerR * 0.34f
                paint.style = Paint.Style.FILL
                val sweep = SweepGradient(
                    cx, cy,
                    intArrayOf(
                        spec.accentA.toArgb(),
                        spec.accentB.toArgb(),
                        spec.accentC.toArgb(),
                        accentD.toArgb(),
                        spec.accentA.toArgb()
                    ),
                    null
                )
                canvas.save()
                canvas.rotate(spec.angleDeg, cx, cy)
                paint.shader = sweep
                canvas.drawCircle(cx, cy, outerR, paint)
                paint.shader = null
                canvas.restore()

                // Layered translucent offset pastel crescent rings inside the donut
                paint.style = Paint.Style.STROKE
                for (i in 0..2) {
                    val ox = cos((spec.angleDeg + i * 120f) * PI / 180.0).toFloat() * (innerR * 0.08f)
                    val oy = sin((spec.angleDeg + i * 120f) * PI / 180.0).toFloat() * (innerR * 0.08f)
                    paint.strokeWidth = innerR * (0.14f - i * 0.02f)
                    paint.color = palette[i % 4].copy(alpha = 0.42f).toArgb()
                    canvas.drawCircle(cx + ox, cy + oy, innerR * (0.56f + i * 0.10f), paint)
                }

                // Crisp dark plum center cutout
                paint.style = Paint.Style.FILL
                paint.color = badgeColor.toArgb()
                canvas.drawCircle(cx, cy, holeR, paint)
            }

            CoverPatternFamily.EQUALIZER_BARS -> {
                // Iconic isometric 3-face gradient prism cube matching docs/covers.jpg
                val r = innerR * 0.96f
                val vx = FloatArray(6) { i ->
                    val a = Math.toRadians(-90.0 + i * 60.0)
                    cx + cos(a).toFloat() * r
                }
                val vy = FloatArray(6) { i ->
                    val a = Math.toRadians(-90.0 + i * 60.0)
                    cy + sin(a).toFloat() * r
                }
                paint.style = Paint.Style.FILL

                // Top face: center -> v5 -> v0 -> v1
                val topFace = AndroidPath().apply {
                    moveTo(cx, cy); lineTo(vx[5], vy[5]); lineTo(vx[0], vy[0]); lineTo(vx[1], vy[1]); close()
                }
                paint.shader = LinearGradient(vx[5], vy[5], vx[1], vy[1], spec.accentB.toArgb(), spec.accentC.toArgb(), Shader.TileMode.CLAMP)
                canvas.drawPath(topFace, paint)

                // Right face: center -> v1 -> v2 -> v3
                val rightFace = AndroidPath().apply {
                    moveTo(cx, cy); lineTo(vx[1], vy[1]); lineTo(vx[2], vy[2]); lineTo(vx[3], vy[3]); close()
                }
                paint.shader = LinearGradient(vx[1], vy[1], vx[3], vy[3], accentD.toArgb(), spec.accentA.toArgb(), Shader.TileMode.CLAMP)
                canvas.drawPath(rightFace, paint)

                // Left face: center -> v3 -> v4 -> v5
                val leftFace = AndroidPath().apply {
                    moveTo(cx, cy); lineTo(vx[3], vy[3]); lineTo(vx[4], vy[4]); lineTo(vx[5], vy[5]); close()
                }
                paint.shader = LinearGradient(vx[4], vy[4], cx, cy, spec.accentA.toArgb(), spec.accentB.toArgb(), Shader.TileMode.CLAMP)
                canvas.drawPath(leftFace, paint)
                paint.shader = null

                // Ultra-thin luminous center spine for crisp faceted depth
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = s * 0.008f
                paint.color = Color.White.copy(alpha = 0.24f).toArgb()
                canvas.drawLine(cx, cy, vx[1], vy[1], paint)
                canvas.drawLine(cx, cy, vx[3], vy[3], paint)
                canvas.drawLine(cx, cy, vx[5], vy[5], paint)
            }

            CoverPatternFamily.MATERIAL_SHAPES -> {
                // Bauhaus 4-quadrant quarter-circle diamond star
                val rect = RectF(cx - innerR, cy - innerR, cx + innerR, cy + innerR)
                paint.style = Paint.Style.FILL
                val baseRot = ((spec.variant * 45f))
                for (q in 0 until 4) {
                    paint.color = palette[q % 4].toArgb()
                    canvas.drawArc(rect, baseRot + q * 90f, 90f, true, paint)
                }
                // Carve iconic 4-point concave astroid star in badge plum
                val star = buildAstroidAndroidPath(cx, cy, innerR * 0.98f, baseRot)
                paint.color = badgeColor.toArgb()
                canvas.drawPath(star, paint)
            }

            CoverPatternFamily.DOT_GRID -> {
                // Colorful Bauhaus 12-dot rounded diamond matrix (zero clipped edges)
                val grid = 4
                val step = (innerR * 1.92f) / grid
                val dotR = step * 0.42f
                val startX = cx - (grid - 1) * step * 0.5f
                val startY = cy - (grid - 1) * step * 0.5f
                paint.style = Paint.Style.FILL
                var idx = spec.variant
                for (row in 0 until grid) {
                    for (col in 0 until grid) {
                        val isCorner = (row == 0 || row == grid - 1) && (col == 0 || col == grid - 1)
                        if (isCorner) continue
                        val px = startX + col * step
                        val py = startY + row * step
                        val baseCol = palette[idx % 4]
                        val altCol = palette[(idx + 1) % 4]
                        paint.shader = LinearGradient(
                            px - dotR, py - dotR, px + dotR, py + dotR,
                            baseCol.toArgb(), altCol.toArgb(),
                            Shader.TileMode.CLAMP
                        )
                        canvas.drawCircle(px, py, dotR, paint)
                        idx++
                    }
                }
                paint.shader = null
            }

            CoverPatternFamily.SUNBURST -> {
                // Bold Bauhaus segmented color-wheel donut (outer & optional inner counter-rotated wheel)
                val outerRect = RectF(cx - innerR, cy - innerR, cx + innerR, cy + innerR)
                val midR = innerR * 0.62f
                val midRect = RectF(cx - midR, cy - midR, cx + midR, cy + midR)
                val holeR = innerR * 0.34f
                paint.style = Paint.Style.FILL

                val baseAngle = (spec.variant * 45f)
                val wedges = 4
                val sweep = 360f / wedges
                for (i in 0 until wedges) {
                    paint.color = palette[i % 4].toArgb()
                    canvas.drawArc(outerRect, baseAngle + i * sweep, sweep, true, paint)
                }
                if (spec.density % 2 == 0) {
                    // Inner counter-rotated segmented ring like Row 1 Col 3 of docs/covers.jpg
                    for (i in 0 until wedges) {
                        paint.color = palette[(i + 2) % 4].toArgb()
                        canvas.drawArc(midRect, baseAngle + 90f + i * sweep, sweep, true, paint)
                    }
                    paint.color = badgeColor.toArgb()
                    canvas.drawCircle(cx, cy, innerR * 0.25f, paint)
                } else {
                    paint.color = badgeColor.toArgb()
                    canvas.drawCircle(cx, cy, holeR, paint)
                }
            }

            CoverPatternFamily.LAYERED_ARCS -> {
                // Four-corner nested rainbow arc fans carving out a crisp central diamond star
                canvas.save()
                canvas.clipPath(circleClip)
                val offset = innerR * 1.00f
                val cornerAngles = floatArrayOf(0f, 90f, 180f, 270f)
                val fanCount = 5
                paint.style = Paint.Style.STROKE
                paint.strokeCap = Paint.Cap.ROUND
                paint.strokeWidth = innerR * 0.068f
                cornerAngles.forEachIndexed { cIdx, deg ->
                    val rad = Math.toRadians(deg.toDouble() + 45.0)
                    val acx = cx + cos(rad).toFloat() * offset
                    val acy = cy + sin(rad).toFloat() * offset
                    for (f in 0 until fanCount) {
                        val r = innerR * (0.28f + f * 0.145f)
                        paint.color = blendColor(palette[cIdx % 4], palette[(cIdx + 1) % 4], f.toFloat() / (fanCount - 1)).toArgb()
                        canvas.drawCircle(acx, acy, r, paint)
                    }
                }
                canvas.restore()
            }
        }

        return bitmap
    }

    internal fun buildAstroidAndroidPath(cx: Float, cy: Float, r: Float, rotDeg: Float): AndroidPath {
        val path = AndroidPath()
        val pts = 4
        val verts = Array(pts) { i ->
            val a = Math.toRadians((rotDeg + i * 90f).toDouble())
            (cx + cos(a).toFloat() * r) to (cy + sin(a).toFloat() * r)
        }
        path.moveTo(verts[0].first, verts[0].second)
        for (i in 0 until pts) {
            val next = verts[(i + 1) % pts]
            path.quadTo(cx, cy, next.first, next.second)
        }
        path.close()
        return path
    }

    internal fun buildAstroidPath(cx: Float, cy: Float, r: Float, rotDeg: Float): Path {
        val path = Path()
        val pts = 4
        val verts = Array(pts) { i ->
            val a = Math.toRadians((rotDeg + i * 90f).toDouble())
            Offset(cx + cos(a).toFloat() * r, cy + sin(a).toFloat() * r)
        }
        path.moveTo(verts[0].x, verts[0].y)
        for (i in 0 until pts) {
            val next = verts[(i + 1) % pts]
            path.quadraticTo(cx, cy, next.x, next.y)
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

    internal fun buildDiagonalWaveRibbon(cx: Float, cy: Float, innerR: Float, baseY: Float, spec: CoverSpec, layerIndex: Int): Path {
        val path = Path()
        val pts = 28
        for (j in 0..pts) {
            val t = j.toFloat() / pts
            val x = (cx - innerR * 1.18f) + t * (innerR * 2.36f)
            val y = baseY + sin(t * PI * 3.0 + spec.variant * 0.8 + layerIndex * 0.18).toFloat() * (innerR * 0.105f)
            if (j == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        return path
    }
}

/**
 * Lightweight, zero-animation, zero-blur procedural station cover art inspired by
 * Aiream's signature midnight-plum Bauhaus geometric rosette badges.
 */
@Composable
fun StationCoverArt(
    stationName: String,
    streamUrl: String,
    modifier: Modifier = Modifier,
    showRosetteRim: Boolean = false
) {
    val spec = remember(streamUrl) { CoverArtGenerator.specFor(streamUrl) }
    val accentD = remember(spec) { CoverArtGenerator.fourthAccent(spec) }

    Box(
        modifier = modifier
            .semantics { contentDescription = stationName }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val s = min(w, h)
                val cx = w * 0.5f
                val cy = h * 0.5f
                val innerR = s * 0.372f
                val palette = listOf(spec.accentA, spec.accentB, spec.accentC, accentD)
                val badgeColor = CoverArtGenerator.blendColor(CoverArtGenerator.BADGE_BASE, spec.bgStart, 0.22f)

                val haloBrush = Brush.radialGradient(
                    colors = listOf(spec.accentA.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = s * 0.54f
                )

                val circleClipPath = Path().apply {
                    addOval(Rect(Offset(cx - innerR, cy - innerR), Size(innerR * 2f, innerR * 2f)))
                }

                // Pattern-specific cached paths & brushes
                val waveRibbonBrush = Brush.linearGradient(
                    colors = listOf(spec.accentA, spec.accentB, spec.accentC, accentD),
                    start = Offset(cx - innerR, cy - innerR),
                    end = Offset(cx + innerR, cy + innerR)
                )
                val cachedWaves = if (spec.pattern == CoverPatternFamily.WAVES) {
                    val stripeCount = 6
                    val span = innerR * 1.95f
                    val stepY = span / (stripeCount - 1)
                    List(stripeCount) { i ->
                        CoverArtGenerator.buildDiagonalWaveRibbon(
                            cx, cy, innerR,
                            (cy - span * 0.5f) + i * stepY,
                            spec, i
                        )
                    }
                } else emptyList()

                val ringBrushes = if (spec.pattern == CoverPatternFamily.CONCENTRIC_RINGS) {
                    val ringCount = 4 + (spec.density % 2)
                    List(ringCount) { i ->
                        Brush.sweepGradient(
                            colors = listOf(
                                palette[i % 4],
                                palette[(i + 1) % 4],
                                palette[(i + 2) % 4],
                                palette[(i + 3) % 4],
                                palette[i % 4]
                            ),
                            center = Offset(cx, cy)
                        )
                    }
                } else emptyList()

                val swirlBrush = if (spec.pattern == CoverPatternFamily.BLOBS) {
                    Brush.sweepGradient(
                        colors = listOf(spec.accentA, spec.accentB, spec.accentC, accentD, spec.accentA),
                        center = Offset(cx, cy)
                    )
                } else null

                val prismVerts = if (spec.pattern == CoverPatternFamily.EQUALIZER_BARS) {
                    val r = innerR * 0.96f
                    Array(6) { i ->
                        val a = Math.toRadians(-90.0 + i * 60.0)
                        Offset(cx + cos(a).toFloat() * r, cy + sin(a).toFloat() * r)
                    }
                } else emptyArray()

                val topFacePath = if (prismVerts.isNotEmpty()) Path().apply {
                    moveTo(cx, cy); lineTo(prismVerts[5].x, prismVerts[5].y); lineTo(prismVerts[0].x, prismVerts[0].y); lineTo(prismVerts[1].x, prismVerts[1].y); close()
                } else null
                val rightFacePath = if (prismVerts.isNotEmpty()) Path().apply {
                    moveTo(cx, cy); lineTo(prismVerts[1].x, prismVerts[1].y); lineTo(prismVerts[2].x, prismVerts[2].y); lineTo(prismVerts[3].x, prismVerts[3].y); close()
                } else null
                val leftFacePath = if (prismVerts.isNotEmpty()) Path().apply {
                    moveTo(cx, cy); lineTo(prismVerts[3].x, prismVerts[3].y); lineTo(prismVerts[4].x, prismVerts[4].y); lineTo(prismVerts[5].x, prismVerts[5].y); close()
                } else null

                val astroidPath = if (spec.pattern == CoverPatternFamily.MATERIAL_SHAPES) {
                    CoverArtGenerator.buildAstroidPath(cx, cy, innerR * 0.98f, spec.variant * 45f)
                } else null

                val cachedRimStrokePx = (s * 0.028f).coerceAtLeast(1.8f)
                val cachedRimPath = if (showRosetteRim) {
                    ScallopedRosetteShape.buildPath(
                        cx = cx,
                        cy = cy,
                        dim = s,
                        insetPx = cachedRimStrokePx * 0.45f
                    )
                } else null
                val cachedRimBrush = Brush.linearGradient(
                    colors = listOf(spec.accentA, spec.accentB, spec.accentC),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )

                onDrawBehind {
                    drawRect(color = badgeColor)
                    drawRect(brush = haloBrush)

                    when (spec.pattern) {
                        CoverPatternFamily.WAVES -> {
                            clipPath(circleClipPath) {
                                rotate(degrees = (spec.angleDeg % 90f) - 45f, pivot = Offset(cx, cy)) {
                                    val stroke = Stroke(width = innerR * 0.145f, cap = StrokeCap.Round)
                                    for (path in cachedWaves) {
                                        drawPath(path = path, brush = waveRibbonBrush, style = stroke)
                                    }
                                }
                            }
                        }

                        CoverPatternFamily.CONCENTRIC_RINGS -> {
                            val ringCount = ringBrushes.size
                            val minR = innerR * 0.24f
                            val maxR = innerR * 0.96f
                            val pitch = (maxR - minR) / ringCount.coerceAtLeast(1)
                            val strokeW = pitch * 0.62f
                            for (i in 0 until ringCount) {
                                val r = minR + i * pitch + pitch * 0.35f
                                rotate(degrees = spec.angleDeg + i * 52f, pivot = Offset(cx, cy)) {
                                    drawCircle(
                                        brush = ringBrushes[i],
                                        radius = r,
                                        center = Offset(cx, cy),
                                        style = Stroke(width = strokeW)
                                    )
                                }
                            }
                            drawCircle(color = badgeColor, radius = minR * 0.68f, center = Offset(cx, cy))
                        }

                        CoverPatternFamily.BLOBS -> {
                            val outerR = innerR * 0.94f
                            val holeR = innerR * 0.34f
                            if (swirlBrush != null) {
                                rotate(degrees = spec.angleDeg, pivot = Offset(cx, cy)) {
                                    drawCircle(brush = swirlBrush, radius = outerR, center = Offset(cx, cy))
                                }
                            }
                            for (i in 0..2) {
                                val ox = cos((spec.angleDeg + i * 120f) * PI / 180.0).toFloat() * (innerR * 0.08f)
                                val oy = sin((spec.angleDeg + i * 120f) * PI / 180.0).toFloat() * (innerR * 0.08f)
                                drawCircle(
                                    color = palette[i % 4].copy(alpha = 0.42f),
                                    radius = innerR * (0.56f + i * 0.10f),
                                    center = Offset(cx + ox, cy + oy),
                                    style = Stroke(width = innerR * (0.14f - i * 0.02f))
                                )
                            }
                            drawCircle(color = badgeColor, radius = holeR, center = Offset(cx, cy))
                        }

                        CoverPatternFamily.EQUALIZER_BARS -> {
                            if (topFacePath != null && rightFacePath != null && leftFacePath != null) {
                                drawPath(
                                    topFacePath,
                                    brush = Brush.linearGradient(
                                        colors = listOf(spec.accentB, spec.accentC),
                                        start = prismVerts[5],
                                        end = prismVerts[1]
                                    )
                                )
                                drawPath(
                                    rightFacePath,
                                    brush = Brush.linearGradient(
                                        colors = listOf(accentD, spec.accentA),
                                        start = prismVerts[1],
                                        end = prismVerts[3]
                                    )
                                )
                                drawPath(
                                    leftFacePath,
                                    brush = Brush.linearGradient(
                                        colors = listOf(spec.accentA, spec.accentB),
                                        start = prismVerts[4],
                                        end = Offset(cx, cy)
                                    )
                                )
                                val seam = Color.White.copy(alpha = 0.24f)
                                val seamW = s * 0.008f
                                drawLine(seam, Offset(cx, cy), prismVerts[1], seamW)
                                drawLine(seam, Offset(cx, cy), prismVerts[3], seamW)
                                drawLine(seam, Offset(cx, cy), prismVerts[5], seamW)
                            }
                        }

                        CoverPatternFamily.MATERIAL_SHAPES -> {
                            val baseRot = spec.variant * 45f
                            val topLeft = Offset(cx - innerR, cy - innerR)
                            val arcSize = Size(innerR * 2f, innerR * 2f)
                            for (q in 0 until 4) {
                                drawArc(
                                    color = palette[q % 4],
                                    startAngle = baseRot + q * 90f,
                                    sweepAngle = 90f,
                                    useCenter = true,
                                    topLeft = topLeft,
                                    size = arcSize
                                )
                            }
                            if (astroidPath != null) {
                                drawPath(astroidPath, color = badgeColor)
                            }
                        }

                        CoverPatternFamily.DOT_GRID -> {
                            val grid = 4
                            val step = (innerR * 1.92f) / grid
                            val dotR = step * 0.42f
                            val startX = cx - (grid - 1) * step * 0.5f
                            val startY = cy - (grid - 1) * step * 0.5f
                            var idx = spec.variant
                            for (row in 0 until grid) {
                                for (col in 0 until grid) {
                                    val isCorner = (row == 0 || row == grid - 1) && (col == 0 || col == grid - 1)
                                    if (isCorner) continue
                                    val px = startX + col * step
                                    val py = startY + row * step
                                    drawCircle(
                                        brush = Brush.linearGradient(
                                            colors = listOf(palette[idx % 4], palette[(idx + 1) % 4]),
                                            start = Offset(px - dotR, py - dotR),
                                            end = Offset(px + dotR, py + dotR)
                                        ),
                                        radius = dotR,
                                        center = Offset(px, py)
                                    )
                                    idx++
                                }
                            }
                        }

                        CoverPatternFamily.SUNBURST -> {
                            val baseAngle = spec.variant * 45f
                            val outerTopLeft = Offset(cx - innerR, cy - innerR)
                            val outerSize = Size(innerR * 2f, innerR * 2f)
                            for (i in 0 until 4) {
                                drawArc(
                                    color = palette[i % 4],
                                    startAngle = baseAngle + i * 90f,
                                    sweepAngle = 90f,
                                    useCenter = true,
                                    topLeft = outerTopLeft,
                                    size = outerSize
                                )
                            }
                            if (spec.density % 2 == 0) {
                                val midR = innerR * 0.62f
                                val midTopLeft = Offset(cx - midR, cy - midR)
                                val midSize = Size(midR * 2f, midR * 2f)
                                for (i in 0 until 4) {
                                    drawArc(
                                        color = palette[(i + 2) % 4],
                                        startAngle = baseAngle + 90f + i * 90f,
                                        sweepAngle = 90f,
                                        useCenter = true,
                                        topLeft = midTopLeft,
                                        size = midSize
                                    )
                                }
                                drawCircle(color = badgeColor, radius = innerR * 0.25f, center = Offset(cx, cy))
                            } else {
                                drawCircle(color = badgeColor, radius = innerR * 0.34f, center = Offset(cx, cy))
                            }
                        }

                        CoverPatternFamily.LAYERED_ARCS -> {
                            clipPath(circleClipPath) {
                                val offset = innerR * 1.00f
                                val cornerAngles = floatArrayOf(0f, 90f, 180f, 270f)
                                val fanCount = 5
                                val stroke = Stroke(width = innerR * 0.068f, cap = StrokeCap.Round)
                                cornerAngles.forEachIndexed { cIdx, deg ->
                                    val rad = Math.toRadians(deg.toDouble() + 45.0)
                                    val acx = cx + cos(rad).toFloat() * offset
                                    val acy = cy + sin(rad).toFloat() * offset
                                    for (f in 0 until fanCount) {
                                        val r = innerR * (0.28f + f * 0.145f)
                                        drawCircle(
                                            color = CoverArtGenerator.blendColor(
                                                palette[cIdx % 4],
                                                palette[(cIdx + 1) % 4],
                                                f.toFloat() / (fanCount - 1)
                                            ),
                                            radius = r,
                                            center = Offset(acx, acy),
                                            style = stroke
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (cachedRimPath != null) {
                        drawPath(
                            path = cachedRimPath,
                            brush = cachedRimBrush,
                            style = Stroke(width = cachedRimStrokePx)
                        )
                    }
                }
            }
            .fillMaxSize()
    )
}

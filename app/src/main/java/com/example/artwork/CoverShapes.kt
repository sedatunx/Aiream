package com.example.artwork

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Material 3 Expressive 8-lobe wavy scalloped rosette shape matching the Aiream app logo.
 */
object ScallopedRosetteShape : Shape {
    const val LOBES = 8
    const val SEGMENTS = 160
    const val BASE_RADIUS_RATIO = 0.4677f
    const val AMPLITUDE_RATIO = 0.0323f

    /** Inner inscribed radius ratio safely inside all 8 petal valleys (0.4354f). */
    const val SAFE_INNER_RADIUS_RATIO = 0.42f

    fun buildPath(
        cx: Float,
        cy: Float,
        dim: Float,
        insetPx: Float = 0f,
        segments: Int = SEGMENTS
    ): Path {
        val path = Path()
        val baseR = (dim * BASE_RADIUS_RATIO - insetPx).coerceAtLeast(0f)
        val amp = dim * AMPLITUDE_RATIO
        val step = (2.0 * PI) / segments

        for (i in 0 until segments) {
            val angle = -PI / 2.0 + i * step
            val radius = baseR + amp * cos(LOBES * (angle + PI / 2.0)).toFloat()
            val x = cx + radius * cos(angle).toFloat()
            val y = cy + radius * sin(angle).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline = Outline.Generic(
        buildPath(
            cx = size.width / 2f,
            cy = size.height / 2f,
            dim = min(size.width, size.height)
        )
    )
}

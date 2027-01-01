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
    private const val LOBES = 8
    private const val SEGMENTS = 160
    private const val BASE_RADIUS_RATIO = 0.4677f
    private const val AMPLITUDE_RATIO = 0.0323f

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val dim = min(size.width, size.height)
        val baseR = dim * BASE_RADIUS_RATIO
        val amp = dim * AMPLITUDE_RATIO
        val step = (2.0 * PI) / SEGMENTS

        for (i in 0 until SEGMENTS) {
            val angle = -PI / 2.0 + i * step
            val radius = baseR + amp * cos(LOBES * (angle + PI / 2.0)).toFloat()
            val x = cx + radius * cos(angle).toFloat()
            val y = cy + radius * sin(angle).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

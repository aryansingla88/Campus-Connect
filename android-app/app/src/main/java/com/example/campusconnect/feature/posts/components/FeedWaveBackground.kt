package com.example.campusconnect.feature.posts.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp

internal val FeedWarmSurfaceColor = Color(0xFFFFF9F8)
private val WavePeach = Color(0xFFF6D9CB)
private val WaveBlush = Color(0xFFFFEEE8)

/** A warm page surface with a few softly blended waves behind the feed header. */
@Composable
fun FeedWaveBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(FeedWarmSurfaceColor)

        // Keep the decoration anchored to the header/topic area while sizing its
        // contours against the available width, so narrow and wide phones retain
        // the same proportions without stretching a bitmap.
        val width = size.width
        val height = 225.dp.toPx().coerceAtMost(size.height)
        val ribbonBrush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0f to WaveBlush.copy(alpha = 0.04f),
                0.38f to WaveBlush.copy(alpha = 0.14f),
                0.76f to WavePeach.copy(alpha = 0.28f),
                1f to WavePeach.copy(alpha = 0.16f)
            ),
            startX = 0f,
            endX = width
        )

        fun ribbon(startY: Float, thickness: Float, phase: Float): Path = Path().apply {
            // Upper edge: a long, shallow curve with a gentle dip and rise.
            moveTo(0f, startY)
            cubicTo(
                width * 0.17f, startY - height * (0.035f + phase),
                width * 0.34f, startY + height * (0.035f - phase),
                width * 0.54f, startY - height * 0.015f
            )
            cubicTo(
                width * 0.73f, startY - height * 0.08f,
                width * 0.87f, startY - height * 0.17f,
                width, startY - height * 0.13f
            )

            // Return along a nearby curve to make a narrow ribbon rather than a
            // large polygonal wash. The bottom edge follows the same silhouette.
            lineTo(width, startY - height * 0.13f + thickness)
            cubicTo(
                width * 0.87f, startY - height * 0.17f + thickness,
                width * 0.73f, startY - height * 0.08f + thickness,
                width * 0.54f, startY - 0.015f * height + thickness
            )
            cubicTo(
                width * 0.34f, startY + height * (0.035f - phase) + thickness,
                width * 0.17f, startY - height * (0.035f + phase) + thickness,
                0f, startY + thickness
            )
            close()
        }

        // Offset the contours slightly to form subtle, parallel bands like the
        // reference. Their low-opacity colors blend into the surface at the left.
        drawPath(ribbon(startY = height * 0.34f, thickness = height * 0.11f, phase = 0f), ribbonBrush)
        drawPath(ribbon(startY = height * 0.50f, thickness = height * 0.085f, phase = 0.018f), ribbonBrush)
        drawPath(ribbon(startY = height * 0.66f, thickness = height * 0.06f, phase = -0.012f), ribbonBrush)
    }
}

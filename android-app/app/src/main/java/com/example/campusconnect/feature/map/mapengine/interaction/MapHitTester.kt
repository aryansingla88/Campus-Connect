package com.example.campusconnect.feature.map.mapengine.interaction

import androidx.compose.ui.geometry.Offset
import android.graphics.Paint
import com.example.campusconnect.feature.map.mapengine.model.MapMarkerItem
import com.example.campusconnect.feature.map.mapengine.model.MarkerType
import com.example.campusconnect.feature.map.mapengine.styling.MarkerStyleConfig
import com.example.campusconnect.feature.map.mapengine.styling.MarkerStyleResolver
import com.example.campusconnect.feature.map.mapengine.coordinates.MapCoordinateTransform
import com.example.campusconnect.feature.map.mapengine.viewport.ImageBounds
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

object MapHitTester {
    /**
     * Hit tests a screen tap against a list of markers positioned on the map.
     * Returns the topmost marker in draw order whose hit-box contains the tap point.
     */
    fun <T : MapMarkerItem> findTappedMarker(
        tap: Offset,
        tappableMarkers: List<T>,
        bounds: ImageBounds,
        scale: Float,
        offset: Offset,
        prioritySelector: (T) -> Int = { 0 },
        labelVisibility: Map<String, Boolean> = emptyMap(),
        density: Float = 1f
    ): T? {
        return tappableMarkers.asReversed().firstOrNull { marker ->
            val markerPosition = MapCoordinateTransform.imageToScreen(
                x = marker.x,
                y = marker.y,
                bounds = bounds,
                scale = scale,
                offset = offset
            )

            val dx = markerPosition.x - tap.x
            val dy = markerPosition.y - tap.y

            val distanceSq = dx.pow(2) + dy.pow(2)
            val hitRadius = MarkerStyleConfig.getHitRadius(
                marker.type, prioritySelector(marker), marker.isSelected
            )
            distanceSq <= hitRadius.pow(2) ||
                    (labelVisibility[marker.id] != false && isMarkerLabelTapped(
                        marker = marker,
                        tap = tap,
                        position = markerPosition,
                        scale = scale,
                        priority = prioritySelector(marker),
                        density = density
                    ))
        }
    }

    private fun isMarkerLabelTapped(
        marker: MapMarkerItem,
        tap: Offset,
        position: Offset,
        scale: Float,
        priority: Int,
        density: Float
    ): Boolean = when (marker.type) {
        MarkerType.POI -> {
            val style = MarkerStyleResolver.resolve(
                marker = marker,
                zoom = scale,
                priority = priority,
                isHighlighted = priority >= 4
            )
            val labelSize = style.labelTextSize
            val paint = Paint().apply { textSize = labelSize }
            val labelWidth = paint.measureText(marker.label) + 22f
            val labelHeight = if (priority >= 4) 30f else 26f
            val left = position.x + style.radius + 8f
            val top = position.y - labelHeight / 2f
            tap.x in left..(left + labelWidth) && tap.y in top..(top + labelHeight)
        }
        MarkerType.EVENT -> {
            val dp = density.coerceAtLeast(0.1f)
            val titleWidth = marker.label.length * 11f * dp * 0.56f
            val subtitleWidth = marker.subLabel.length * 9f * dp * 0.56f
            val width = min(170f * dp, max(titleWidth, subtitleWidth) + 36f * dp)
            val radius = MarkerStyleConfig.calculateRadius(
                type = MarkerType.EVENT,
                priority = priority,
                isSelected = marker.isSelected
            )
            val pinRadius = (radius + ((scale - 1f).coerceIn(0f, 2f) * 2.2f)).coerceIn(8f, 30f) * 1.4f
            val top = position.y - pinRadius * 0.15f + pinRadius * 1.75f + 6f * dp
            val height = (if (marker.subLabel.isEmpty()) 21f else 34f) * dp
            tap.x in (position.x - width / 2f)..(position.x + width / 2f) &&
                    tap.y in top..(top + height)
        }
        else -> false
    }


    /**
     * Converts a screen coordinate into map image pixel coordinates (0..MAP_IMAGE_WIDTH, 0..MAP_IMAGE_HEIGHT).
     */
    fun screenToImageCoordinates(
        tap: Offset,
        bounds: ImageBounds,
        scale: Float,
        offset: Offset
    ): Offset {
        return MapCoordinateTransform.screenToImage(
            point = tap,
            bounds = bounds,
            scale = scale,
            offset = offset
        )
    }
}

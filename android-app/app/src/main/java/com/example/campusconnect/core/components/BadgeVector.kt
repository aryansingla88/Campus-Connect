
package com.example.campusconnect.core.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val BadgeVector: ImageVector
    get() = ImageVector.Builder(
        name = "BadgeVector",
        defaultWidth = 48.dp,
        defaultHeight = 48.dp,
        viewportWidth = 48f,
        viewportHeight = 48f
    ).apply {

        // Left ribbon
        path(fill = SolidColor(Color(0xFF64748B))) {
            moveTo(13f, 33f)
            lineTo(9f, 46f)
            lineTo(17f, 42f)
            lineTo(22f, 45f)
            lineTo(24f, 35f)
            close()
        }

        // Right ribbon
        path(fill = SolidColor(Color(0xFF64748B))) {
            moveTo(35f, 33f)
            lineTo(39f, 46f)
            lineTo(31f, 42f)
            lineTo(26f, 45f)
            lineTo(24f, 35f)
            close()
        }

        // Outer rosette
        path(fill = SolidColor(Color(0xFF64748B))) {
            moveTo(24f, 2f)
            curveTo(28f, 2f, 29f, 7f, 33f, 7f)
            curveTo(38f, 6f, 40f, 11f, 39f, 16f)
            curveTo(44f, 20f, 44f, 25f, 40f, 29f)
            curveTo(41f, 34f, 38f, 38f, 33f, 38f)
            curveTo(29f, 43f, 27f, 45f, 24f, 45f)
            curveTo(20f, 45f, 18f, 40f, 14f, 40f)
            curveTo(9f, 41f, 7f, 36f, 8f, 31f)
            curveTo(3f, 27f, 3f, 22f, 8f, 18f)
            curveTo(7f, 13f, 10f, 9f, 15f, 9f)
            curveTo(19f, 5f, 20f, 2f, 24f, 2f)
            close()
        }

        // White inner circle
        path(fill = SolidColor(Color.White)) {
            moveTo(24f, 10f)
            arcTo(14f, 14f, 0f, false, true, 24f, 38f)
            arcTo(14f, 14f, 0f, false, true, 24f, 10f)
            close()
        }

        // Central star
        path(fill = SolidColor(Color(0xFF64748B))) {
            moveTo(24f, 14f)
            lineTo(27f, 20f)
            lineTo(34f, 21f)
            lineTo(29f, 26f)
            lineTo(30f, 33f)
            lineTo(24f, 30f)
            lineTo(18f, 33f)
            lineTo(19f, 26f)
            lineTo(14f, 21f)
            lineTo(21f, 20f)
            close()
        }
    }.build()

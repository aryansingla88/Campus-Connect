package com.example.campusconnect.feature.profile.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs

/** Observes pulls that begin on the static profile header without consuming its gestures. */
@Composable
fun Modifier.profileHeaderPullGesture(
    enabled: Boolean,
    onPull: () -> Unit
): Modifier {
    val currentOnPull by rememberUpdatedState(onPull)
    return pointerInput(enabled) {
        if (!enabled) return@pointerInput

        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var previous = down.position
            var totalX = 0f
            var totalY = 0f
            var triggered = false
            var released = false

            while (!released) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                val position = change.position
                totalX += position.x - previous.x
                totalY += position.y - previous.y
                previous = position

                if (!triggered && totalY > viewConfiguration.touchSlop * 2f && totalY > abs(totalX) * 1.25f) {
                    currentOnPull()
                    triggered = true
                }
                released = !change.pressed
            }
        }
    }
}

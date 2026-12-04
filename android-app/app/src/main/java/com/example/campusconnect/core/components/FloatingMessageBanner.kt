package com.example.campusconnect.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import kotlinx.coroutines.delay

@Composable
fun FloatingMessageBanner(

    visible: Boolean,

    message: String,

    onDismiss: () -> Unit,
    prominent: Boolean = false,
    title: String? = null,
    durationMillis: Long = 3_000L,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {

    if (!visible) return

    var progress by remember(message) {

        mutableStateOf(1f)
    }

    LaunchedEffect(message) {

        progress = 1f

        val steps = 100
        val stepDelay = (durationMillis / steps).coerceAtLeast(1L)
        for (i in steps downTo 0) {
            progress = i / steps.toFloat()
            delay(stepDelay)
        }

        onDismiss()
    }
    /*
I am using Popup() here because normal composables still belong to the
screen layout hierarchy, whereas Popup creates a separate overlay layer
above the screen content. This makes the banner behave like a true
floating notification instead of a normal stacked UI element.
*/

    Popup(

        alignment = Alignment.TopCenter
    ) {

        Card(


            modifier = (if (prominent) {
                Modifier.widthIn(min = 320.dp, max = 360.dp)
            } else {
                Modifier.width(300.dp)
            }).padding(top = 70.dp),

            shape = RoundedCornerShape(20.dp),

            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),

            elevation = CardDefaults.cardElevation(
                defaultElevation = 12.dp
            )
        ) {

            Column {
                if (prominent) {
                    Row(
                        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Warning,
                            contentDescription = "Warning",
                            tint = Color(0xFFE85D04),
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        Text(
                            text = title ?: "Complete your registration form",
                            color = Color(0xFF9A3412),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = message,
                        color = Color(0xFF292524),
                        fontSize = 14.sp,
                        modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    )
                } else {
                    Text(
                        text = message,
                        color = Color.Black,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                if (actionLabel != null && onAction != null) {
                    androidx.compose.material3.TextButton(
                        onClick = onAction,
                        modifier = Modifier.align(Alignment.End).padding(horizontal = 8.dp),
                    ) { Text(actionLabel) }
                }

                Box(

                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(4.dp)
                        .background(
                            Color(0xFFFF6B35)
                        )
                )
            }
        }
    }
}

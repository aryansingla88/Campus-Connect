package com.example.campusconnect.feature.registrations.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.Dialog

/** Map-style event registration notice shared by other event entry points. */
@Composable
fun EventRegistrationNoticeDialog(
    title: String,
    message: String,
    buttonLabel: String = "Got it",
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFFFFFBF5),
            tonalElevation = 8.dp,
            shadowElevation = 18.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 26.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier.size(112.dp).background(Color(0xFFFFF0E3), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.EventBusy, contentDescription = null, tint = Color(0xFFEF6C00), modifier = Modifier.size(54.dp))
                }
                Spacer(Modifier.height(22.dp))
                Text(title, color = Color(0xFF242424), fontSize = 23.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Text(message, color = Color(0xFF666666), fontSize = 16.sp, lineHeight = 23.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF6C00), contentColor = Color.White),
                ) { Text(buttonLabel, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

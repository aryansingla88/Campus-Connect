package com.example.campusconnect.feature.common.ui

import android.content.ClipData
import android.content.Context
import android.content.ClipboardManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusconnect.R
import com.example.campusconnect.core.ui.theme.LabelColor
import com.example.campusconnect.core.ui.theme.OrangeBg
import com.example.campusconnect.core.ui.theme.OrangeBorder
import com.example.campusconnect.core.ui.theme.OrangeLight
import com.example.campusconnect.core.ui.theme.OrangePrimary
import com.example.campusconnect.core.ui.theme.White

@Composable
fun NetworkErrorScreen(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    blockSystemBack: Boolean = false,
    isRetrying: Boolean = false,
) {
    val context = LocalContext.current
    var showContacts by remember { mutableStateOf(false) }

    // Back first collapses the in-place contact content. The global blocking variant
    // consumes Back while the backend is unavailable so the user cannot navigate
    // behind the recovery screen.
    BackHandler(enabled = blockSystemBack || showContacts) {
        if (showContacts) showContacts = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF8F2), OrangeBg)))
    ) {
        // Soft wave at the bottom
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(90.dp)
        ) {
            val wave = Path().apply {
                moveTo(0f, size.height * 0.45f)
                cubicTo(
                    size.width * 0.3f, 0f,
                    size.width * 0.6f, size.height * 0.9f,
                    size.width, size.height * 0.3f
                )
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(wave, Color(0xFFFFE3CC).copy(alpha = 0.7f))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 28.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            // Keep the header and card anchored at their original top positions.
            // When contacts are shown, only the card grows downward and pushes Try Again below.
            verticalArrangement = Arrangement.Top
        ) {
            Spacer(Modifier.height(24.dp))
            // Illustration image (res/drawable/network_error_illustration.png)
            Image(
                painter = painterResource(id = R.drawable.network_error_illustration),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(230.dp)
            )

            Spacer(Modifier.height(18.dp))
            Text(
                text = "Couldn’t Load Campus Connect",
                color = LabelColor,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "We’re unable to connect to Campus Connect right now.",
                color = Color(0xFF666666),
                fontSize = 15.sp,
                lineHeight = 22.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(30.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = White,
                border = BorderStroke(1.dp, OrangeBorder),
                shadowElevation = 4.dp
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
                    if (!showContacts) {
                        AdviceRow(
                            icon = {
                                Icon(Icons.Outlined.Wifi, contentDescription = null, tint = OrangePrimary)
                            },
                            title = "Check your connection",
                            subtitle = "Make sure you have a stable internet connection."
                        )
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(OrangeBorder)
                        )
                        AdviceRow(
                            icon = {
                                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = OrangePrimary)
                            },
                            title = "Still not working?",
                            subtitle = "Contact our team directly.",
                            trailing = {
                                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Color(0xFF888888))
                            },
                            onClick = { showContacts = true }
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Contact our team",
                                    color = LabelColor,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Call any of the contacts below for help.",
                                    color = Color(0xFF666666),
                                    fontSize = 13.sp
                                )
                            }
                            TextButton(onClick = { showContacts = false }) {
                                Text("Back", color = OrangePrimary)
                            }
                        }

                        // Example contacts: replace these four names and numbers with the real support contacts.
                        val contacts = listOf(
                            "Aryan" to "7888725439",
                            "Yatharth" to "9458078972",
                            "Pratham" to "9716968496",
                            "Arpit" to "9045140550"
                        )
                        contacts.forEachIndexed { index, contact ->
                            ContactNumberRow(
                                name = contact.first,
                                number = contact.second,
                                onCopy = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(
                                        ClipData.newPlainText("Contact number", contact.second)
                                    )
                                    Toast.makeText(context, "Number copied", Toast.LENGTH_SHORT).show()
                                }
                            )
                            if (index != contacts.lastIndex) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(OrangeBorder.copy(alpha = 0.7f))
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            Spacer(Modifier.height(30.dp))
            Button(
                onClick = onRetry,
                enabled = !isRetrying,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OrangePrimary,
                    contentColor = White,
                    disabledContainerColor = OrangePrimary.copy(alpha = 0.82f),
                    disabledContentColor = White
                )
            ) {
                if (isRetrying) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = White,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(Modifier.size(12.dp))
                    Text("Checking connection…", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(23.dp))
                    Spacer(Modifier.size(12.dp))
                    Text("Try Again", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ContactNumberRow(
    name: String,
    number: String,
    onCopy: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = name,
            color = LabelColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = number,
            color = Color(0xFF666666),
            fontSize = 14.sp
        )
        IconButton(
            onClick = onCopy,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = "Copy $name number",
                tint = OrangePrimary,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun AdviceRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(OrangeLight),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = LabelColor, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, color = Color(0xFF666666), fontSize = 13.sp, lineHeight = 18.sp)
        }
        trailing?.invoke()
    }
}
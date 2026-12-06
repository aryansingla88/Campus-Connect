package com.example.campusconnect.feature.settings.ui.screen

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusconnect.feature.profile.ui.components.PageBg
import com.example.campusconnect.feature.profile.ui.components.TextMuted
import com.example.campusconnect.feature.profile.ui.components.TextPrimary
import com.example.campusconnect.feature.settings.ui.components.*

private enum class AboutDialog(val title: String, val message: String) {
    PRIVACY(
        "Privacy Policy",
        "Campus Connect is designed to help you connect with your campus community. Profile visibility and location-sharing preferences can be managed from Settings. The complete privacy policy will be available here."
    ),
    TERMS(
        "Terms of Service",
        "Please use Campus Connect respectfully and responsibly. The complete Terms of Service will be published here."
    ),
    ACKNOWLEDGEMENTS(
        "Acknowledgements",
        "Campus Connect is made possible by the people who build, test and support it, along with the open-source tools used in the app. A detailed library and contributor list will be provided here."
    )
}

@Composable
fun AboutCampusConnectScreen(
    onBack: () -> Unit
) {
    var activeDialog by remember { mutableStateOf<AboutDialog?>(null) }
    val context = LocalContext.current
    val version = "1.0.0"

    Scaffold(
        containerColor = PageBg,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "About Campus Connect",
                        color = TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "App version, acknowledgements and more",
                    color = TextMuted,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(start = 48.dp)
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .background(IconOrangeBg, RoundedCornerShape(30.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "CC",
                        color = IconOrange,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-4).sp
                    )
                }
                Text(
                    "Campus Connect",
                    color = TextPrimary,
                    fontSize = 29.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    "Your campus, connected.",
                    color = TextMuted,
                    fontSize = 17.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AboutIcon(Icons.Outlined.Info, IconOrange, IconOrangeBg)
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text("Version", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(version, color = TextMuted, fontSize = 15.sp)
                    }
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFE8F9EC), CircleShape)
                            .padding(horizontal = 13.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("✓", color = Color(0xFF16B83A), fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(6.dp))
                            Text("Up to date", color = Color(0xFF16B83A), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            Text(
                "About the app",
                color = TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 6.dp, top = 2.dp, bottom = (-8).dp)
            )
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Text(
                    "A unified platform for campus life at NIT Kurukshetra. Discover events, connect with people, explore the campus and stay updated, all in one place.",
                    color = TextPrimary.copy(alpha = 0.82f),
                    fontSize = 16.sp,
                    lineHeight = 25.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
                )
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        Toast.makeText(context, "Official website link is not configured yet.", Toast.LENGTH_SHORT).show()
                    },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AboutIcon(Icons.Outlined.Language, Color(0xFF2699E8), Color(0xFFE6F4FE))
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text("Official Website", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text("Visit Campus Connect online", color = TextMuted, fontSize = 14.sp)
                    }
                    Icon(Icons.Outlined.OpenInNew, contentDescription = "Open website", tint = TextMuted)
                }
            }

            Text(
                "More",
                color = TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 6.dp, top = 2.dp, bottom = (-8).dp)
            )
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                AboutActionRow(
                    title = "Privacy Policy",
                    subtitle = "How we handle your data",
                    icon = { Icon(Icons.Outlined.Shield, null, tint = Color(0xFF2688F5)) },
                    iconBg = Color(0xFFEAF3FF),
                    onClick = { activeDialog = AboutDialog.PRIVACY }
                )
                AboutDivider()
                AboutActionRow(
                    title = "Terms of Service",
                    subtitle = "Our terms and usage guidelines",
                    icon = { Icon(Icons.Outlined.Description, null, tint = Color(0xFFAA62E8)) },
                    iconBg = Color(0xFFF5EBFF),
                    onClick = { activeDialog = AboutDialog.TERMS }
                )
                AboutDivider()
                AboutActionRow(
                    title = "Acknowledgements",
                    subtitle = "Libraries and tools we use",
                    icon = { Icon(Icons.Outlined.People, null, tint = Color(0xFF20B94B)) },
                    iconBg = Color(0xFFE8F9EC),
                    onClick = { activeDialog = AboutDialog.ACKNOWLEDGEMENTS }
                )
            }
        }
    }

    activeDialog?.let { dialog ->
        AlertDialog(
            onDismissRequest = { activeDialog = null },
            title = { Text(dialog.title, fontWeight = FontWeight.Bold) },
            text = { Text(dialog.message, color = TextMuted) },
            confirmButton = {
                TextButton(onClick = { activeDialog = null }) { Text("Got it") }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
}

@Composable
private fun AboutIcon(
    image: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    background: Color
) {
    Box(
        modifier = Modifier.size(64.dp).background(background, RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(image, contentDescription = null, tint = tint, modifier = Modifier.size(30.dp))
    }
}

@Composable
private fun AboutActionRow(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    iconBg: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(64.dp).background(iconBg, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) { icon() }
        Column(Modifier.weight(1f).padding(start = 16.dp)) {
            Text(title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = TextMuted, fontSize = 14.sp)
        }
        Text("›", color = TextMuted, fontSize = 30.sp)
    }
}

@Composable
private fun AboutDivider() {
    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
}

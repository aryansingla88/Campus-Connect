package com.example.campusconnect.feature.map.ui.components.markers

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.PersonAddAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusconnect.core.components.AppAvatar
import com.example.campusconnect.feature.map.model.MapUserProfile
import com.example.campusconnect.feature.profile.model.ConnectionStatus
import com.example.campusconnect.feature.profile.model.HonorType
import com.example.campusconnect.feature.profile.model.ProfileHonor

private val OrangePrimary = Color(0xFFFF6F00)
private val TextDark = Color(0xFF222222)
private val TextMuted = Color(0xFF6F6F6F)
private val DividerColor = Color(0xFFBDBDBD)
private val PendingGray = Color(0xFFE9E9E9)
private val PendingIconGray = Color(0xFF747474)
private val ConnectedGreen = Color(0xFF2E9D58)

@Composable
fun UserMarkerDialog(
    profile: MapUserProfile,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {},
    onAddFriendClick: () -> Unit = {},
    onProfileClick: (Int) -> Unit = {}
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.05f))
                .clickable { onDismiss() }
        )

        GrainOverlay(modifier = Modifier.fillMaxSize())

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            MutualsPill(
                count = profile.mutualFriendsCount,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 52.dp)
                    .offset(y = (-40).dp)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFCF7)),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color(0xFFFFD8A1),
                                    0.22f to Color(0xFFFFF0D9),
                                    0.48f to Color(0xFFFFFCF8),
                                    1.0f to Color.White
                                )
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clickable { onProfileClick(profile.id) }
                        ) {
                            AppAvatar(
                                entityId = profile.id,
                                displayName = profile.fullName,
                                imageUrl = profile.avatarUrl,
                                size = 90.dp,
                                modifier = Modifier.border(2.dp, OrangePrimary, CircleShape)
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                        ) {
                            Text(
                                text = profile.fullName,
                                color = TextDark,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "${profile.course} • ${profile.batch}",
                                color = TextDark,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        val connectionStatus = profile.connectionStatus
                        val connectButtonColor = when (connectionStatus) {
                            ConnectionStatus.NOT_CONNECTED -> OrangePrimary
                            ConnectionStatus.PENDING -> PendingGray
                            ConnectionStatus.CONNECTED -> ConnectedGreen
                        }
                        val connectIcon = when (connectionStatus) {
                            ConnectionStatus.NOT_CONNECTED -> Icons.Outlined.PersonAddAlt
                            ConnectionStatus.PENDING -> Icons.Default.AccessTime
                            ConnectionStatus.CONNECTED -> Icons.Default.Check
                        }
                        val connectIconColor = when (connectionStatus) {
                            ConnectionStatus.NOT_CONNECTED,
                            ConnectionStatus.CONNECTED -> Color.White
                            ConnectionStatus.PENDING -> PendingIconGray
                        }
                        val connectDescription = when (connectionStatus) {
                            ConnectionStatus.NOT_CONNECTED -> "Add Friend"
                            ConnectionStatus.PENDING -> "Connection Pending"
                            ConnectionStatus.CONNECTED -> "Already Connected"
                        }

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .offset(y = (-10).dp)
                                .shadow(
                                    elevation = if (connectionStatus == ConnectionStatus.NOT_CONNECTED) 7.dp else 0.dp,
                                    shape = RoundedCornerShape(15.dp),
                                    ambientColor = Color(0xFFB94C0A).copy(alpha = 0.25f),
                                    spotColor = Color(0xFFB94C0A).copy(alpha = 0.35f)
                                )
                                .clip(RoundedCornerShape(15.dp))
                                .background(
                                    if (connectionStatus == ConnectionStatus.NOT_CONNECTED) {
                                        Color(0xFFFF7A16)
                                    } else {
                                        connectButtonColor
                                    }
                                )
                                .then(
                                    if (connectionStatus == ConnectionStatus.NOT_CONNECTED) {
                                        Modifier.border(
                                            width = 1.dp,
                                            brush = Brush.verticalGradient(
                                                listOf(Color.White.copy(alpha = 0.75f), Color(0xFFD94F00))
                                            ),
                                            shape = RoundedCornerShape(15.dp)
                                        )
                                    } else Modifier
                                )
                                .then(
                                    if (connectionStatus == ConnectionStatus.NOT_CONNECTED) {
                                        Modifier.clickable { onAddFriendClick() }
                                    } else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = connectIcon,
                                contentDescription = connectDescription,
                                tint = connectIconColor,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = profile.description,
                        color = TextDark,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    AchievementSection(
                        badges = profile.badges,
                        medals = profile.medals
                    )
                }
            }
        }
    }
}

@Composable
private fun AchievementSection(
    badges: List<ProfileHonor>,
    medals: List<ProfileHonor>
) {
    if (badges.isEmpty() && medals.isEmpty()) return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (badges.isNotEmpty()) {
            AchievementColumn(
                title = "Badges",
                modifier = Modifier.width(126.dp)
            ) {
                badges.take(3).forEach { badge ->
                    AppAvatar(
                        entityId = badge.honorId,
                        displayName = badge.title,
                        imageUrl = badge.iconUrl,
                        size = 30.dp,
                        honorType = com.example.campusconnect.core.components.AvatarHonorType.BADGE
                    )
                }
            }
        }

        if (badges.isNotEmpty() && medals.isNotEmpty()) {
            Spacer(modifier = Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(44.dp)
                    .background(DividerColor.copy(alpha = 0.65f))
            )
            Spacer(modifier = Modifier.width(16.dp))
        }

        if (medals.isNotEmpty()) {
            AchievementColumn(
                title = "Medals",
                modifier = Modifier.width(126.dp)
            ) {
                medals.take(3).forEach { medal ->
                    AppAvatar(
                        entityId = medal.honorId,
                        displayName = medal.title,
                        size = 34.dp,
                        honorType = when (medal.type) {
                            HonorType.BADGE -> com.example.campusconnect.core.components.AvatarHonorType.BADGE
                            HonorType.GOLD -> com.example.campusconnect.core.components.AvatarHonorType.GOLD
                            HonorType.SILVER -> com.example.campusconnect.core.components.AvatarHonorType.SILVER
                            HonorType.BRONZE -> com.example.campusconnect.core.components.AvatarHonorType.BRONZE
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AchievementColumn(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            color = TextDark,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(7.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(
                space = 10.dp,
                alignment = Alignment.CenterHorizontally
            ),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
private fun MutualsPill(
    count: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(196.dp)
            .height(64.dp)
            .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
            .background(Color(0xFFFFFEFC)),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.offset(y = (-6).dp)
        ) {
            Icon(
                imageVector = Icons.Default.Groups,
                contentDescription = null,
                tint = Color(0xFFE98336),
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$count Mutuals",
                color = TextDark,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GrainOverlay(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val step = 18f
        var y = 0f
        while (y < size.height) {
            var x = 0f
            while (x < size.width) {
                val seed = ((x.toInt() * 31 + y.toInt() * 17) % 7)
                if (seed == 0) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.045f),
                        radius = 0.9f,
                        center = Offset(x, y)
                    )
                }
                x += step
            }
            y += step
        }
    }
}

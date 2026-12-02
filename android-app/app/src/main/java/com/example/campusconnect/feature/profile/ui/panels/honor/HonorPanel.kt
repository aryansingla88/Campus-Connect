
package com.example.campusconnect.feature.profile.ui.panels.honor

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusconnect.core.components.AppAvatar
import com.example.campusconnect.core.components.AvatarHonorType
import com.example.campusconnect.feature.profile.model.HonorType
import com.example.campusconnect.feature.profile.model.ProfileHonor
import com.example.campusconnect.feature.profile.model.ProfileMode
import com.example.campusconnect.feature.profile.ui.components.*

@Composable
fun HonorPanel(
    honorRank: Int,
    badges: List<ProfileHonor>,
    medals: List<ProfileHonor>,
    mode: ProfileMode,
    onHonorBoardClick: () -> Unit = {}
) {
    var showAllBadges by remember {
        mutableStateOf(false)
    }

    var showAllMedals by remember {
        mutableStateOf(false)
    }

    val sortedBadges = badges.sortedBy { it.priority }
    val sortedMedals = medals.sortedBy { it.priority }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        // HONOR RANK
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "HONOR RANK",
                    fontSize = 10.sp,
                    color = TextMuted,
                    letterSpacing = 0.5.sp
                )

                Text(
                    "#$honorRank",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Orange
                )
            }

            TextButton(onClick = onHonorBoardClick) {
                Icon(
                    Icons.Outlined.EmojiEvents,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )

                Spacer(Modifier.width(4.dp))

                Text("Honor Board")
            }
        }

        HorizontalDivider(
            color = DividerColor,
            thickness = 1.dp
        )

        // BADGES
        HonorSection(
            title = "BADGES",
            items = sortedBadges,
            showAll = showAllBadges,
            onToggle = {
                showAllBadges = !showAllBadges
            }
        ) { badge ->

            ProfileListCard(
                title = badge.title,
                subtitle = badge.subtitle ?: "",
                leadingContent = {
                    AppAvatar(
                        entityId = badge.honorId,
                        displayName = badge.title,
                        imageUrl = badge.iconUrl,
                        size = 34.dp,
                        honorType = AvatarHonorType.BADGE
                    )
                }
            )
        }

        // MEDALS
        HonorSection(
            title = "MEDALS",
            items = sortedMedals,
            showAll = showAllMedals,
            onToggle = {
                showAllMedals = !showAllMedals
            }
        ) { medal ->

            val displaySubtitle = when {
                medal.subtitle.isNullOrBlank() -> ""
                medal.subtitle.equals("SOLO", ignoreCase = true) ->
                    medal.subtitle
                else -> "TEAM · ${medal.subtitle}"
            }

            ProfileListCard(
                title = medal.title,
                subtitle = displaySubtitle,
                leadingContent = {
                    AppAvatar(
                        entityId = medal.honorId,
                        displayName = medal.title,
                        size = 34.dp,
                        honorType = when (medal.type) {
                            HonorType.GOLD -> AvatarHonorType.GOLD
                            HonorType.SILVER -> AvatarHonorType.SILVER
                            HonorType.BRONZE -> AvatarHonorType.BRONZE
                            HonorType.BADGE -> AvatarHonorType.BADGE
                        }
                    )
                }
            )
        }
    }
}

@Composable
private fun HonorSection(
    title: String,
    items: List<ProfileHonor>,
    showAll: Boolean,
    onToggle: () -> Unit,
    itemContent: @Composable (ProfileHonor) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Orange,
                letterSpacing = 0.6.sp
            )

            IconButton(
                onClick = onToggle,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    if (showAll) {
                        Icons.Default.KeyboardArrowUp
                    } else {
                        Icons.Default.KeyboardArrowDown
                    },
                    contentDescription = null,
                    tint = TextMuted
                )
            }
        }

        items
            .take(if (showAll) items.size else 3)
            .forEach { item ->
                itemContent(item)
            }
    }
}

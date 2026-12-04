package com.example.campusconnect.feature.posts.components
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Search

import androidx.compose.material3.*

import androidx.compose.runtime.Composable
import androidx.compose.foundation.text.BasicTextField

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.example.campusconnect.core.ui.theme.*
import com.example.campusconnect.core.components.AppAvatar
import com.example.campusconnect.core.session.SessionManager
import com.example.campusconnect.core.session.AppAccessPolicy
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

@Composable
fun FeedTopBar(
    onSearchClick: () -> Unit = {},
    onBackClick: (() -> Unit)? = null,
    showSearchButton: Boolean = true,
    onNotificationsClick: () -> Unit = {},
    showBrand: Boolean = true,
    currentUserId: Int? = null,
    currentUserDisplayName: String = "Current user",
    currentUserAvatarUrl: String? = null,
    onCurrentUserClick: () -> Unit = {}
) {
    val accountRole by SessionManager.accountRole.collectAsState()
    val notificationsEnabled = AppAccessPolicy.canUseNotifications(accountRole)
    Column(modifier = Modifier.fillMaxWidth()) {
        if (showBrand) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBackClick != null) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = LabelColor
                        )
                    }
                }
                if (currentUserId != null) {
                    // Orange ring around the avatar, as in the reference design.
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .border(2.dp, OrangePrimary, CircleShape)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onCurrentUserClick)
                            .semantics { contentDescription = "Open your profile" }
                    ) {
                        AppAvatar(
                            entityId = currentUserId,
                            displayName = currentUserDisplayName,
                            imageUrl = currentUserAvatarUrl,
                            size = 42.dp
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                }
                Text(
                    modifier = Modifier.weight(1f),
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = FeedAccentOrange)) { append("CC") }
                        withStyle(SpanStyle(color = Color(0xFF14110F))) { append(" Discussions") }
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 4.dp
                ) {
                    Box {
                        IconButton(onClick = onNotificationsClick, enabled = notificationsEnabled) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsNone,
                                contentDescription = "Notifications",
                                tint = if (notificationsEnabled) LabelColor else LabelColor.copy(alpha = 0.35f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 8.dp, end = 8.dp)
                                .size(8.dp)
                                .background(OrangePrimary, CircleShape)
                        )
                    }
                }
                if (showSearchButton) {
                    Spacer(Modifier.width(12.dp))
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        shadowElevation = 4.dp
                    ) {
                        IconButton(onClick = onSearchClick) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search",
                                tint = OrangePrimary
                            )
                        }
                    }
                }
            }
        }

    }
}

@Composable
fun FeedSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    placeholder: String = "Search posts",
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Close search",
                tint = OrangePrimary
            )
        }
        Surface(
            modifier = Modifier.weight(1f),
            color = Color.White,
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = OrangePrimary)
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color(0xFF202124)),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                             Text(placeholder, color = HintColor, style = MaterialTheme.typography.bodyLarge)
                        }
                        inner()
                    }
                )
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear search",
                            tint = HintColor
                        )
                    }
                }
            }
        }
    }
}

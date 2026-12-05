package com.example.campusconnect.feature.registrations.ui.components.team

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusconnect.core.components.AppAvatar
import com.example.campusconnect.feature.registrations.ui.components.OrangePrimary
import com.example.campusconnect.feature.registrations.ui.components.TextPrimary
import com.example.campusconnect.feature.registrations.ui.components.TextSecondary

private val ItemBorder = Color(0xFFEDEEF0)
private val ItemDivider = Color(0xFFE3E4E8)
private val DisabledPill = Color(0xFFF1F2F4)

@Composable
internal fun LeaderJoinRequestItem(
    participantName: String,
    avatarUrl: String?,
    userId: Int?,
    subtitle: String,
    pending: Boolean,
    onRespond: (accept: Boolean) -> Unit,
    onViewProfile: (Int) -> Unit = {},
) {
    PersonCard {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PersonRow(userId ?: kotlin.math.abs(participantName.hashCode()), participantName, avatarUrl, subtitle, onClick = { userId?.let(onViewProfile) })
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { onRespond(false) }, enabled = !pending, shape = CircleShape, border = BorderStroke(1.dp, Color(0xFFB8BCC4)), colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary), modifier = Modifier.weight(1f).height(42.dp)) {
                    Text("Reject", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Button(onClick = { onRespond(true) }, enabled = !pending, shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary, contentColor = Color.White), modifier = Modifier.weight(1f).height(42.dp)) {
                    if (pending) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    else Text("Accept", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
internal fun LeaderInviteCandidateItem(
    displayName: String,
    avatarUrl: String?,
    userId: Int,
    subtitle: String,
    enabled: Boolean,
    onInvite: () -> Unit,
    onViewProfile: () -> Unit = {},
) {
    PersonCard {
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { PersonRow(userId, displayName, avatarUrl, subtitle, onClick = onViewProfile) }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = onInvite,
                enabled = enabled,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary, contentColor = Color.White, disabledContainerColor = DisabledPill, disabledContentColor = TextSecondary),
                contentPadding = PaddingValues(horizontal = 20.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 0.dp, disabledElevation = 0.dp),
                modifier = Modifier.height(40.dp),
            ) { Text("Invite", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun PersonCard(content: @Composable () -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, shadowElevation = 1.dp, border = BorderStroke(1.dp, ItemBorder), modifier = Modifier.fillMaxWidth()) { content() }
}

@Composable
private fun PersonRow(userId: Int, name: String, avatarUrl: String?, subtitle: String, avatarSize: Dp = 44.dp, onClick: () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(avatarSize + 6.dp).border(1.5.dp, ItemBorder, CircleShape), contentAlignment = Alignment.Center) {
            AppAvatar(entityId = userId, displayName = name, imageUrl = avatarUrl, size = avatarSize, onClick = onClick)
        }
        Spacer(Modifier.width(12.dp))
        Box(Modifier.width(1.dp).height(34.dp).background(ItemDivider))
        Spacer(Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) Text(subtitle, color = TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
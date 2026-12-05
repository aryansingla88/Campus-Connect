package com.example.campusconnect.feature.registrations.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusconnect.feature.registrations.model.TeamInviteCandidate
import com.example.campusconnect.feature.registrations.model.TeamJoinRequest
import com.example.campusconnect.feature.registrations.model.TeamPortalData
import com.example.campusconnect.feature.registrations.ui.components.OrangePrimary
import com.example.campusconnect.feature.registrations.ui.components.TextPrimary
import com.example.campusconnect.feature.registrations.ui.components.TextSecondary
import com.example.campusconnect.feature.registrations.ui.components.team.EmptyMessage
import com.example.campusconnect.feature.registrations.ui.components.team.LeaderInviteCandidateItem
import com.example.campusconnect.feature.registrations.ui.components.team.LeaderJoinRequestItem

private val OrangeTint = Color(0xFFFFF1E8)
private val InfoBg = Color(0xFFF4EFEB)

@Composable
internal fun LeaderTeamRequestsContent(
    data: TeamPortalData,
    pendingJoinRequestIds: Set<Int>,
    pendingInviteSendIds: Set<Int>,
    onJoinRequestResponse: (TeamJoinRequest, Boolean) -> Unit,
    onInviteCandidate: (TeamInviteCandidate) -> Unit,
) {
    val team = data.currentTeam ?: return
    val requests = data.pendingJoinRequests
    val candidates = data.inviteCandidates
    val canInvite = team.registrationStatus.equals("PENDING", true) && team.memberCount < team.maxMembers

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "requests-heading") { RequestsSectionHeader("Join requests", requests.size) }
        if (requests.isEmpty()) item(key = "requests-empty") { EmptyMessage("No pending join requests.") }
        items(requests, key = { "request-${it.requestId}" }) { request ->
            LeaderJoinRequestItem(
                participantName = request.participantName,
                avatarUrl = request.avatarUrl,
                userId = request.userId,
                subtitle = subtitleOf(request.courseName, request.admissionYear),
                pending = request.requestId in pendingJoinRequestIds,
                onRespond = { accept -> onJoinRequestResponse(request, accept) },
            )
        }

        item(key = "candidates-heading") {
            Spacer(Modifier.height(8.dp))
            RequestsSectionHeader("Invite participants", candidates.size)
        }
        if (!canInvite && candidates.isNotEmpty()) {
            item(key = "invite-disabled-note") {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(InfoBg).padding(12.dp)) {
                    Text(if (team.memberCount >= team.maxMembers) "Your team is full, so invites are turned off." else "Your team is already registered, so invites are turned off.", fontSize = 12.sp, color = TextSecondary)
                }
            }
        }
        if (candidates.isEmpty()) item(key = "candidates-empty") { EmptyMessage("No eligible participants found.") }
        items(candidates, key = { "candidate-${it.registrationId}" }) { candidate ->
            LeaderInviteCandidateItem(
                displayName = candidate.displayName,
                userId = candidate.userId,
                avatarUrl = candidate.avatarUrl,
                subtitle = subtitleOf(candidate.courseName, candidate.admissionYear),
                enabled = canInvite && candidate.registrationId !in pendingInviteSendIds,
                onInvite = { onInviteCandidate(candidate) },
            )
        }
    }
}

@Composable
private fun RequestsSectionHeader(title: String, count: Int) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 4.dp, height = 16.dp).clip(RoundedCornerShape(2.dp)).background(OrangePrimary))
        Spacer(Modifier.width(10.dp))
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        Spacer(Modifier.width(8.dp))
        Box(Modifier.clip(CircleShape).background(OrangeTint).padding(horizontal = 8.dp, vertical = 2.dp)) {
            Text("$count", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = OrangePrimary)
        }
    }
}

private fun subtitleOf(course: String?, year: Int?): String = listOfNotNull(course?.takeIf { it.isNotBlank() }, year?.toString()).joinToString(" · ")
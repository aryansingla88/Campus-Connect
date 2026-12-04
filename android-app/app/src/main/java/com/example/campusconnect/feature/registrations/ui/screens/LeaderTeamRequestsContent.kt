package com.example.campusconnect.feature.registrations.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import com.example.campusconnect.feature.registrations.model.TeamPortalData
import com.example.campusconnect.feature.registrations.model.TeamJoinRequest
import com.example.campusconnect.feature.registrations.model.TeamInviteCandidate
import com.example.campusconnect.feature.registrations.ui.components.TextPrimary
import com.example.campusconnect.feature.registrations.ui.components.TextSecondary
import com.example.campusconnect.feature.registrations.ui.components.team.EmptyMessage
import com.example.campusconnect.feature.registrations.ui.components.team.LeaderInviteCandidateItem
import com.example.campusconnect.feature.registrations.ui.components.team.LeaderJoinRequestItem

@Composable
internal fun LeaderTeamRequestsContent(
    data: TeamPortalData,
    pendingJoinRequestIds: Set<Int>,
    pendingInviteSendIds: Set<Int>,
    onJoinRequestResponse: (TeamJoinRequest, Boolean) -> Unit,
    onInviteCandidate: (TeamInviteCandidate) -> Unit,
) {
    val team = data.currentTeam ?: return
    val candidates = data.inviteCandidates
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Text("Join requests", fontWeight = FontWeight.SemiBold, color = TextPrimary) }
        if (data.pendingJoinRequests.isEmpty()) item { EmptyMessage("No pending join requests.") }
        items(data.pendingJoinRequests, key = { "request-${it.requestId}" }) { request ->
            LeaderJoinRequestItem(
                request.participantName,
                pending = request.requestId in pendingJoinRequestIds,
                onRespond = { accept -> onJoinRequestResponse(request, accept) },
            )
        }
        item { Text("Invite participants", fontWeight = FontWeight.SemiBold, color = TextPrimary) }
        if (candidates.isEmpty()) item { EmptyMessage("No eligible participants found.") }
        items(candidates, key = { "candidate-${it.registrationId}" }) { candidate ->
            LeaderInviteCandidateItem(
                candidate.displayName,
                enabled = candidate.registrationId !in pendingInviteSendIds && team.memberCount < team.maxMembers,
                onInvite = { onInviteCandidate(candidate) },
            )
        }
    }
}

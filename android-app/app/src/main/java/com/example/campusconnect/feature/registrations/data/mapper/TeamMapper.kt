package com.example.campusconnect.feature.registrations.data.mapper

import com.example.campusconnect.feature.registrations.data.remote.dto.AvailableTeamDto
import com.example.campusconnect.feature.registrations.data.remote.dto.TeamCandidateDto
import com.example.campusconnect.feature.registrations.data.remote.dto.TeamPortalResponseDto
import com.example.campusconnect.feature.registrations.data.remote.dto.TeamMemberDto
import com.example.campusconnect.feature.registrations.data.remote.dto.TeamRequestDto
import com.example.campusconnect.feature.registrations.model.TeamInvite
import com.example.campusconnect.feature.registrations.model.TeamInviteCandidate
import com.example.campusconnect.feature.registrations.model.TeamJoinRequest
import com.example.campusconnect.feature.registrations.model.TeamSummary
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun TeamRequestDto.toInviteOrNull(): TeamInvite? {
    val requestId = requestId ?: return null
    val teamId = teamId ?: return null
    return TeamInvite(
        id = requestId,
        teamId = teamId,
        teamName = teamName.orEmpty(),
        invitedBy = inviterName.orEmpty().ifBlank { "Team leader" },
        memberCount = memberCount ?: members?.size ?: 0,
        maxMembers = maxMembers ?: 0,
        sentAgo = formatInviteTimestamp(createdAt),
        memberNames = members.orEmpty().map { it.name.orEmpty() },
        members = members.orEmpty().mapNotNull { it.toTeamMemberOrNull() },
    )
}


private fun formatInviteTimestamp(value: String?): String {
    val raw = value?.trim().orEmpty()
    if (raw.isBlank()) return ""

    val timestamp = runCatching {
        OffsetDateTime.parse(raw, DateTimeFormatter.ISO_DATE_TIME).toLocalDateTime()
    }.getOrNull()
        ?: runCatching {
            LocalDateTime.parse(raw, DateTimeFormatter.ISO_DATE_TIME)
        }.getOrNull()
        ?: runCatching {
            Instant.parse(raw).atZone(ZoneId.systemDefault()).toLocalDateTime()
        }.getOrNull()
        ?: return raw

    return timestamp.format(
        DateTimeFormatter.ofPattern("d MMM, h:mm a", Locale.ENGLISH)
    )
}

fun List<TeamRequestDto>.toPendingInvites(): List<TeamInvite> =
    filter { it.initiatedBy.equals("LEADER", ignoreCase = true) && it.status.equals("PENDING", ignoreCase = true) }
        .mapNotNull { it.toInviteOrNull() }

fun List<TeamRequestDto>.pendingJoinTeamIds(): Set<Int> =
    filter { it.initiatedBy.equals("PARTICIPANT", ignoreCase = true) && it.status.equals("PENDING", ignoreCase = true) }
        .mapNotNull { it.teamId }
        .toSet()

fun List<TeamRequestDto>.pendingJoinRequestIdByTeam(): Map<Int, Int> =
    filter { it.initiatedBy.equals("PARTICIPANT", ignoreCase = true) && it.status.equals("PENDING", ignoreCase = true) }
        .mapNotNull { request ->
            val teamId = request.teamId
            val requestId = request.requestId
            if (teamId != null && requestId != null) teamId to requestId else null
        }
        .toMap()

fun TeamPortalResponseDto.toTeamSummary(fallbackTeamId: Int): TeamSummary = TeamSummary(
    id = teamId ?: fallbackTeamId,
    name = teamName.orEmpty(),
    leaderName = leaderName.orEmpty(),
    memberCount = memberCount ?: 0,
    maxMembers = maxMembers ?: 0,
    leaderUserId = leaderUserId,
    minMembers = minMembers ?: 1,
    registrationStatus = status.orEmpty(),
    memberNames = memberNames.orEmpty(),
    members = members.orEmpty().mapNotNull { it.toTeamMemberOrNull() },
)


private fun TeamMemberDto.toTeamMemberOrNull(): com.example.campusconnect.feature.registrations.model.TeamMember? {
    val userId = userId ?: return null
    return com.example.campusconnect.feature.registrations.model.TeamMember(
        registrationId = registrationId,
        userId = userId,
        name = name.orEmpty(),
        courseId = courseId,
        courseName = courseName,
        admissionYear = admissionYear,
        academicStatus = academicStatus,
        avatarUrl = avatarUrl,
        isLeader = leader == true,
    )
}

fun TeamRequestDto.toTeamJoinRequestOrNull(): TeamJoinRequest? {
    val requestId = requestId ?: return null
    val registrationId = registrationId ?: return null
    return TeamJoinRequest(
        requestId = requestId,
        registrationId = registrationId,
        participantName = participantName.orEmpty(),
        userId = participantId,
        avatarUrl = participantAvatarUrl,
        courseId = courseId,
        courseName = courseName,
        admissionYear = admissionYear,
        academicStatus = academicStatus,
    )
}

fun TeamCandidateDto.toTeamInviteCandidateOrNull(): TeamInviteCandidate? {
    val registrationId = registrationId ?: return null
    val userId = userId ?: return null
    return TeamInviteCandidate(
        registrationId, userId, displayName.orEmpty(), avatarUrl,
        courseId, courseName, admissionYear, academicStatus
    )
}

fun AvailableTeamDto.toTeamSummaryOrNull(): TeamSummary? {
    val id = teamId ?: return null
    return TeamSummary(id, teamName.orEmpty(), leaderName.orEmpty(), memberCount ?: 0, capacity ?: 0, memberNames = memberNames.orEmpty(), members = members.orEmpty().mapNotNull { it.toTeamMemberOrNull() })
}

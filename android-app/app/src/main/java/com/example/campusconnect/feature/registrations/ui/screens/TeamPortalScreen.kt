package com.example.campusconnect.feature.registrations.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import com.example.campusconnect.core.ui.LegacyRefreshOverlay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.campusconnect.core.components.AppAvatar
import com.example.campusconnect.core.utils.AcademicUtils
import com.example.campusconnect.feature.metadata.courses.Course
import com.example.campusconnect.feature.metadata.courses.CourseRepositoryProvider
import com.example.campusconnect.feature.registrations.model.TeamInvite
import com.example.campusconnect.feature.registrations.model.TeamJoinRequest
import com.example.campusconnect.feature.registrations.model.TeamInviteCandidate
import com.example.campusconnect.feature.registrations.model.TeamSummary
import com.example.campusconnect.feature.registrations.model.UserRegistrationStep
import com.example.campusconnect.feature.registrations.ui.components.FlowPrimaryButton
import com.example.campusconnect.feature.registrations.ui.components.FlowTopBar
import com.example.campusconnect.feature.registrations.ui.components.OrangePrimary
import com.example.campusconnect.feature.registrations.ui.components.TeamListSkeleton
import com.example.campusconnect.feature.registrations.ui.components.TextPrimary
import com.example.campusconnect.feature.registrations.ui.components.TextSecondary
import com.example.campusconnect.feature.registrations.ui.components.team.EmptyMessage
import com.example.campusconnect.feature.registrations.ui.components.team.LeaderInviteCandidateItem
import com.example.campusconnect.feature.registrations.ui.components.team.LeaderJoinRequestItem
import com.example.campusconnect.feature.registrations.ui.components.team.SearchAndFilterRow
import com.example.campusconnect.feature.registrations.ui.components.team.TeamCard
import com.example.campusconnect.feature.registrations.ui.components.team.TeamInviteCard
import com.example.campusconnect.feature.registrations.ui.components.team.TeamPortalTab
import com.example.campusconnect.feature.registrations.ui.components.team.TeamPortalTabs
import com.example.campusconnect.feature.registrations.viewmodel.PortalState

private val PortalPageBg = Color(0xFFFBF7F4)
private val DividerColor = Color(0xFFEDE6E1)
private val DangerRed = Color(0xFFB54736)
private val OrangeTint = Color(0xFFFFF1E8)
private val InfoBg = Color(0xFFF4EFEB)
private val DialogBg = Color(0xFFFFFBFA)
private val StatPillBg = Color(0xFFF4F1EF)
private val CloseButtonBg = Color(0xFFEFEBF0)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class)
@Composable
fun TeamPortalScreen(
    portal: PortalState,
    query: String,
    onQueryChange: (String) -> Unit,
    tagFilter: String?,
    onTagFilterChange: (String?) -> Unit,
    requestedTeamIds: Set<Int>,
    pendingTeamIds: Set<Int>,
    cancellingTeamRequestIds: Set<Int>,
    respondedInviteIds: Set<Int>,
    pendingInviteIds: Set<Int>,
    pendingJoinRequestIds: Set<Int>,
    pendingInviteSendIds: Set<Int>,
    inviteCandidateQuery: String,
    searchingInviteCandidates: Boolean,
    onInviteCandidateQueryChange: (String) -> Unit,
    onRequestToJoin: (TeamSummary) -> Unit,
    onCancelJoinRequest: (TeamSummary) -> Unit,
    onInviteResponse: (invite: TeamInvite, accept: Boolean) -> Unit,
    onJoinRequestResponse: (request: TeamJoinRequest, accept: Boolean) -> Unit,
    onInviteCandidate: (TeamInviteCandidate) -> Unit,
    onContinueWithTeam: (TeamSummary) -> Unit,
    onRetry: () -> Unit,
    transientError: String?,
    onErrorShown: () -> Unit,
    onBack: () -> Unit,
    onDeleteTeam: () -> Unit,
    onViewProfile: (Int) -> Unit = {},
    onViewTeamResponse: (() -> Unit)? = null,
    onExitModule: () -> Unit = onBack,
    onGoToMap: () -> Unit = onExitModule,

) {
    var tab by rememberSaveable { mutableStateOf(TeamPortalTab.TEAMS) }
    var showDeleteConfirmation by rememberSaveable { mutableStateOf(false) }
    var teamToCancelRequest by remember { mutableStateOf<TeamSummary?>(null) }
    var selectedTeam by remember { mutableStateOf<TeamSummary?>(null) }
    var searchFocused by remember { mutableStateOf(false) }
    var joinRequestsExpanded by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(transientError) {
        if (transientError != null) {
            snackbarHostState.showSnackbar(transientError)
            onErrorShown()
        }
    }

    val data = (portal as? PortalState.Loaded)?.data
    val currentTeam = data?.currentTeam
    val isLeader = data?.currentUserIsLeader == true && currentTeam != null
    val canJoinTeams = currentTeam == null && data?.canRequestToJoin == true
    val invites = data?.invites.orEmpty().filter { it.id !in respondedInviteIds }
    val actionCount = if (isLeader) data?.pendingJoinRequests.orEmpty().size else invites.size
    val actionLabel = if (isLeader) "Requests" else "Invitations"
    val discoverableTeams = remember(data?.teams, currentTeam?.id) {
        data?.teams.orEmpty().filterNot { it.id == currentTeam?.id }
    }
    val filteredTeams = remember(discoverableTeams, query, tagFilter) {
        val normalizedQuery = query.trim()
        discoverableTeams.filter { team ->
            (tagFilter == null || tagFilter in team.tags) &&
                    (normalizedQuery.isBlank() || team.name.contains(normalizedQuery, true) || team.leaderName.contains(normalizedQuery, true))
        }
    }
    val hasActiveSearch = query.isNotBlank() || tagFilter != null
    val isSearching = searchFocused || hasActiveSearch
    val availableTeams = remember(discoverableTeams) { discoverableTeams.filterNot { it.isFull } }
    val fullTeams = remember(discoverableTeams) { discoverableTeams.filter { it.isFull } }
    val tags = remember(discoverableTeams) {
        discoverableTeams.asSequence().flatMap { it.tags.asSequence() }.distinct().sorted().toList()
    }

    @Composable
    fun DiscoverTeamCard(team: TeamSummary) {
        TeamCard(
            team = team,
            requested = team.id in requestedTeamIds,
            pending = team.id in pendingTeamIds,
            onRequest = { onRequestToJoin(team) },
            onCancelRequested = { teamToCancelRequest = team },
            cancellingRequest = team.id in cancellingTeamRequestIds,
            canRequest = canJoinTeams && !team.isFull,
            onCardClick = { selectedTeam = team },
        )
    }

    selectedTeam?.let { team -> TeamDetailsDialog(team, onDismiss = { selectedTeam = null }, onViewProfile = { userId -> selectedTeam = null; onViewProfile(userId) }) }

    teamToCancelRequest?.let { team ->
        AlertDialog(
            onDismissRequest = { teamToCancelRequest = null },
            title = { Text("Cancel join request?") },
            text = { Text("Your request to join ${team.name} will be withdrawn. You can request to join again later.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        teamToCancelRequest = null
                        onCancelJoinRequest(team)
                    },
                    enabled = team.id !in cancellingTeamRequestIds,
                ) { Text("Cancel request", color = DangerRed) }
            },
            dismissButton = {
                TextButton(onClick = { teamToCancelRequest = null }) { Text("Keep request") }
            },
        )
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete this team?", fontWeight = FontWeight.SemiBold) },
            text = { Text("Your registration and answers are kept. You can pick another participation option afterwards. This only works while you're the only member.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirmation = false; onDeleteTeam() }) {
                    Text("Delete team", color = DangerRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirmation = false }) { Text("Keep team", color = TextPrimary) } },
        )
    }

    Scaffold(
        containerColor = PortalPageBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            FlowTopBar(
                title = "Team Portal",
                onBack = onExitModule,
                step = UserRegistrationStep.TEAM_PORTAL.progress,
                trailingAction = {
                    FlowPrimaryButton(
                        label = "Back to Map",
                        icon = Icons.Outlined.Map,
                        iconBeforeLabel = true,
                        onClick = onGoToMap,
                        modifier = Modifier.width(120.dp),
                        height = 36.dp,
                        textSize = 11.sp,
                        iconSize = 16.dp
                    )
                },
            )
        },
    ) { padding ->
        val pullRefreshState = rememberPullRefreshState(
            refreshing = portal is PortalState.Loading && data != null,
            onRefresh = onRetry,
        )
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().padding(padding).pullRefresh(pullRefreshState)) {
                Column(Modifier.fillMaxSize()) {
                when (portal) {
                PortalState.Loading -> TeamListSkeleton()
                is PortalState.Failed -> ErrorState(portal.message, onRetry)
                is PortalState.Loaded -> {
                    TeamPortalTabs(
                        selected = tab,
                        teamCount = discoverableTeams.size + if (currentTeam != null) 1 else 0,
                        actionCount = actionCount,
                        actionLabel = actionLabel,
                        onSelect = { selected ->
                            if (selected == TeamPortalTab.ACTIONS && tab != TeamPortalTab.ACTIONS && isLeader) {
                                joinRequestsExpanded = false
                            }
                            tab = selected
                        },
                    )
                    when (tab) {
                        TeamPortalTab.TEAMS -> {
                            SearchAndFilterRow(
                                query = query,
                                onQueryChange = onQueryChange,
                                tags = tags,
                                tagFilter = tagFilter,
                                onTagFilterChange = onTagFilterChange,
                                onSearchFocusChanged = { searchFocused = it },
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                            )
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (isSearching) {
                                    when {
                                        !hasActiveSearch -> item(key = "search-prompt") { EmptyMessage("Search for a team by name or leader.") }
                                        filteredTeams.isEmpty() -> item(key = "search-empty") { EmptyMessage("No teams match your search.") }
                                        else -> {
                                            item(key = "search-heading") { SectionHeader("Results", filteredTeams.size) }
                                            items(filteredTeams, key = { "search-${it.id}" }) { DiscoverTeamCard(it) }
                                        }
                                    }
                                    return@LazyColumn
                                }

                                if (currentTeam != null) {
                                    val isPending = currentTeam.registrationStatus.equals("PENDING", true)
                                    item(key = "own-team-section") { SectionHeader("Your team") }
                                    item(key = "own-team-${currentTeam.id}") {
                                        OwnTeamCard(
                                            team = currentTeam,
                                            isLeader = isLeader,
                                            onClick = { selectedTeam = currentTeam },
                                            onContinue = if (isPending) { { onContinueWithTeam(currentTeam) } } else null,
                                            onDelete = if (isLeader && currentTeam.memberCount <= 1 && isPending) { { showDeleteConfirmation = true } } else null,
                                            onViewTeamResponse = if (!isPending) onViewTeamResponse else null,
                                        )
                                    }
                                    item(key = "already-in-team-note") { InfoNote("You're already in a team, so requesting to join other teams is turned off. Tap any team to view its members.") }
                                }

                                teamSection(
                                    key = "available",
                                    title = "Available teams",
                                    teams = availableTeams,
                                    emptyText = if (discoverableTeams.isEmpty()) "No other teams have been created yet." else "No teams with open spots right now.",
                                    card = { DiscoverTeamCard(it) },
                                )
                                if (fullTeams.isNotEmpty()) {
                                    teamSection(key = "full", title = "Full teams", teams = fullTeams, emptyText = null, card = { DiscoverTeamCard(it) })
                                }
                            }
                        }

                        TeamPortalTab.ACTIONS -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (isLeader) {
                                    val requests = data?.pendingJoinRequests.orEmpty()
                                    item(key = "requests-heading") {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().clickable { joinRequestsExpanded = !joinRequestsExpanded }.padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text("Join requests", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                            Text("${requests.size}", color = TextSecondary, fontSize = 12.sp)
                                            IconButton(onClick = { joinRequestsExpanded = !joinRequestsExpanded }) {
                                                Icon(
                                                    imageVector = if (joinRequestsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                                    contentDescription = if (joinRequestsExpanded) "Collapse join requests" else "Expand join requests",
                                                    tint = TextSecondary,
                                                )
                                            }
                                        }
                                    }
                                    if (joinRequestsExpanded) {
                                        if (requests.isEmpty()) item(key = "requests-empty") { EmptyMessage("No pending join requests.") }
                                        items(requests, key = { "request-${it.requestId}" }) { request ->
                                            LeaderJoinRequestItem(
                                                participantName = request.participantName,
                                                avatarUrl = request.avatarUrl,
                                                userId = request.userId,
                                                subtitle = listOfNotNull(
                                                    request.courseName?.takeIf { it.isNotBlank() },
                                                    request.admissionYear?.toString()
                                                ).joinToString(" · "),
                                                pending = request.requestId in pendingJoinRequestIds,
                                                onRespond = { accept -> onJoinRequestResponse(request, accept) },
                                            onViewProfile = onViewProfile,
                                            )
                                        }
                                    }
                                    val candidates = data?.inviteCandidates.orEmpty()
                                    val teamHasSpace = currentTeam != null && data?.registrationOpen == true && currentTeam.memberCount < currentTeam.maxMembers
                                    item(key = "invite-candidates-heading") {
                                        Spacer(Modifier.height(8.dp))
                                        SectionHeader("Invite participants", candidates.size)
                                        Text("Search eligible event participants and invite them to your team.", fontSize = 12.sp, color = TextSecondary, modifier = Modifier.padding(top = 2.dp))
                                    }
                                    item(key = "invite-candidate-search") {
                                        OutlinedTextField(
                                            value = inviteCandidateQuery,
                                            onValueChange = onInviteCandidateQueryChange,
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = true,
                                            placeholder = { Text("Search by participant name") },
                                            leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null, tint = TextSecondary) },
                                            trailingIcon = {
                                                if (searchingInviteCandidates) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = OrangePrimary)
                                                else if (inviteCandidateQuery.isNotBlank()) IconButton(onClick = { onInviteCandidateQueryChange("") }) { Icon(Icons.Outlined.Close, contentDescription = "Clear search") }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = TextFieldDefaults.colors(
                                                focusedContainerColor = Color.White,
                                                unfocusedContainerColor = Color.White,
                                                focusedIndicatorColor = OrangePrimary,
                                                unfocusedIndicatorColor = DividerColor,
                                            ),
                                        )
                                    }
                                    if (!teamHasSpace) item(key = "invite-disabled-note") {
                                        InfoNote(if (currentTeam?.isFull == true) "Your team is full, so invitations are disabled." else "The registration deadline has passed, so invitations are closed.")
                                    }
                                    if (candidates.isEmpty()) item(key = "candidates-empty") {
                                        EmptyMessage(if (inviteCandidateQuery.isBlank()) "No eligible participants to invite right now." else "No eligible participants match your search.")
                                    }
                                    items(candidates, key = { "candidate-${it.registrationId}" }) { candidate ->
                                        LeaderInviteCandidateItem(
                                            displayName = candidate.displayName,
                                            avatarUrl = candidate.avatarUrl,
                                            userId = candidate.userId,
                                            subtitle = listOfNotNull(
                                                candidate.courseName?.takeIf { it.isNotBlank() },
                                                candidate.admissionYear?.toString()
                                            ).joinToString(" · "),
                                            enabled = teamHasSpace && candidate.registrationId !in pendingInviteSendIds,
                                            onInvite = { onInviteCandidate(candidate) },
                                            onViewProfile = { onViewProfile(candidate.userId) },
                                        )
                                    }
                                } else {
                                    item(key = "invites-heading") { SectionHeader("Invitations", invites.size) }
                                    if (invites.isEmpty()) item(key = "invites-empty") { EmptyMessage("You have no pending invitations.") }
                                    items(invites, key = { "invite-${it.id}" }) { invite ->
                                        TeamInviteCard(
                                            invite = invite,
                                            pending = invite.id in pendingInviteIds,
                                            onResponse = { accept -> onInviteResponse(invite, accept) },
                                            onViewProfile = onViewProfile,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
            }
            LegacyRefreshOverlay(visible = portal is PortalState.Loading && data != null)
        }
    }
}

private fun LazyListScope.teamSection(key: String, title: String, teams: List<TeamSummary>, emptyText: String?, card: @Composable (TeamSummary) -> Unit) {
    item(key = "$key-heading") {
        Spacer(Modifier.height(6.dp))
        SectionHeader(title, teams.size)
    }
    if (teams.isEmpty() && emptyText != null) item(key = "$key-empty") { EmptyMessage(emptyText) }
    items(teams, key = { "$key-${it.id}" }) { card(it) }
}

@Composable
private fun SectionHeader(title: String, count: Int? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 4.dp, height = 16.dp).clip(RoundedCornerShape(2.dp)).background(OrangePrimary))
        Spacer(Modifier.width(10.dp))
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        if (count != null) {
            Spacer(Modifier.width(8.dp))
            Box(Modifier.clip(CircleShape).background(OrangeTint).padding(horizontal = 8.dp, vertical = 2.dp)) {
                Text("$count", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = OrangePrimary)
            }
        }
    }
}

@Composable
private fun OwnTeamCard(team: TeamSummary, isLeader: Boolean, onClick: () -> Unit, onContinue: (() -> Unit)?, onDelete: (() -> Unit)?, onViewTeamResponse: (() -> Unit)?) {
    val openSpots = (team.maxMembers - team.memberCount).coerceAtLeast(0)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, OrangePrimary.copy(alpha = 0.45f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppAvatar(entityId = team.id, displayName = team.name, size = 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(team.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (isLeader) "You're the leader" else "Led by ${team.leaderName.ifBlank { "—" }}", fontSize = 13.sp, color = TextSecondary)
                }
                Box(Modifier.clip(RoundedCornerShape(8.dp)).background(OrangeTint).padding(horizontal = 10.dp, vertical = 5.dp)) {
                    Text(if (isLeader) "Leader" else "Member", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = OrangePrimary)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${team.memberCount}/${team.maxMembers} members", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                Text(if (openSpots == 0) "Team complete" else "$openSpots spot${if (openSpots == 1) "" else "s"} open", fontSize = 13.sp, color = if (openSpots == 0) Color(0xFF2E7D5B) else OrangePrimary)
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = if (team.maxMembers > 0) team.memberCount / team.maxMembers.toFloat() else 0f,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                color = OrangePrimary,
                trackColor = OrangeTint,
            )
            if (onContinue != null) {
                Spacer(Modifier.height(14.dp))
                Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(46.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)) {
                    Text("Continue registration", fontWeight = FontWeight.SemiBold)
                }
            }
            if (onViewTeamResponse != null) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onViewTeamResponse,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, OrangePrimary.copy(alpha = 0.55f)),
                ) {
                    Text("View Response", fontWeight = FontWeight.SemiBold, color = OrangePrimary)
                }
            }
            if (onDelete != null) {
                TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) { Text("Delete team to change option", color = DangerRed, fontSize = 13.sp) }
            }
        }
    }
}

@Composable
private fun InfoNote(text: String) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(InfoBg).padding(12.dp)) {
        Text(text, fontSize = 12.sp, color = TextSecondary, lineHeight = 17.sp)
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Couldn't load teams", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        Spacer(Modifier.height(6.dp))
        Text(message, fontSize = 14.sp, color = TextSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)) { Text("Try again") }
    }
}

@Composable
private fun TeamDetailsDialog(team: TeamSummary, onDismiss: () -> Unit, onViewProfile: (Int) -> Unit) {
    val context = LocalContext.current
    val courseRepository = remember(context) { CourseRepositoryProvider.getRepository(context) }
    var courseMap by remember { mutableStateOf<Map<Int, Course>>(emptyMap()) }

    LaunchedEffect(team.id, team.members) {
        val courseIds = team.members.mapNotNull { it.courseId }.distinct()
        courseMap = courseIds.mapNotNull { courseId ->
            courseRepository.getCourseById(courseId)?.let { courseId to it }
        }.toMap()
    }

    val openSpots = (team.maxMembers - team.memberCount).coerceAtLeast(0)
    val memberCount = if (team.members.isNotEmpty()) team.members.size else team.memberNames.size
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = RoundedCornerShape(28.dp), color = DialogBg, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppAvatar(entityId = team.id, displayName = team.name, size = 56.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(team.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Led by ${team.leaderName.ifBlank { "Not available" }}", fontSize = 14.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.Top).offset(x = 8.dp, y = (-8).dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = TextPrimary)
                    }
                }

                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth().clip(CircleShape).background(StatPillBg), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Groups, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${team.memberCount} of ${team.maxMembers} members", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary, maxLines = 1)
                    }
                    val spotColor = if (team.isFull) DangerRed else OrangePrimary
                    Row(Modifier.clip(CircleShape).background(spotColor.copy(alpha = 0.10f)).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.PersonOutline, contentDescription = null, tint = spotColor, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (team.isFull) "Team full" else "$openSpots spot${if (openSpots == 1) "" else "s"} available", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = spotColor, maxLines = 1)
                    }
                }

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = DividerColor)
                Spacer(Modifier.height(14.dp))
                Text("Members ($memberCount)", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(Modifier.height(6.dp))

                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    when {
                        team.members.isNotEmpty() -> team.members.forEachIndexed { index, member ->
                            if (index > 0) HorizontalDivider(color = DividerColor)
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onViewProfile(member.userId) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(50.dp).border(1.5.dp, DividerColor, CircleShape), contentAlignment = Alignment.Center) {
                                    AppAvatar(entityId = member.userId, displayName = member.name, imageUrl = member.avatarUrl, size = 42.dp)
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(member.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                        if (member.isLeader) {
                                            Spacer(Modifier.width(6.dp))
                                            Text("Leader", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = OrangePrimary, modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(OrangeTint).padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                    }
                                    val subtitle = if (member.courseId != null && member.admissionYear != null) {
                                        courseMap[member.courseId]?.let { course ->
                                            AcademicUtils.buildSubtitle(
                                                course = course,
                                                admissionYear = member.admissionYear,
                                                academicStatus = member.academicStatus,
                                            )
                                        }.orEmpty()
                                    } else ""
                                    if (subtitle.isNotBlank()) Text(subtitle, fontSize = 13.sp, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.Outlined.ChevronRight, contentDescription = "View profile", tint = TextSecondary)
                            }
                        }
                        team.memberNames.isNotEmpty() -> team.memberNames.forEach { name -> Text(name, fontSize = 14.sp, color = TextPrimary, modifier = Modifier.padding(vertical = 8.dp)) }
                        else -> Text("Member details are not available.", fontSize = 13.sp, color = TextSecondary, modifier = Modifier.padding(vertical = 8.dp))
                    }
                }

                if (team.tags.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(team.tags.joinToString("  ·  "), fontSize = 12.sp, color = TextSecondary)
                }
                Spacer(Modifier.height(18.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = CloseButtonBg, contentColor = TextPrimary), elevation = null) {
                    Text("Close", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
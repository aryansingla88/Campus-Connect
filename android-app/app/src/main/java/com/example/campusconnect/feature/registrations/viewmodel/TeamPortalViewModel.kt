package com.example.campusconnect.feature.registrations.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusconnect.feature.registrations.domain.repository.TeamRepository
import com.example.campusconnect.feature.registrations.model.RegistrationSession
import com.example.campusconnect.feature.registrations.model.ParticipationMode
import com.example.campusconnect.feature.registrations.model.TeamAssignment
import com.example.campusconnect.feature.registrations.model.TeamInvite
import com.example.campusconnect.feature.registrations.model.teamNameLengthError
import com.example.campusconnect.feature.registrations.model.TeamPortalData
import com.example.campusconnect.feature.registrations.model.TeamSummary
import com.example.campusconnect.feature.registrations.model.TeamJoinRequest
import com.example.campusconnect.feature.registrations.model.TeamInviteCandidate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

sealed interface PortalState {
    data object Loading : PortalState
    data class Failed(val message: String) : PortalState
    data class Loaded(val data: TeamPortalData) : PortalState
}

enum class TeamNameCheck { AVAILABLE, UNAVAILABLE }

data class TeamPortalUiState(
    val session: RegistrationSession? = null,
    val portal: PortalState = PortalState.Loading,
    val query: String = "",
    val tagFilter: String? = null,
    val teamName: String = "",
    val checkingTeamName: Boolean = false,
    val teamNameAvailable: Boolean? = null,
    val creatingTeam: Boolean = false,
    val requestedTeamIds: Set<Int> = emptySet(),
    val pendingTeamIds: Set<Int> = emptySet(),
    val cancellingTeamRequestIds: Set<Int> = emptySet(),
    val clearingJoinRequests: Boolean = false,
    val respondedInviteIds: Set<Int> = emptySet(),
    val pendingInviteIds: Set<Int> = emptySet(),
    val pendingJoinRequestIds: Set<Int> = emptySet(),
    val pendingInviteSendIds: Set<Int> = emptySet(),
    val inviteCandidateQuery: String = "",
    val searchingInviteCandidates: Boolean = false,
    val transientError: String? = null,
)

/** Team discovery and membership operations, keyed to an explicit participant session. */
class TeamPortalViewModel(private val repository: TeamRepository) : ViewModel() {
    private val _state = MutableStateFlow(TeamPortalUiState())
    val state: StateFlow<TeamPortalUiState> = _state.asStateFlow()
    private var portalGeneration = 0L
    private var actionGeneration = 0L
    private var portalJob: Job? = null
    private val pendingActions = mutableSetOf<String>()
    private var candidateSearchJob: Job? = null
    private var candidateSearchGeneration = 0L

    /** Synchronizes the participant-owned session without fetching or resetting portal/name state. */
    fun syncSession(session: RegistrationSession) {
        val current = _state.value.session
        if (current == session) return

        // A changed participant/session invalidates work started for its previous identity.
        if (current?.eventId != session.eventId || current.registrationId != session.registrationId) {
            portalGeneration++
            portalJob?.cancel()
            actionGeneration++
            pendingActions.clear()
            _state.update {
                it.copy(
                    session = session,
                    portal = PortalState.Loading,
                    query = "",
                    tagFilter = null,
                    teamName = "",
                    checkingTeamName = false,
                    teamNameAvailable = null,
                    creatingTeam = false,
                    requestedTeamIds = emptySet(),
                    pendingTeamIds = emptySet(),
                    cancellingTeamRequestIds = emptySet(),
                    clearingJoinRequests = false,
                    respondedInviteIds = emptySet(),
                    pendingInviteIds = emptySet(),
                    pendingJoinRequestIds = emptySet(),
                    pendingInviteSendIds = emptySet(),
                    inviteCandidateQuery = "",
                    searchingInviteCandidates = false,
                    transientError = null,
                )
            }
            return
        }

        // Mode/progress changes for the same registration must not erase user-entered name state.
        _state.update { it.copy(session = session) }
    }

    fun open(session: RegistrationSession) {
        val currentSession = _state.value.session
        val sameIdentity = currentSession?.eventId == session.eventId &&
                currentSession.registrationId == session.registrationId
        val sameSession = sameIdentity && currentSession?.mode == session.mode
        if (sameSession && _state.value.portal !is PortalState.Failed && _state.value.portal !is PortalState.Loading) {
            syncSession(session)
            refresh()
            return
        }
        syncSession(session)
        portalGeneration++
        portalJob?.cancel()
        load(session, portalGeneration)
    }

    fun refresh() {
        val session = _state.value.session ?: return
        load(session, portalGeneration)
    }

    private fun load(session: RegistrationSession, generation: Long) {
        _state.update { it.copy(portal = PortalState.Loading) }
        portalJob = viewModelScope.launch {
            // Fetch the portal once. Search and tag filtering are intentionally local UI operations.
            repository.getTeamPortal(session.eventId, session.registrationId, null).fold(
                onSuccess = { data -> if (isCurrent(session, generation)) {
                    _state.update { it.copy(portal = PortalState.Loaded(data), requestedTeamIds = data.pendingTeamRequestIds) }
                    val activeCandidateQuery = _state.value.inviteCandidateQuery
                    if (data.currentUserIsLeader && activeCandidateQuery.isNotBlank()) {
                        onInviteCandidateQueryChange(activeCandidateQuery)
                    }
                } },
                onFailure = { error -> if (isCurrent(session, generation)) _state.update {
                    it.copy(portal = PortalState.Failed(error.message ?: "Couldn't load teams."))
                } },
            )
        }
    }

    fun onQueryChange(query: String) {
        // Do not reload the portal or hit the network while the user types.
        _state.update { current ->
            if (current.query == query) current else current.copy(query = query)
        }
    }

    fun onTagFilterChange(tag: String?) = _state.update { it.copy(tagFilter = tag) }
    /** Server-side search is scoped to invite candidates only; join requests remain untouched. */
    fun onInviteCandidateQueryChange(query: String) {
        _state.update { it.copy(inviteCandidateQuery = query) }
        val session = _state.value.session ?: return
        val data = (_state.value.portal as? PortalState.Loaded)?.data ?: return
        if (!data.currentUserIsLeader || data.currentTeam == null) return
        candidateSearchJob?.cancel()
        val token = ++candidateSearchGeneration
        val normalized = query.trim()
        if (normalized.isBlank()) {
            candidateSearchJob = viewModelScope.launch {
                repository.searchInviteCandidates(session.eventId, "").fold(
                    onSuccess = { candidates -> if (token == candidateSearchGeneration && isCurrent(session)) {
                        _state.update { current ->
                            val loaded = current.portal as? PortalState.Loaded
                            if (loaded == null) current else current.copy(portal = PortalState.Loaded(loaded.data.copy(inviteCandidates = candidates)), searchingInviteCandidates = false)
                        }
                    } },
                    onFailure = { error -> if (token == candidateSearchGeneration && isCurrent(session)) _state.update { it.copy(searchingInviteCandidates = false, transientError = error.message ?: "Couldn't load invite candidates.") } },
                )
            }
            return
        }
        _state.update { it.copy(searchingInviteCandidates = true, transientError = null) }
        candidateSearchJob = viewModelScope.launch {
            delay(300)
            repository.searchInviteCandidates(session.eventId, normalized).fold(
                onSuccess = { candidates -> if (token == candidateSearchGeneration && isCurrent(session) && _state.value.inviteCandidateQuery.trim() == normalized) {
                    _state.update { current ->
                        val loaded = current.portal as? PortalState.Loaded
                        if (loaded == null) current else current.copy(portal = PortalState.Loaded(loaded.data.copy(inviteCandidates = candidates)), searchingInviteCandidates = false)
                    }
                } },
                onFailure = { error -> if (token == candidateSearchGeneration && isCurrent(session)) _state.update { it.copy(searchingInviteCandidates = false, transientError = error.message ?: "Couldn't search invite candidates.") } },
            )
        }
    }

    fun onTeamNameChange(value: String) {
        actionGeneration++
        _state.update { it.copy(teamName = value, checkingTeamName = false, teamNameAvailable = null, transientError = null) }
    }

    fun checkTeamName(onResult: (TeamNameCheck) -> Unit = {}) {
        val session = _state.value.session ?: return
        val name = _state.value.teamName.trim()
        val nameError = teamNameLengthError(name)
        if (nameError != null) {
            _state.update { it.copy(teamNameAvailable = false, transientError = nameError) }
            return
        }
        if (_state.value.checkingTeamName) return
        val token = ++actionGeneration
        val requestGeneration = portalGeneration
        _state.update { it.copy(checkingTeamName = true, teamNameAvailable = null, transientError = null) }
        viewModelScope.launch {
            repository.checkTeamName(session.eventId, session.registrationId, name).fold(
                onSuccess = { available -> if (isCurrent(session, requestGeneration) && token == actionGeneration && _state.value.teamName.trim() == name) {
                    _state.update { it.copy(checkingTeamName = false, teamNameAvailable = available) }
                    onResult(if (available) TeamNameCheck.AVAILABLE else TeamNameCheck.UNAVAILABLE)
                } },
                onFailure = { error -> if (isCurrent(session, requestGeneration) && token == actionGeneration && _state.value.teamName.trim() == name) _state.update {
                    it.copy(checkingTeamName = false, transientError = error.message ?: "Could not check team name.")
                } },
            )
        }
    }

    fun createTeam(onCreated: (TeamAssignment) -> Unit) {
        val session = _state.value.session ?: return
        val state = _state.value
        val actionKey = "create:${session.eventId}:${session.registrationId}"
        if (session.mode != ParticipationMode.CREATE_TEAM || state.teamNameAvailable != true || state.creatingTeam || !pendingActions.add(actionKey)) return
        val token = ++actionGeneration
        val requestGeneration = portalGeneration
        val teamName = state.teamName.trim()
        _state.update { it.copy(creatingTeam = true, transientError = null) }
        viewModelScope.launch {
            repository.createTeam(session.registrationId, teamName).fold(
                onSuccess = { assignment ->
                    pendingActions.remove(actionKey)
                    if (isCurrent(session, requestGeneration) && token == actionGeneration && _state.value.teamName.trim() == teamName) {
                        _state.update { it.copy(creatingTeam = false) }
                        onCreated(assignment)
                    }
                },
                onFailure = { error ->
                    repository.getTeamPortal(session.eventId, session.registrationId).fold(
                        onSuccess = { portal ->
                            val recoveredTeam = portal.currentTeam?.takeIf {
                                portal.currentUserIsLeader && it.name.equals(teamName, ignoreCase = true)
                            }
                            pendingActions.remove(actionKey)
                            if (isCurrent(session, requestGeneration) && token == actionGeneration && _state.value.teamName.trim() == teamName) {
                                if (recoveredTeam != null) {
                                    _state.update {
                                        it.copy(
                                            portal = PortalState.Loaded(portal),
                                            creatingTeam = false,
                                            teamNameAvailable = true,
                                            transientError = null,
                                        )
                                    }
                                    onCreated(TeamAssignment(session.registrationId, recoveredTeam.id))
                                } else {
                                    _state.update {
                                        it.copy(
                                            creatingTeam = false,
                                            teamNameAvailable = null,
                                            transientError = error.message ?: "Could not create the team.",
                                        )
                                    }
                                }
                            }
                        },
                        onFailure = {
                            pendingActions.remove(actionKey)
                            if (isCurrent(session, requestGeneration) && token == actionGeneration && _state.value.teamName.trim() == teamName) {
                                _state.update {
                                    it.copy(
                                        creatingTeam = false,
                                        teamNameAvailable = null,
                                        transientError = error.message ?: "Could not create the team.",
                                    )
                                }
                            }
                        },
                    )
                },
            )
        }
    }

    fun requestToJoin(team: TeamSummary, onRequested: (TeamSummary) -> Unit = {}) {
        val session = _state.value.session ?: return
        val key = "join:${team.id}"
        if (team.id in _state.value.requestedTeamIds || team.id in _state.value.pendingTeamIds || team.isFull || !pendingActions.add(key)) return
        val generation = portalGeneration
        _state.update { it.copy(pendingTeamIds = it.pendingTeamIds + team.id) }
        viewModelScope.launch {
            repository.requestToJoin(session.registrationId, team.id).fold(
                onSuccess = { pendingActions.remove(key); if (isCurrent(session, generation)) {
                    _state.update { it.copy(pendingTeamIds = it.pendingTeamIds - team.id, requestedTeamIds = it.requestedTeamIds + team.id) }
                    onRequested(team)
                } },
                onFailure = { error -> pendingActions.remove(key); if (isCurrent(session, generation)) _state.update {
                    it.copy(pendingTeamIds = it.pendingTeamIds - team.id, transientError = error.message ?: "Couldn't send your request.")
                } },
            )
        }
    }

    fun clearAllJoinRequests(onComplete: (Result<Unit>) -> Unit = {}) {
        val session = _state.value.session ?: return
        val data = (_state.value.portal as? PortalState.Loaded)?.data
        val requestIds = data?.pendingTeamRequestIdByTeam?.values?.distinct().orEmpty()
        if (requestIds.isEmpty() || _state.value.clearingJoinRequests) return
        _state.update { it.copy(clearingJoinRequests = true, transientError = null) }
        viewModelScope.launch {
            var failure: Throwable? = null
            for (requestId in requestIds) {
                repository.cancelTeamRequest(requestId).onFailure { failure = it; return@onFailure }
                if (failure != null) break
            }
            if (failure == null) {
                _state.update { it.copy(clearingJoinRequests = false) }
                refresh()
                onComplete(Result.success(Unit))
            } else {
                _state.update { it.copy(clearingJoinRequests = false, transientError = failure?.message ?: "Could not clear all requests.") }
                refresh()
                onComplete(Result.failure(failure!!))
            }
        }
    }

    fun cancelJoinRequest(teamId: Int) {
        val session = _state.value.session ?: return
        val data = (_state.value.portal as? PortalState.Loaded)?.data ?: return
        val requestId = data.pendingTeamRequestIdByTeam[teamId] ?: run {
            _state.update { it.copy(transientError = "Could not find your pending request. Refresh and try again.") }
            return
        }
        action(
            key = "cancel-join:$requestId",
            operation = { repository.cancelTeamRequest(requestId) },
            onSuccess = { state ->
                val loaded = state.portal as? PortalState.Loaded
                val updatedData = loaded?.data?.copy(
                    pendingTeamRequestIds = loaded.data.pendingTeamRequestIds - teamId,
                    pendingTeamRequestIdByTeam = loaded.data.pendingTeamRequestIdByTeam - teamId,
                )
                state.copy(
                    requestedTeamIds = state.requestedTeamIds - teamId,
                    cancellingTeamRequestIds = state.cancellingTeamRequestIds - teamId,
                    portal = if (loaded != null && updatedData != null) PortalState.Loaded(updatedData) else state.portal,
                )
            },
            onError = "Could not cancel your join request.",
            addPending = { it.copy(cancellingTeamRequestIds = it.cancellingTeamRequestIds + teamId) },
            refreshAfter = true,
            sessionOverride = session,
        )
    }

    fun respondToInvite(invite: TeamInvite, accept: Boolean, onAccepted: (TeamInvite) -> Unit = {}) = action("invite:${invite.id}",
        { repository.respondToInvite(invite.id, accept) },
        onSuccess = { state -> state.copy(pendingInviteIds = state.pendingInviteIds - invite.id, respondedInviteIds = state.respondedInviteIds + invite.id) },
        onAccepted = { if (accept) onAccepted(invite) },
        onError = "Couldn't update the invite.",
        addPending = { it.copy(pendingInviteIds = it.pendingInviteIds + invite.id) },
    )

    fun respondToJoinRequest(requestId: Int, accept: Boolean) = action("request:$requestId",
        { repository.respondToJoinRequest(requestId, accept) },
        onSuccess = { it.copy(pendingJoinRequestIds = it.pendingJoinRequestIds - requestId) },
        onError = "Could not update join request.",
        addPending = { it.copy(pendingJoinRequestIds = it.pendingJoinRequestIds + requestId) },
        refreshAfter = true,
    )

    fun inviteParticipant(registrationId: Int) {
        val session = _state.value.session ?: return
        val teamId = (_state.value.portal as? PortalState.Loaded)?.data?.currentTeam?.id ?: return
        action("send-invite:$registrationId",
            { repository.inviteParticipant(teamId, registrationId) },
            onSuccess = { it.copy(pendingInviteSendIds = it.pendingInviteSendIds - registrationId) },
            onError = "Could not invite participant.",
            addPending = { it.copy(pendingInviteSendIds = it.pendingInviteSendIds + registrationId) },
            refreshAfter = true,
            sessionOverride = session,
        )
    }

    private fun action(
        key: String, operation: suspend () -> Result<Unit>,
        onSuccess: (TeamPortalUiState) -> TeamPortalUiState,
        onAccepted: () -> Unit = {}, onError: String, addPending: (TeamPortalUiState) -> TeamPortalUiState,
        refreshAfter: Boolean = false, sessionOverride: RegistrationSession? = null,
    ) {
        val session = sessionOverride ?: _state.value.session ?: return
        if (!pendingActions.add(key)) return
        _state.update(addPending)
        val generation = portalGeneration
        viewModelScope.launch {
            operation().fold(
                onSuccess = { pendingActions.remove(key); if (isCurrent(session, generation)) {
                    _state.update(onSuccess)
                    if (refreshAfter) refresh()
                    onAccepted()
                } },
                onFailure = { error -> pendingActions.remove(key); if (isCurrent(session, generation)) _state.update {
                    it.copy(transientError = error.message ?: onError)
                } },
            )
        }
    }

    fun consumeError() = _state.update { it.copy(transientError = null) }
    private fun isCurrent(session: RegistrationSession, generation: Long = portalGeneration) = _state.value.session == session && generation == portalGeneration
}

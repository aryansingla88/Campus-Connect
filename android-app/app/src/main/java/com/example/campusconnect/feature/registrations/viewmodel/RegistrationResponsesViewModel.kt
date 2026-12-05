package com.example.campusconnect.feature.registrations.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusconnect.feature.registrations.domain.repository.RegistrationResponseRepository
import com.example.campusconnect.feature.registrations.model.RegistrationDetailResponse
import com.example.campusconnect.feature.registrations.model.RegistrationResponseItem
import com.example.campusconnect.feature.registrations.model.RegistrationResponseType
import com.example.campusconnect.feature.registrations.model.RegistrationResponseStatus
import com.example.campusconnect.feature.registrations.model.fullName
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface RegistrationDetailState {
    object Loading : RegistrationDetailState
    data class Loaded(val detail: RegistrationDetailResponse) : RegistrationDetailState
    data class Failed(val message: String) : RegistrationDetailState
}

sealed interface RegistrationExportState {
    data object Idle : RegistrationExportState
    data object Preparing : RegistrationExportState
    data class Ready(val csv: String) : RegistrationExportState
    data class Failed(val message: String) : RegistrationExportState
}

data class RegistrationListUiState(
    val eventId: Int? = null,
    val loading: Boolean = true,
    val loaded: Boolean = false,
    val error: String? = null,
    val registrations: List<RegistrationResponseItem> = emptyList(),
    val reviewingRegistrationId: Int? = null,
    val reviewError: String? = null,
)

/**
 * Scoped to the registration list's back-stack entry, so the inline preview and
 * the full-screen detail share one cache: opening "Full Response" never refetches.
 */
class RegistrationResponsesViewModel(
    private val repository: RegistrationResponseRepository,
) : ViewModel() {

    private val _listState = MutableStateFlow(RegistrationListUiState())
    val listState: StateFlow<RegistrationListUiState> = _listState.asStateFlow()

    private val _exportState = MutableStateFlow<RegistrationExportState>(RegistrationExportState.Idle)
    val exportState: StateFlow<RegistrationExportState> = _exportState.asStateFlow()

    private val _details = MutableStateFlow<Map<Int, RegistrationDetailState>>(emptyMap())
    val details: StateFlow<Map<Int, RegistrationDetailState>> = _details.asStateFlow()

    /** Registration id -> selected member's userId. */
    private val _selectedMembers = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val selectedMembers: StateFlow<Map<Int, Int>> = _selectedMembers.asStateFlow()

    /** Only one card is expanded at a time. */
    private val _expandedId = MutableStateFlow<Int?>(null)
    val expandedId: StateFlow<Int?> = _expandedId.asStateFlow()

    private var eventGeneration = 0L
    private var listRequestGeneration = 0L
    private var reviewRequestGeneration = 0L
    private val detailRequestGenerations = mutableMapOf<Int, Long>()

    fun loadRegistrations(eventId: Int, force: Boolean = false) {
        val current = _listState.value
        if (!force && current.eventId == eventId && (current.loading || current.loaded)) return
        val eventChanged = current.eventId != eventId
        if (eventChanged) {
            eventGeneration++
            _exportState.value = RegistrationExportState.Idle
            _details.value = emptyMap()
            detailRequestGenerations.clear()
            _selectedMembers.value = emptyMap()
            _expandedId.value = null
        }
        val requestEventGeneration = eventGeneration
        val requestGeneration = ++listRequestGeneration
        _listState.value = RegistrationListUiState(eventId = eventId, loading = true)
        viewModelScope.launch {
            repository.getRegistrations(eventId).fold(
                onSuccess = { registrations ->
                    if (isCurrentEvent(eventId, requestEventGeneration) && requestGeneration == listRequestGeneration) {
                        _listState.value = RegistrationListUiState(
                            eventId = eventId,
                            loading = false,
                            loaded = true,
                            registrations = registrations,
                        )
                    }
                },
                onFailure = { error ->
                    if (isCurrentEvent(eventId, requestEventGeneration) && requestGeneration == listRequestGeneration) {
                        _listState.value = RegistrationListUiState(
                            eventId = eventId,
                            loading = false,
                            error = error.message ?: "Could not load registrations.",
                        )
                    }
                },
            )
        }
    }

    /** Loads the signed-in participant's own submitted solo response without organizer list access. */
    fun loadOwnSoloRegistration(
        eventId: Int,
        registrationId: Int,
        status: RegistrationResponseStatus = RegistrationResponseStatus.CONFIRMED,
    ) {
        val requestEventGeneration = ++eventGeneration
        listRequestGeneration++
        _listState.value = RegistrationListUiState(
            eventId = eventId,
            loading = false,
            loaded = true,
            registrations = listOf(
                RegistrationResponseItem(
                    id = registrationId,
                    name = "Your registration",
                    email = null,
                    type = RegistrationResponseType.INDIVIDUAL,
                    status = status,
                    submittedAt = null,
                )
            ),
        )
        _details.value = mapOf(registrationId to RegistrationDetailState.Loading)
        val requestGeneration = (detailRequestGenerations[registrationId] ?: 0L) + 1L
        detailRequestGenerations[registrationId] = requestGeneration
        viewModelScope.launch {
            val result = repository.getOwnSoloDetails(eventId)
            val state = result.fold(
                onSuccess = { RegistrationDetailState.Loaded(it) },
                onFailure = { RegistrationDetailState.Failed(it.message ?: "Couldn't load your responses.") },
            )
            if (isCurrentEvent(eventId, requestEventGeneration) &&
                detailRequestGenerations[registrationId] == requestGeneration
            ) {
                _details.update { it + (registrationId to state) }
            }
        }
    }

    /** Loads the signed-in participant's own submitted team response, with server-side membership enforcement. */
    fun loadOwnTeamRegistration(
        eventId: Int,
        registrationId: Int,
        status: RegistrationResponseStatus = RegistrationResponseStatus.CONFIRMED,
    ) {
        val requestEventGeneration = ++eventGeneration
        listRequestGeneration++
        _listState.value = RegistrationListUiState(
            eventId = eventId,
            loading = false,
            loaded = true,
            registrations = listOf(
                RegistrationResponseItem(
                    id = registrationId,
                    name = "Your team",
                    email = null,
                    type = RegistrationResponseType.TEAM,
                    status = status,
                    submittedAt = null,
                )
            ),
        )
        _details.value = mapOf(registrationId to RegistrationDetailState.Loading)
        val requestGeneration = (detailRequestGenerations[registrationId] ?: 0L) + 1L
        detailRequestGenerations[registrationId] = requestGeneration
        viewModelScope.launch {
            val result = repository.getOwnTeamDetails(eventId)
            val state = result.fold(
                onSuccess = { RegistrationDetailState.Loaded(it) },
                onFailure = { RegistrationDetailState.Failed(it.message ?: "Couldn't load your team's responses.") },
            )
            if (isCurrentEvent(eventId, requestEventGeneration) &&
                detailRequestGenerations[registrationId] == requestGeneration
            ) {
                _details.update { it + (registrationId to state) }
            }
        }
    }

    fun toggleExpanded(registrationId: Int) {
        val eventId = _listState.value.eventId ?: return
        val next = if (_expandedId.value == registrationId) null else registrationId
        _expandedId.value = next
        if (next != null) loadDetails(eventId, next)
    }

    fun selectMember(registrationId: Int, userId: Int) {
        _selectedMembers.update { it + (registrationId to userId) }
    }

    fun loadDetails(eventId: Int, registrationId: Int, force: Boolean = false) {
        if (_listState.value.eventId != eventId) return
        val current = _details.value[registrationId]
        if (!force && (current is RegistrationDetailState.Loading || current is RegistrationDetailState.Loaded)) return

        val requestEventGeneration = eventGeneration
        val requestGeneration = (detailRequestGenerations[registrationId] ?: 0L) + 1L
        detailRequestGenerations[registrationId] = requestGeneration
        _details.update { it + (registrationId to RegistrationDetailState.Loading) }
        viewModelScope.launch {
            val state = repository.getDetails(eventId, registrationId).fold(
                onSuccess = { RegistrationDetailState.Loaded(it) },
                onFailure = { RegistrationDetailState.Failed(it.message ?: "Couldn't load responses.") },
            )
            if (isCurrentEvent(eventId, requestEventGeneration) &&
                detailRequestGenerations[registrationId] == requestGeneration
            ) {
                _details.update { it + (registrationId to state) }
            }
        }
    }

    fun reviewRegistration(registrationId: Int, approve: Boolean) {
        val eventId = _listState.value.eventId ?: return
        if (_listState.value.reviewingRegistrationId != null) return
        val requestEventGeneration = eventGeneration
        val requestGeneration = ++reviewRequestGeneration
        _listState.update { it.copy(reviewingRegistrationId = registrationId, reviewError = null) }
        viewModelScope.launch {
            repository.review(eventId, registrationId, approve).fold(
                onSuccess = {
                    if (isCurrentEvent(eventId, requestEventGeneration) && requestGeneration == reviewRequestGeneration) {
                        loadRegistrations(eventId, force = true)
                    }
                },
                onFailure = { error -> if (isCurrentEvent(eventId, requestEventGeneration) && requestGeneration == reviewRequestGeneration) {
                    _listState.update { it.copy(
                        reviewingRegistrationId = null,
                        reviewError = error.message ?: "Could not update registration status.",
                    ) }
                } },
            )
        }
    }

    /**
     * Fetch every registration's detail before creating the file. The export is
     * all-or-nothing so a network failure can never produce a silently partial CSV.
     */
    fun prepareExport(eventId: Int, eventName: String) {
        if (_exportState.value == RegistrationExportState.Preparing) return

        val currentList = _listState.value
        if (currentList.eventId != eventId || !currentList.loaded) {
            _exportState.value = RegistrationExportState.Failed("Load registrations before exporting.")
            return
        }

        val requestEventGeneration = eventGeneration
        val registrations = currentList.registrations.toList()
        _exportState.value = RegistrationExportState.Preparing

        viewModelScope.launch {
            val registrationDetails = mutableListOf<Pair<RegistrationResponseItem, RegistrationDetailResponse>>()
            for (registration in registrations) {
                val detail = repository.getDetails(eventId, registration.id).getOrElse { error ->
                    if (isCurrentEvent(eventId, requestEventGeneration)) {
                        _exportState.value = RegistrationExportState.Failed(
                            "Could not export ${registration.name ?: "a registration"}: " +
                                (error.message ?: "Could not load its responses.")
                        )
                    }
                    return@launch
                }
                if (!isCurrentEvent(eventId, requestEventGeneration)) return@launch
                registrationDetails += registration to detail
            }

            if (isCurrentEvent(eventId, requestEventGeneration)) {
                _exportState.value = RegistrationExportState.Ready(
                    buildRegistrationCsv(eventId, eventName, registrationDetails)
                )
            }
        }
    }

    fun consumeExport() {
        _exportState.value = RegistrationExportState.Idle
    }

    private fun buildRegistrationCsv(
        eventId: Int,
        eventName: String,
        registrations: List<Pair<RegistrationResponseItem, RegistrationDetailResponse>>,
    ): String {
        val headers = listOf(
            "Event ID", "Event Name", "Registration ID", "Registration Type", "Registration Status",
            "Submitted At", "Registration Display Name", "Registration Email",
            "Member Registration ID", "Member User ID", "Member Name", "Answer Scope", "Question", "Answer"
        )
        val rows = mutableListOf(headers)

        registrations.forEach { (registration, detail) ->
            var wroteAnyRow = false
            // E1 guarantees that the leader is the first member in a team detail response.
            val leader = detail.members.firstOrNull()

            detail.teamAnswers.forEach { answer ->
                rows += listOf(
                    eventId.toString(), eventName, registration.id.toString(),
                    registration.type.name, registration.status?.name ?: "UNKNOWN",
                    registration.submittedAt.orEmpty(), registration.name.orEmpty(),
                    registration.email.orEmpty(),
                    leader?.registrationId?.toString().orEmpty(), leader?.userId?.toString().orEmpty(),
                    leader?.fullName().orEmpty(), "SHARED",
                    answer.fieldLabel.orEmpty(), answer.answer.orEmpty()
                )
                wroteAnyRow = true
            }

            detail.members.forEachIndexed { index, member ->
                val memberName = member.fullName()
                    ?: registration.name.takeIf { detail.members.size == 1 }
                    ?: "Member ${index + 1}"

                member.quickFields.forEach { field ->
                    rows += listOf(
                        eventId.toString(), eventName, registration.id.toString(),
                        registration.type.name, registration.status?.name ?: "UNKNOWN",
                        registration.submittedAt.orEmpty(), registration.name.orEmpty(),
                        registration.email.orEmpty(),
                        member.registrationId?.toString().orEmpty(), member.userId.toString(),
                        memberName, "QUICK_FIELD", field.field, field.value
                    )
                    wroteAnyRow = true
                }

                member.individualAnswers.forEach { answer ->
                    rows += listOf(
                        eventId.toString(), eventName, registration.id.toString(),
                        registration.type.name, registration.status?.name ?: "UNKNOWN",
                        registration.submittedAt.orEmpty(), registration.name.orEmpty(),
                        registration.email.orEmpty(),
                        member.registrationId?.toString().orEmpty(), member.userId.toString(),
                        memberName, "INDIVIDUAL",
                        answer.fieldLabel.orEmpty(), answer.answer.orEmpty()
                    )
                    wroteAnyRow = true
                }
            }

            // Keep registrations with no submitted answers visible in the export.
            if (!wroteAnyRow) {
                rows += listOf(
                    eventId.toString(), eventName, registration.id.toString(),
                    registration.type.name, registration.status?.name ?: "UNKNOWN",
                    registration.submittedAt.orEmpty(), registration.name.orEmpty(),
                    registration.email.orEmpty(),
                    "", "", "", "", "", ""
                )
            }
        }

        // UTF-8 BOM helps spreadsheet applications identify the file as UTF-8.
        return "\uFEFF" + rows.joinToString("\r\n") { row ->
            row.joinToString(",") { value ->
                val firstMeaningfulCharacter = value.firstOrNull { !it.isWhitespace() }
                val formulaLike = firstMeaningfulCharacter?.let { it in setOf('=', '+', '-', '@') } == true
                val safeValue = if (formulaLike) "'$value" else value
                "\"${safeValue.replace("\"", "\"\"")}\""
            }
        }
    }

    private fun isCurrentEvent(eventId: Int, generation: Long): Boolean =
        _listState.value.eventId == eventId && eventGeneration == generation
}

package com.example.campusconnect.feature.events.viewmodel

import android.app.Application
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusconnect.core.network.RetrofitClient
import com.example.campusconnect.core.utils.AcademicUtils
import com.example.campusconnect.core.utils.Image.ImageConverter
import com.example.campusconnect.core.visibility.VisibilityApiConfiguration
import com.example.campusconnect.feature.events.data.remote.request.CreateEventRequest
import com.example.campusconnect.feature.events.data.remote.request.UpdateEventRequest
import com.example.campusconnect.feature.events.data.remote.response.MedalCandidateResponse
import com.example.campusconnect.feature.events.data.repo.ApiEventRepository
import com.example.campusconnect.feature.events.data.repo.EventRepository
import com.example.campusconnect.feature.events.model.Event
import com.example.campusconnect.feature.events.model.EventFilter
import com.example.campusconnect.feature.events.model.EventListPresentation
import com.example.campusconnect.feature.events.model.EventHistoryItem
import com.example.campusconnect.feature.events.model.EventUiState
import com.example.campusconnect.feature.events.model.MedalAward
import com.example.campusconnect.feature.events.model.MedalType
import com.example.campusconnect.feature.events.model.ParticipantTeam
import com.example.campusconnect.feature.events.model.SoloParticipant
import com.example.campusconnect.feature.events.model.TeamMember
import com.example.campusconnect.feature.events.model.UserAccess
import com.example.campusconnect.feature.events.mapper.eventVisibilityConfiguration
import com.example.campusconnect.feature.metadata.poi.PoiRepositoryProvider
import com.example.campusconnect.feature.map.data.repo.ApiMapRepo
import com.example.campusconnect.feature.map.model.MapEventInfo
import com.example.campusconnect.feature.metadata.clubs.Club
import com.example.campusconnect.feature.metadata.clubs.ClubRepositoryProvider
import com.example.campusconnect.feature.metadata.courses.CourseRepositoryProvider
import com.example.campusconnect.feature.metadata.eventcategories.EventCategory
import com.example.campusconnect.feature.metadata.eventcategories.EventCategoryRepositoryProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class EventViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: EventRepository =
        ApiEventRepository()

    private val clubRepository =
        ClubRepositoryProvider.getRepository(application)

    private val categoryRepository =
        EventCategoryRepositoryProvider.getRepository(application)

    private val courseRepository =
        CourseRepositoryProvider.getRepository(application)

    private val mapRepository = ApiMapRepo(
        courseRepository = courseRepository,
        poiRepository = PoiRepositoryProvider.get(application.applicationContext)
    )

    private val _eventPreviews = MutableStateFlow<Map<Int, MapEventInfo>>(emptyMap())
    val eventPreviews: StateFlow<Map<Int, MapEventInfo>> = _eventPreviews
    private val loadingEventPreviewIds = mutableSetOf<Int>()

    private val _clubs =
        MutableStateFlow<List<Club>>(emptyList())

    val clubs: StateFlow<List<Club>> = _clubs

    private val _myClubs = MutableStateFlow<List<Club>>(emptyList())
    val myClubs: StateFlow<List<Club>> = _myClubs

    private val _categories =
        MutableStateFlow<List<EventCategory>>(emptyList())

    val categories: StateFlow<List<EventCategory>> = _categories

    private val _uiState = MutableStateFlow(EventUiState())
    val uiState: StateFlow<EventUiState> = _uiState

    private val _myEvents = MutableStateFlow<List<Event>>(emptyList())

    private val _sharedEvents = MutableStateFlow<List<Event>>(emptyList())

    private val _currentUserId =
        MutableStateFlow<Int?>(null)

    val currentUserId: StateFlow<Int?> =
        _currentUserId

    private val _liveHistory =
        MutableStateFlow<List<EventHistoryItem>>(emptyList())

    val liveHistory: StateFlow<List<EventHistoryItem>> =
        _liveHistory

    private val _upcomingHistory =
        MutableStateFlow<List<EventHistoryItem>>(emptyList())

    val upcomingHistory: StateFlow<List<EventHistoryItem>> =
        _upcomingHistory

    private val _pastHistory =
        MutableStateFlow<List<EventHistoryItem>>(emptyList())

    val pastHistory: StateFlow<List<EventHistoryItem>> =
        _pastHistory

    private val _teams =
        MutableStateFlow<List<ParticipantTeam>>(emptyList())
    val teams: StateFlow<List<ParticipantTeam>> = _teams

    private val _soloParticipants =
        MutableStateFlow<List<SoloParticipant>>(emptyList())
    val soloParticipants: StateFlow<List<SoloParticipant>> = _soloParticipants

    private val _participantsCount =
        MutableStateFlow(0)
    val participantsCount: StateFlow<Int> = _participantsCount

    private val _medalCandidates =
        MutableStateFlow<List<MedalCandidateResponse>>(emptyList())

    val medalCandidates: StateFlow<List<MedalCandidateResponse>> =
        _medalCandidates

    private val _medals =
        MutableStateFlow<List<MedalAward>>(emptyList())

    val medals: StateFlow<List<MedalAward>> =
        _medals

    private val _eventFilter =
        MutableStateFlow(EventFilter.ALL)

    val eventFilter: StateFlow<EventFilter> =
        _eventFilter

    val displayedEvents: StateFlow<List<Event>> =
        combine(
            _myEvents,
            _sharedEvents,
            _eventFilter
        ) { myEvents, sharedEvents, filter ->
            EventListPresentation.display(myEvents, sharedEvents, filter)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    fun setEventFilter(filter: EventFilter) {
        val nextFilter = if (_eventFilter.value == filter) EventFilter.ALL else filter
        _eventFilter.value = nextFilter
        if (nextFilter == EventFilter.SHARED) loadSharedEvents()
    }

    /** Refresh both management tabs after registration setup is published. */
    fun refreshManagedEvents() {
        loadMyEvents()
        loadSharedEvents()
    }

    private fun loadSharedEvents() {
        viewModelScope.launch {
            repository.getSharedEvents()
                .onSuccess { sharedEvents -> _sharedEvents.value = sharedEvents }
                .onFailure { error ->
                    println("SHARED EVENTS API ERROR: ${error.message}")
                    _sharedEvents.value = emptyList()
                }
        }
    }

    private fun loadCurrentUser() {
        viewModelScope.launch {

            try {
                val response =
                    RetrofitClient.authApi.getCurrentUser()

                if (response.isSuccessful) {

                    _currentUserId.value =
                        response.body()?.data?.id

                    println(
                        "CURRENT USER ID: ${_currentUserId.value}"
                    )

                } else {

                    println(
                        "CURRENT USER API ERROR: ${response.code()}"
                    )
                }

            } catch (e: Exception) {

                println(
                    "CURRENT USER API ERROR: ${e.message}"
                )
            }
        }
    }

    fun loadMyClubs() {
        viewModelScope.launch {
            try {
                _myClubs.value = clubRepository.getMyClubs()
                println("MY CLUBS API SUCCESS: ${_myClubs.value.size} clubs")
            } catch (e: Exception) {
                println("MY CLUBS API ERROR: ${e.message}")
                _myClubs.value = emptyList()
            }
        }
    }

    fun loadParticipants(eventId: Int) {
        viewModelScope.launch {

            val result = repository.getParticipants(eventId)

            result.onSuccess { response ->

                _participantsCount.value =
                    response.totalParticipants

                _soloParticipants.value =
                    response.soloParticipants.map { participant ->

                        val subtitle =
                            if (
                                participant.courseId != null &&
                                participant.admissionYear != null
                            ) {
                                courseRepository
                                    .getCourseById(participant.courseId)
                                    ?.let { course ->
                                        AcademicUtils.buildSubtitle(
                                            course = course,
                                            admissionYear = participant.admissionYear,
                                            academicStatus = participant.academicStatus
                                        )
                                    } ?: ""
                            } else {
                                ""
                            }

                        SoloParticipant(
                            id = participant.userId,
                            registrationId = participant.registrationId,
                            name = participant.name,
                            subtitle = subtitle,
                            avatarUrl = participant.avatarUrl,
                            status = participant.status
                        )
                    }

                _teams.value =
                    response.teams.map { team ->

                        ParticipantTeam(
                            id = team.teamId,
                            name = team.teamName,
                            members = team.members.map { member ->

                                val subtitle =
                                    if (
                                        member.courseId != null &&
                                        member.admissionYear != null
                                    ) {
                                        courseRepository
                                            .getCourseById(member.courseId)
                                            ?.let { course ->
                                                AcademicUtils.buildSubtitle(
                                                    course = course,
                                                    admissionYear = member.admissionYear,
                                                    academicStatus = member.academicStatus
                                                )
                                            } ?: ""
                                    } else {
                                        ""
                                    }

                                TeamMember(
                                    id = member.userId,
                                    registrationId = member.registrationId,
                                    name = member.name,
                                    subtitle = subtitle,
                                    avatarUrl = member.avatarUrl,
                                    isLeader = member.leader
                                )
                            },
                            status = team.status
                        )
                    }

            }.onFailure { error ->

                println(
                    "PARTICIPANTS API ERROR: ${error.message}"
                )

                _teams.value = emptyList()
                _soloParticipants.value = emptyList()
                _participantsCount.value = 0
            }
        }
    }

    fun loadEventPreview(eventId: Int) {
        loadEventPreview(eventId, managementContext = true)
    }

    fun loadViewerEventPreview(eventId: Int) {
        loadEventPreview(eventId, managementContext = false)
    }

    private fun loadEventPreview(eventId: Int, managementContext: Boolean) {
        if (_eventPreviews.value.containsKey(eventId) || !loadingEventPreviewIds.add(eventId)) return

        viewModelScope.launch {
            try {
                val previewResult = if (managementContext) {
                    mapRepository.getHostEventInfo(eventId)
                } else {
                    mapRepository.getEventInfo(eventId)
                }
                previewResult.onSuccess { preview ->
                    _eventPreviews.update { it + (eventId to preview) }
                }
            } finally {
                loadingEventPreviewIds.remove(eventId)
            }
        }
    }

    private val _accessUsers =
        MutableStateFlow<List<UserAccess>>(emptyList())

    val accessUsers: StateFlow<List<UserAccess>> =
        _accessUsers

    private val _accessUsersByEvent = MutableStateFlow<Map<Int, List<UserAccess>>>(emptyMap())
    val accessUsersByEvent: StateFlow<Map<Int, List<UserAccess>>> = _accessUsersByEvent
    private val loadingAccessUserEventIds = mutableSetOf<Int>()

    private val _searchResults =
        MutableStateFlow<List<UserAccess>>(emptyList())

    val searchResults = _searchResults

    private fun loadMyEvents() {
        viewModelScope.launch {

            val result =
                repository.getMyEvents()

            result.onSuccess { myEvents ->

                println(
                    "MY EVENTS API SUCCESS: ${myEvents.size} events"
                )

                _myEvents.value = myEvents

            }.onFailure { error ->

                println(
                    "MY EVENTS API ERROR: ${error.message}"
                )

                _myEvents.value = emptyList()
            }
        }
    }

    fun loadAccessUsers(eventId: Int) {
        fetchAccessUsers(eventId, forceRefresh = true)
    }

    fun prefetchAccessUsers(eventId: Int) {
        fetchAccessUsers(eventId, forceRefresh = false)
    }

    private fun fetchAccessUsers(eventId: Int, forceRefresh: Boolean) {
        if (!forceRefresh && _accessUsersByEvent.value.containsKey(eventId)) return
        if (!loadingAccessUserEventIds.add(eventId)) return

        viewModelScope.launch {
            try {
                repository.getUsersWithAccess(eventId).onSuccess { users ->
                    _accessUsersByEvent.update { it + (eventId to users) }
                    _accessUsers.value = users
                }
            } finally {
                loadingAccessUserEventIds.remove(eventId)
            }
        }
    }

    fun loadEventHistory() {
        viewModelScope.launch {

            val result = repository.getEventHistory()

            result.onSuccess { response ->

                _liveHistory.value = response.live.map {
                    EventHistoryItem(
                        id = it.id,
                        title = it.title,
                        venue = it.venue,
                        startTime = it.startTime,
                        endTime = it.endTime,
                        posterUrl = it.posterUrl
                    )
                }

                _upcomingHistory.value = response.upcoming.map {
                    EventHistoryItem(
                        id = it.id,
                        title = it.title,
                        venue = it.venue,
                        startTime = it.startTime,
                        endTime = it.endTime,
                        posterUrl = it.posterUrl
                    )
                }

                _pastHistory.value = response.past.map {
                    EventHistoryItem(
                        id = it.id,
                        title = it.title,
                        venue = it.venue,
                        startTime = it.startTime,
                        endTime = it.endTime,
                        posterUrl = it.posterUrl
                    )
                }

                println(
                    "EVENT HISTORY API SUCCESS: " +
                            "live=${response.live.size}, " +
                            "upcoming=${response.upcoming.size}, " +
                            "past=${response.past.size}"
                )

            }.onFailure { error ->

                println(
                    "EVENT HISTORY API ERROR: ${error.message}"
                )

                _liveHistory.value = emptyList()
                _upcomingHistory.value = emptyList()
                _pastHistory.value = emptyList()
            }
        }
    }

    fun searchAccessUsers(
        eventId: Int,
        query: String
    ) {

        if (query.isBlank()) {
            _searchResults.value = emptyList()
            return
        }

        viewModelScope.launch {

            _searchResults.value =
                repository.searchUsers(eventId, query)
                    .getOrDefault(emptyList())
        }
    }

    fun grantAccess(
        eventId: Int,
        userId: Int
    ) {
        viewModelScope.launch {

            val result = repository.grantAccess(
                eventId = eventId,
                userId = userId
            )

            result.onSuccess {
                println("GRANT ACCESS SUCCESS: event=$eventId user=$userId")

                loadAccessUsers(eventId)
            }

            result.onFailure { error ->
                println("GRANT ACCESS ERROR: ${error.message}")
                error.printStackTrace()
            }
        }
    }

    fun revokeAccess(
        eventId: Int,
        userId: Int
    ) {
        viewModelScope.launch {

            val result = repository.revokeAccess(
                eventId = eventId,
                userId = userId
            )

            result.onSuccess {
                println("REVOKE ACCESS SUCCESS: event=$eventId user=$userId")

                loadAccessUsers(eventId)
            }

            result.onFailure { error ->
                println("REVOKE ACCESS ERROR: ${error.message}")
                error.printStackTrace()
            }
        }
    }

    fun loadMedalCandidates(eventId: Int) {
        viewModelScope.launch {

            val result =
                repository.getEligibleParticipantsForMedal(eventId)

            result.onSuccess { candidates ->
                _medalCandidates.value = candidates
            }.onFailure { error ->
                println(
                    "MEDAL CANDIDATES API ERROR: ${error.message}"
                )
                _medalCandidates.value = emptyList()
            }
        }
    }

    fun awardMedal(award: MedalAward) {
        viewModelScope.launch {
            repository.awardMedal(award)
            loadMedals(award.eventId)
            loadMedalCandidates(award.eventId)
        }
    }

    fun removeMedal(eventId: Int, medalType: MedalType) {
        viewModelScope.launch {
            repository.removeMedal(eventId, medalType)
            loadMedals(eventId)
            loadMedalCandidates(eventId)
        }
    }

    fun loadMedals(eventId: Int) {
        viewModelScope.launch {
            val eventMedals =
                repository.getMedalsForEvent(eventId)
                    .getOrDefault(emptyList())

            _medals.value =
                _medals.value
                    .filter { it.eventId != eventId } +
                        eventMedals
        }
    }

    // ── Preview sheet state ───────────────────────────────────────────────────

    private val _activeEventIndex = MutableStateFlow(-1)
    val activeEventIndex: StateFlow<Int> = _activeEventIndex

    private val _showPreview = MutableStateFlow(false)
    val showPreview: StateFlow<Boolean> = _showPreview

    // ── Edit / delete state ───────────────────────────────────────────────────

    /** True while the dialog is open in edit mode (vs create mode). */
    private val _isEditMode = MutableStateFlow(false)
    val isEditMode: StateFlow<Boolean> = _isEditMode

    /** The id of the event currently being edited. -1 when not editing. */
    private val _editingEventId = MutableStateFlow(-1)
    val editingEventId: StateFlow<Int> = _editingEventId

    /** Non-null while the delete confirmation dialog should be shown. */
    private val _pendingDeleteEvent = MutableStateFlow<Event?>(null)
    val pendingDeleteEvent: StateFlow<Event?> = _pendingDeleteEvent

    /** Pulses true after a successful delete so EventScreen can show a toast. */
    private val _deleteSuccess = MutableStateFlow(false)
    val deleteSuccess: StateFlow<Boolean> = _deleteSuccess

    fun clearDeleteSuccess() {
        _deleteSuccess.value = false
    }

    init {
        viewModelScope.launch {

            loadCurrentUser()
            loadMyEvents()
            loadSharedEvents()

            try {
                _clubs.value = clubRepository.getAllClubs()

                println(
                    "CLUB API SUCCESS: ${_clubs.value.size} clubs"
                )

            } catch (e: Exception) {
                println("CLUB API ERROR: ${e.message}")
                e.printStackTrace()

                _clubs.value = emptyList()
            }

            loadMyClubs()

            println("EVENT VIEWMODEL INIT STARTED")

            try {
                println("CATEGORY LOAD STARTED")

                _categories.value =
                    categoryRepository.getAllEventCategories()

                println(
                    "CATEGORY API SUCCESS: ${_categories.value.size} categories"
                )
            } catch (e: Exception) {
                println("CATEGORY API ERROR: ${e.message}")
                e.printStackTrace()
                _categories.value = emptyList()
            }
        }
    }

    // ── Marker / preview ──────────────────────────────────────────────────────

    fun onMarkerTapped(index: Int) {
        _activeEventIndex.value = index
        _showPreview.value = true
    }

    fun onPreviewPageChanged(index: Int) {
        _activeEventIndex.value = index
    }

    fun closePreview() {
        _showPreview.value = false
        _activeEventIndex.value = -1
    }

    // ── Edit mode ─────────────────────────────────────────────────────────────

    /**
     * Load an existing event into the form state and switch to edit mode.
     * Called when the user taps Edit in the preview sheet.
     */
    fun loadEventForEdit(event: Event) {
        _editingEventId.value = event.id
        _isEditMode.value = true
        _uiState.value = EventUiState(
            title = event.title,
            description = event.description ?: "",
            isPoster = event.isPoster,
            posterUrl = event.posterUrl ?: "",
            selectedPosterUri = null,
            selectedLocation = Pair(event.latitude, event.longitude),
            selectedRatio = Pair(event.xRatio, event.yRatio),
            date = event.date,
            venue = event.venue,
            startTime = event.startTime,
            endTime = event.endTime ?: "",
            clubName = event.clubName,
            selectedClubId = event.clubId
                ?: _clubs.value.firstOrNull { it.name.equals(event.clubName, ignoreCase = true) }?.clubId
                ?: _myClubs.value.firstOrNull { it.name.equals(event.clubName, ignoreCase = true) }?.clubId,
            category = event.category,
            selectedCategoryId = event.categoryId
                ?: _categories.value.firstOrNull { it.name.equals(event.category, ignoreCase = true) }?.id,
            visibilityConfiguration = eventVisibilityConfiguration(event.visibilityType, event.visibilityValue),
            registrationType = when {
                event.inAppRegistration -> "In-App"
                event.registrationRequired -> "Link"
                else -> "No"
            },
            registrationLink = event.registrationLink,
            enableChat = event.enableChat
        )
    }

    /** Save edits to an existing event. */
    @RequiresApi(Build.VERSION_CODES.O)
    fun updateEvent() {
        val state = _uiState.value
        val id    = _editingEventId.value
        val categoryId = state.selectedCategoryId
            ?: _categories.value.firstOrNull { it.name.equals(state.category, ignoreCase = true) }?.id

        // Same validation as createEvent
        if (state.title.isBlank())           { _uiState.value = state.copy(error = "Title required");            return }
        if (state.description.isBlank())     { _uiState.value = state.copy(error = "Description required");      return }
        if (state.date.isBlank())            { _uiState.value = state.copy(error = "Date required");             return }
        if (state.venue.isBlank())           { _uiState.value = state.copy(error = "Venue required");            return }
        if (state.startTime.isBlank())       { _uiState.value = state.copy(error = "Start time required");       return }
        if (state.category.isBlank() || categoryId == null) {
            _uiState.value = state.copy(error = "Category required")
            return
        }
        val visibility = state.visibilityConfiguration.toSelection()?.toApiConfiguration()
            ?: run {
                _uiState.value = state.copy(error = "Select a supported visibility scope and value")
                return
            }
        if (state.registrationType == "Link" && state.registrationLink.isBlank()) {
            _uiState.value = state.copy(error = "Registration link required"); return
        }
        val registrationRequired = state.registrationType != "No"
        val inAppRegistration    = state.registrationType == "In-App"

        val start = toIsoDateTime(state.date, state.startTime)
            ?: run {
                _uiState.value = state.copy(error = "Invalid start date or time")
                return
            }
        val end = if (state.endTime.isBlank()) {
            null
        } else {
            toIsoDateTime(state.date, state.endTime)
                ?: run {
                    _uiState.value = state.copy(error = "Invalid end date or time")
                    return
                }
        }

        println("UPDATE DATE = '${state.date}'")
        println("UPDATE START = '${state.startTime}'")
        println("UPDATE END = '${state.endTime}'")
        println("ISO START = '$start'")
        println("ISO END = '$end'")

        val request = UpdateEventRequest(
            description = state.description,
            latitude = state.selectedLocation?.first,
            longitude = state.selectedLocation?.second,
            startTime = start,
            endTime = end,
            endTimeSpecified = true,
            venue = state.venue,
            clubId = state.selectedClubId,
            clubSpecified = true,
            hostName = state.clubName.takeIf { state.selectedClubId != null },
            categoryId = categoryId,
            visibilityType = visibility.scope?.name,
            visibilityValue = visibility.value,
            visibilitySpecified = true,
            registrationLink = state.registrationLink.ifBlank { null }
        )

        viewModelScope.launch {

            val poster = if (state.isPoster) state.selectedPosterUri?.let { uri ->
                runCatching {
                    ImageConverter.uriToMultipart(
                        context = getApplication(),
                        uri = uri,
                        partName = "poster"
                    )
                }.getOrNull() ?: run {
                    _uiState.value = state.copy(error = "Unable to read selected poster image")
                    return@launch
                }
            } else null

            val result = repository.updateEvent(
                eventId = id,
                request = request,
                poster = poster
            )

            result.onSuccess { updatedEvent ->

                println("UPDATE EVENT SUCCESS: $id")

                _myEvents.update { currentEvents ->
                    if (currentEvents.any { it.id == id }) {
                        currentEvents.map { existing ->
                            if (existing.id == id) updatedEvent else existing
                        }
                    } else {
                        currentEvents + updatedEvent
                    }
                }

                _uiState.value = EventUiState(success = true)

                _isEditMode.value = false
                _editingEventId.value = -1
            }

            result.onFailure { error ->

                println("UPDATE EVENT ERROR: ${error.message}")
                error.printStackTrace()

                _uiState.value = _uiState.value.copy(
                    error = error.message ?: "Failed to update event"
                )
            }
        }
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    /** Show the confirmation dialog for deleting [event]. */
    fun requestDelete(event: Event) {
        _pendingDeleteEvent.value = event
    }

    /** User confirmed deletion. */
    @RequiresApi(Build.VERSION_CODES.N)
    fun confirmDelete() {
        val event = _pendingDeleteEvent.value ?: return

        viewModelScope.launch {

            val result = repository.deleteEvent(event.id)

            if (result.isSuccess) {

                _myEvents.value =
                    repository.getMyEvents()
                        .getOrDefault(emptyList())

                _deleteSuccess.value = true
                _pendingDeleteEvent.value = null
                closePreview()

            } else {

                _uiState.update {
                    it.copy(
                        error = result.exceptionOrNull()?.message
                            ?: "Failed to delete event"
                    )
                }

                _pendingDeleteEvent.value = null
            }
        }
    }

    /** User cancelled deletion. */
    fun cancelDelete() {
        _pendingDeleteEvent.value = null
    }

    // ── Form field updaters ───────────────────────────────────────────────────

    fun updateTitle(value: String)       { _uiState.value = _uiState.value.copy(title = value) }
    fun updateDescription(value: String) { _uiState.value = _uiState.value.copy(description = value) }
    fun updateDate(value: String)        { _uiState.value = _uiState.value.copy(date = value) }
    fun updateVenue(value: String)       { _uiState.value = _uiState.value.copy(venue = value) }
    fun updateStartTime(value: String)   { _uiState.value = _uiState.value.copy(startTime = value) }
    fun updateEndTime(value: String)     { _uiState.value = _uiState.value.copy(endTime = value) }
    fun updatePosterEnabled(value: Boolean) { _uiState.value = _uiState.value.copy(isPoster = value) }
    fun updatePosterUrl(value: String)   { _uiState.value = _uiState.value.copy(posterUrl = value) }
    fun updatePosterImage(uri: Uri) { _uiState.value = _uiState.value.copy(selectedPosterUri = uri) }
    fun updateClubName(value: String)    { _uiState.value = _uiState.value.copy(clubName = value) }
    fun updateCategory(value: String)    { _uiState.value = _uiState.value.copy(category = value) }

    fun updateClub(
        name: String,
        id: Int?
    ) {
        _uiState.value = _uiState.value.copy(
            clubName = name,
            selectedClubId = id
        )
    }

    fun updateCategory(
        name: String,
        id: Int?
    ) {
        _uiState.value = _uiState.value.copy(
            category = name,
            selectedCategoryId = id
        )
    }
    fun updateVisibilityConfiguration(value: VisibilityApiConfiguration) {
        _uiState.value = _uiState.value.copy(visibilityConfiguration = value)
    }
    fun updateEnableChat(value: Boolean) { _uiState.value = _uiState.value.copy(enableChat = value) }

    fun updateRegistrationType(value: String) {
        _uiState.value = _uiState.value.copy(
            registrationType = value,
            registrationLink = if (value != "Link") "" else _uiState.value.registrationLink
        )
    }
    fun updateRegistrationLink(value: String) { _uiState.value = _uiState.value.copy(registrationLink = value) }

    fun setLocation(lat: Double, lng: Double) {
        _uiState.value = _uiState.value.copy(selectedLocation = Pair(lat, lng))
    }
    fun setScreenLocation(xRatio: Float, yRatio: Float) {
        _uiState.value = _uiState.value.copy(selectedRatio = Pair(xRatio, yRatio))
    }

    fun resetForm() {
        _uiState.value = EventUiState(success = false)
        _isEditMode.value = false
        _editingEventId.value = -1
    }

    // ── Create event ──────────────────────────────────────────────────────────

    fun createEvent(createdBy: Int) {
        val state = _uiState.value

        if (state.title.isBlank())           { _uiState.value = state.copy(error = "Title required");            return }
        if (state.description.isBlank())     { _uiState.value = state.copy(error = "Description required");      return }
        if (state.date.isBlank())            { _uiState.value = state.copy(error = "Date required");             return }
        if (state.venue.isBlank())           { _uiState.value = state.copy(error = "Venue required");            return }
        if (state.startTime.isBlank())       { _uiState.value = state.copy(error = "Start time required");       return }
        if (state.category.isBlank())        { _uiState.value = state.copy(error = "Category required");         return }
        val visibility = state.visibilityConfiguration.toSelection()?.toApiConfiguration()
            ?: run {
                _uiState.value = state.copy(error = "Select a supported visibility scope and value")
                return
            }
        if (state.registrationType == "Link" && state.registrationLink.isBlank()) {
            _uiState.value = state.copy(error = "Registration link required"); return
        }

        val location = state.selectedLocation
            ?: run {
                _uiState.value = state.copy(error = "Location required")
                return
            }

        val start = toIsoDateTime(state.date, state.startTime)
            ?: run {
                _uiState.value = state.copy(error = "Invalid start date or time")
                return
            }

        val end = if (state.endTime.isBlank()) {
            null
        } else {
            toIsoDateTime(state.date, state.endTime)
                ?: run {
                    _uiState.value = state.copy(error = "Invalid end date or time")
                    return
                }
        }

        val registrationRequired = state.registrationType != "No"
        val inAppRegistration    = state.registrationType == "In-App"

        val request = CreateEventRequest(
            title = state.title,
            description = state.description,
            latitude = location.first,
            longitude = location.second,
            startTime = start,
            endTime = end,
            clubId = state.selectedClubId,
            hostName = state.clubName.takeIf { state.selectedClubId != null },
            venue = state.venue,
            visibilityType = visibility.scope?.name,
            visibilityValue = visibility.value,
            registrationType = when (state.registrationType) {
                "In-App" -> "THROUGH_APP"
                "Link" -> "THROUGH_LINK"
                else -> "NONE"
            },
            registrationLink = state.registrationLink.ifBlank { null },
            priority = 1,
            categoryId = state.selectedCategoryId
                ?: run {
                    _uiState.value = state.copy(error = "Category required")
                    return
                }
        )

        viewModelScope.launch {

            val poster = if (state.isPoster) state.selectedPosterUri?.let { uri ->
                runCatching {
                    ImageConverter.uriToMultipart(
                        context = getApplication(),
                        uri = uri,
                        partName = "poster"
                    )
                }.getOrNull() ?: run {
                    _uiState.value = state.copy(error = "Unable to read selected poster image")
                    return@launch
                }
            } else null

            val result = repository.createEvent(
                request = request,
                poster = poster
            )

            result.onSuccess {
                repository.getMyEvents()
                    .onSuccess { events ->
                        _myEvents.value = events
                    }
                    .onFailure { error ->
                        println("EVENT REFRESH ERROR: ${error.message}")
                    }

                _uiState.value = EventUiState(success = true)
            }.onFailure { error ->
                println("CREATE EVENT ERROR: ${error.message}")

                _uiState.value = state.copy(
                    error = error.message ?: "Failed to create event",
                    success = false
                )
            }
        }

        println("CreateEvent called: $request")
    }
}
@RequiresApi(Build.VERSION_CODES.O)
private fun toIsoDateTime(date: String, time: String): String? {
    if (date.isBlank() || time.isBlank()) return null

    return try {
        val locale = Locale.getDefault()
        val localDate = runCatching {
            LocalDate.parse(date, DateTimeFormatter.ofPattern("dd/MM/yyyy", locale))
        }.getOrElse {
            LocalDate.parse(date, DateTimeFormatter.ofPattern("dd MMM yyyy", locale))
        }
        val localTime = LocalTime.parse(time, DateTimeFormatter.ofPattern("hh:mm a", locale))
        val localDateTime = localDate.atTime(localTime)

        localDateTime
            .atZone(java.time.ZoneId.systemDefault())
            .toInstant()
            .toString()

    } catch (e: Exception) {
        println("DATE TIME CONVERSION ERROR: ${e.message}")
        null
    }
}

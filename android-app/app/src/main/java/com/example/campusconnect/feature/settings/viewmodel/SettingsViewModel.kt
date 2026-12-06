package com.example.campusconnect.feature.settings.viewmodel

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusconnect.feature.settings.data.ProfileVisibilityRepository
import com.example.campusconnect.feature.settings.data.UpdateProfileVisibilityPreferencesRequest
import com.example.campusconnect.core.visibility.VisibilityApiConfiguration
import com.example.campusconnect.core.visibility.VisibilityScope
import com.example.campusconnect.core.visibility.VisibilitySelectionValue
import com.example.campusconnect.core.visibility.VisibilityDefinitions
import com.example.campusconnect.feature.metadata.clubs.ClubRepositoryProvider
import com.example.campusconnect.feature.metadata.courses.CourseRepositoryProvider
import com.example.campusconnect.feature.metadata.hostels.HostelRepositoryProvider
import com.example.campusconnect.feature.profile.data.remote.response.ProfileVisibilityPreferencesResponse
import com.example.campusconnect.feature.profile.data.repo.ApiProfileRepository
import com.example.campusconnect.feature.profile.model.ClubStatus
import androidx.compose.ui.platform.LocalContext
import com.example.campusconnect.CampusConnectApplication
import com.example.campusconnect.core.location.TrackingMode
import com.example.campusconnect.core.location.TrackingModePreferences
import com.example.campusconnect.feature.settings.model.*
import kotlinx.coroutines.launch

// --- Which modal sheet (if any) is currently showing over the Settings list -----------
// LOCATION_VISIBILITY and SELECT_CLUBS are treated as a small chained stack: opening
// Select Clubs from within Location Visibility, then closing it, returns to Location
// Visibility rather than closing everything.
enum class SettingsSheet {
    LOCATION_VISIBILITY, SELECT_CLUBS, LOCATION_TRACKING_MODE, APP_APPEARANCE, LANGUAGE, DELETE_ACCOUNT
}

// --- Settings screen state holder --------------------------------------------------
// Profile visibility is loaded and saved through the existing backend preferences API.
class SettingsViewModel(
    private val profileVisibilityRepository: ProfileVisibilityRepository = ProfileVisibilityRepository()
) : ViewModel() {

    // --- Main list ---------------------------------------------------------------
    val sections: List<SettingsSection> = SettingsContent.sections()
    val dangerItem: SettingsItem = SettingsContent.dangerItem()

    var activeSheet by mutableStateOf<SettingsSheet?>(null)
        private set

    fun openSheet(sheet: SettingsSheet) { activeSheet = sheet }
    fun closeSheet() { activeSheet = null }

    val trackingMode = TrackingModePreferences.mode

    fun selectTrackingMode(mode: TrackingMode) {
        TrackingModePreferences.setMode(mode)
    }

    // --- Profile Visibility (full screen) -------------------------------------------
    val alwaysVisibleFields: List<AlwaysVisibleField> = ProfileVisibilityDefaults.alwaysVisibleFields()
    val visibilityToggles = mutableStateListOf(*ProfileVisibilityDefaults.controlFields().toTypedArray())
    var visibilitySaving by mutableStateOf(false)
        private set
    var visibilityError by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch {
            profileVisibilityRepository.get().onSuccess(::applyVisibilityPreferences)
                .onFailure { visibilityError = it.message }
        }
    }

    fun setVisibilityToggle(id: VisibilityFieldId, isOn: Boolean) {
        val index = visibilityToggles.indexOfFirst { it.id == id }
        if (index != -1) {
            visibilityToggles[index] = visibilityToggles[index].copy(isOn = isOn)
        }
    }

    fun saveProfileVisibility(onSaved: () -> Unit) {
        if (visibilitySaving) return
        val values = visibilityToggles.associate { it.id to it.isOn }
        visibilitySaving = true
        visibilityError = null
        viewModelScope.launch {
            profileVisibilityRepository.update(
                UpdateProfileVisibilityPreferencesRequest(
                    showPhone = values[VisibilityFieldId.PHONE_NUMBER] ?: false,
                    showSocials = values[VisibilityFieldId.SOCIAL_LINKS] ?: true,
                    showHometown = values[VisibilityFieldId.HOMETOWN] ?: false,
                    showGender = values[VisibilityFieldId.GENDER] ?: false,
                    showAge = values[VisibilityFieldId.AGE] ?: false,
                    showHonor = values[VisibilityFieldId.HONORS_ACHIEVEMENTS] ?: false
                )
            ).onSuccess { response ->
                applyVisibilityPreferences(response)
                onSaved()
            }.onFailure { visibilityError = it.message }
            visibilitySaving = false
        }
    }

    private fun applyVisibilityPreferences(
        response: com.example.campusconnect.feature.profile.data.remote.response.ProfileVisibilityPreferencesResponse
    ) {
        val values = mapOf(
            VisibilityFieldId.PHONE_NUMBER to (response.showPhone ?: false),
            VisibilityFieldId.SOCIAL_LINKS to (response.showSocials ?: true),
            VisibilityFieldId.HOMETOWN to (response.showHometown ?: true),
            VisibilityFieldId.GENDER to (response.showGender ?: true),
            VisibilityFieldId.AGE to (response.showAge ?: false),
            VisibilityFieldId.HONORS_ACHIEVEMENTS to (response.showHonor ?: true)
        )
        visibilityToggles.indices.forEach { index ->
            val toggle = visibilityToggles[index]
            visibilityToggles[index] = toggle.copy(isOn = values[toggle.id] ?: false)
        }
        visibilityError = null
    }

    // --- Manage Social Links (full screen) -------------------------------------------
    val socialLinks = mutableStateListOf(*SocialLinkDefaults.defaultLinks().toTypedArray())
    private var nextSocialLinkId = socialLinks.maxOf { it.id } + 1

    fun updateSocialLinkUrl(id: Int, url: String) {
        val index = socialLinks.indexOfFirst { it.id == id }
        if (index != -1) {
            socialLinks[index] = socialLinks[index].copy(url = url)
        }
    }

    fun addSocialLink() {
        socialLinks.add(SocialLinkDefaults.blankLink(nextSocialLinkId))
        nextSocialLinkId += 1
    }

    fun removeSocialLink(id: Int) {
        socialLinks.removeAll { it.id == id }
    }

    // --- Notifications (full screen) -------------------------------------------------
    val activityNotifications = mutableStateListOf(*NotificationDefaults.activityToggles().toTypedArray())
    val systemNotifications = mutableStateListOf(*NotificationDefaults.systemToggles().toTypedArray())

    fun setNotificationToggle(
        list: SnapshotStateList<NotificationToggle>,
        id: NotificationId,
        isOn: Boolean
    ) {
        val index = list.indexOfFirst { it.id == id }
        if (index != -1) {
            list[index] = list[index].copy(isOn = isOn)
        }
    }

    // --- Location Visibility + Select Clubs (chained bottom sheets) -----------------
    val locationOptions: List<LocationVisibilityOption> = LocationVisibilityDefaults.options()
    var selectedLocationOption by mutableStateOf(LocationVisibilityId.CONNECTIONS_ONLY)
        private set
    private var visibleLocationOption by mutableStateOf(LocationVisibilityId.CONNECTIONS_ONLY)
    private var visibleLocationValue by mutableStateOf<VisibilitySelectionValue?>(null)
    var locationSheetKey by mutableIntStateOf(0)
        private set
    var selectedLocationValue by mutableStateOf<VisibilitySelectionValue?>(null)
        private set
    val clubs = mutableStateListOf<SelectableClub>()
    val hostels = mutableStateListOf<SelectableClub>()
    val courses = mutableStateListOf<SelectableClub>()
    var locationVisibilityLoading by mutableStateOf(false)
        private set
    var locationVisibilitySaving by mutableStateOf(false)
        private set
    var locationVisibilityError by mutableStateOf<String?>(null)
        private set
    var clubSearchQuery by mutableStateOf("")
        private set

    val filteredClubs: List<SelectableClub>
        get() = if (clubSearchQuery.isBlank()) {
            clubs
        } else {
            clubs.filter { it.name.contains(clubSearchQuery, ignoreCase = true) }
        }

    fun selectLocationOption(id: LocationVisibilityId) {
        if (id == LocationVisibilityId.HIDDEN) {
            selectedLocationOption = id
            return
        }

        selectedLocationOption = id
        selectedLocationValue = if (id == visibleLocationOption) visibleLocationValue else null
        visibleLocationOption = id
        visibleLocationValue = selectedLocationValue
        if (id == LocationVisibilityId.CLUB || id == LocationVisibilityId.HOSTEL || id == LocationVisibilityId.COURSE) {
            activeSheet = SettingsSheet.SELECT_CLUBS
        }
    }

    fun openLocationVisibility() {
        locationSheetKey += 1
        activeSheet = SettingsSheet.LOCATION_VISIBILITY
        loadLocationVisibility()
    }

    fun selectLocationValue(value: VisibilitySelectionValue) {
        selectedLocationValue = value
        visibleLocationValue = value
    }

    fun toggleClubSelection(id: Int) {
        selectedLocationValue = when (selectedLocationOption) {
            LocationVisibilityId.CLUB -> VisibilitySelectionValue.ClubId(id)
            LocationVisibilityId.HOSTEL -> VisibilitySelectionValue.HostelId(id)
            LocationVisibilityId.COURSE -> VisibilitySelectionValue.CourseId(id)
            else -> selectedLocationValue
        }
        visibleLocationValue = selectedLocationValue
    }

    fun loadLocationVisibility() {
        if (locationVisibilityLoading) return
        locationVisibilityLoading = true
        locationVisibilityError = null
        viewModelScope.launch {
            try {
                profileVisibilityRepository.get().onSuccess(::applyLocationVisibility)
                    .onFailure { locationVisibilityError = it.message ?: "Couldn't load location visibility." }
                loadLocationMetadata()
            } finally {
                locationVisibilityLoading = false
            }
        }
    }

    private suspend fun loadLocationMetadata() {
        val context = CampusConnectApplication.instance.applicationContext
        runCatching {
            val result = ApiProfileRepository(
                courseRepository = CourseRepositoryProvider.getRepository(context)
            ).getMyClubs()
            result.getOrThrow()
                .filter { it.status == ClubStatus.JOINED || it.status == ClubStatus.LEAD }
                .map { SelectableClub(it.clubId, it.name, false) }
        }.onSuccess { clubs.clear(); clubs.addAll(it) }
            .onFailure { locationVisibilityError = it.message ?: "Couldn't load clubs." }

        runCatching {
            val repository = HostelRepositoryProvider.getRepository(context)
            repository.getAllHostels()
            repository.ensureHostelsCached().getOrThrow()
            repository.getAllHostels().map { SelectableClub(it.id, it.displayLabel(), false) }
        }.onSuccess { hostels.clear(); hostels.addAll(it) }
            .onFailure { if (locationVisibilityError == null) locationVisibilityError = it.message ?: "Couldn't load hostels." }

        runCatching {
            val repository = CourseRepositoryProvider.getRepository(context)
            repository.ensureCoursesCached().getOrThrow()
            repository.getAllCourses().map {
                SelectableClub(it.courseId, listOfNotNull(it.degree, it.programName).filter(String::isNotBlank).joinToString(" — "), false)
            }
        }.onSuccess { courses.clear(); courses.addAll(it) }
            .onFailure { if (locationVisibilityError == null) locationVisibilityError = it.message ?: "Couldn't load courses." }
    }

    private fun applyLocationVisibility(response: ProfileVisibilityPreferencesResponse) {
        val scope = response.visibilityType?.let { runCatching { VisibilityScope.valueOf(it) }.getOrNull() }
        val configuration = VisibilityApiConfiguration(scope, response.visibilityValue)
        val selection = configuration.toSelection()
        if (scope != null && selection == null) {
            locationVisibilityError = "The saved visibility option isn't supported by this app. Choose a supported option to replace it."
            if (response.showPresence == false) selectedLocationOption = LocationVisibilityId.HIDDEN
            return
        }
        val savedVisibleOption = when (selection?.scope) {
            null -> LocationVisibilityId.PUBLIC
            VisibilityScope.PUBLIC -> LocationVisibilityId.PUBLIC
            VisibilityScope.CONNECTIONS -> LocationVisibilityId.CONNECTIONS_ONLY
            VisibilityScope.CLUB -> LocationVisibilityId.CLUB
            VisibilityScope.HOSTEL -> LocationVisibilityId.HOSTEL
            VisibilityScope.COURSE -> LocationVisibilityId.COURSE
            VisibilityScope.ACADEMIC_YEAR -> LocationVisibilityId.ACADEMIC_YEAR
            VisibilityScope.BATCH -> {
                locationVisibilityError = "Batch visibility isn't supported by this app. Choose a supported option to replace it."
                return
            }
        }
        visibleLocationOption = savedVisibleOption
        visibleLocationValue = selection?.value
        selectedLocationOption = if (response.showPresence == false) {
            LocationVisibilityId.HIDDEN
        } else {
            savedVisibleOption
        }
        selectedLocationValue = visibleLocationValue
    }

    fun saveLocationVisibility(onSaved: () -> Unit) {
        if (locationVisibilitySaving) return
        val showPresence = selectedLocationOption != LocationVisibilityId.HIDDEN
        val scope = locationOptions.firstOrNull { it.id == selectedLocationOption }?.scope
        val value = selectedLocationValue
        val configuration = if (!showPresence) {
            null
        } else {
            try {
                if (scope == null || scope == VisibilityScope.PUBLIC) {
                    VisibilityApiConfiguration(scope, null)
                } else {
                    com.example.campusconnect.core.visibility.VisibilitySelection(scope, value).toApiConfiguration()
                }
            } catch (error: IllegalArgumentException) {
                locationVisibilityError = error.message ?: "Choose a valid visibility value."
                return
            } catch (error: IllegalStateException) {
                locationVisibilityError = error.message ?: "This visibility option is unsupported."
                return
            }
        }
        locationVisibilitySaving = true
        locationVisibilityError = null
        viewModelScope.launch {
            profileVisibilityRepository.updateLocationVisibility(showPresence, configuration)
                .onSuccess { response -> applyLocationVisibility(response); onSaved() }
                .onFailure { locationVisibilityError = it.message ?: "Couldn't save location visibility." }
            locationVisibilitySaving = false
        }
    }

    fun updateClubSearchQuery(query: String) {
        clubSearchQuery = query
    }

    // --- App Appearance (bottom sheet) -----------------------------------------------
    val themeOptions: List<ThemeOption> = AppearanceDefaults.options()
    var selectedTheme by mutableStateOf(ThemeOptionId.LIGHT)
        private set

    fun selectTheme(id: ThemeOptionId) { selectedTheme = id }

    // --- Language (bottom sheet) -------------------------------------------------
    val languageOptions: List<LanguageOption> = LanguageDefaults.options()
    var selectedLanguage by mutableStateOf(LanguageOptionId.ENGLISH)
        private set

    fun selectLanguage(id: LanguageOptionId) { selectedLanguage = id }
}

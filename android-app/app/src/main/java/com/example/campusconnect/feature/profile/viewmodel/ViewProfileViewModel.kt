package com.example.campusconnect.feature.profile.viewmodel

import android.app.Application
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

import com.example.campusconnect.feature.profile.model.PublicUserProfile
import com.example.campusconnect.feature.profile.model.ProfileStats
import com.example.campusconnect.feature.profile.model.StatPanel
import com.example.campusconnect.feature.profile.model.ConnectionStatus
import com.example.campusconnect.feature.metadata.hostels.Hostel
import com.example.campusconnect.feature.metadata.hostels.HostelRepositoryProvider

class ViewProfileViewModel(
    application: Application,
    private val userId: Int
) : BaseProfileViewModel(application) {

    private val hostelRepository = HostelRepositoryProvider.getRepository(application.applicationContext)

    val hostels = mutableStateListOf<Hostel>()

    override var profile by mutableStateOf(PublicUserProfile())

    var stats by mutableStateOf(ProfileStats())
        private set

    // ---------------------------------------------------------
    // Lazy-loading state
    // ---------------------------------------------------------

    private var connectionsLoaded = false
    private var clubsLoaded = false
    private var interestsLoaded = false
    private var honorsLoaded = false

    private var connectionsLoading = false
    private var clubsLoading = false
    private var interestsLoading = false
    private var honorsLoading = false

    init {
        loadViewedProfile()
        loadHostelMetadata()
    }

    private fun loadHostelMetadata() {
        viewModelScope.launch {
            val cached = runCatching { hostelRepository.getAllHostels() }.getOrDefault(emptyList())
            hostels.clear()
            hostels.addAll(cached)

            // Use the existing cache TTL; fetch only when its metadata is stale or incomplete.
            hostelRepository.ensureHostelsCached()
                .onSuccess {
                    hostels.clear()
                    hostels.addAll(hostelRepository.getAllHostels())
                }
        }
    }

    // ---------------------------------------------------------
    // Initial profile loading
    // Only profile + stats
    // ---------------------------------------------------------

    private fun loadViewedProfile() {
        loadProfileRequest()
        loadStatsRequest()
    }

    fun retryProfileLoad() = loadProfileRequest()

    fun retryStatsLoad() = loadStatsRequest()

    suspend fun refreshProfileData() {
        coroutineScope {
            awaitAll(async { refreshProfile() }, async { refreshStats() })
        }
        when (activePanel) {
            StatPanel.CONNECTIONS -> repository.getUserConnections(userId).onSuccess { connections.replaceAll(it) }
            StatPanel.CLUBS -> repository.getUserClubs(userId).onSuccess { clubs.replaceAll(it) }
            StatPanel.INTERESTS -> repository.getUserInterests(userId).onSuccess { interests.replaceAll(it) }
            StatPanel.HONOR -> repository.getUserHonors(userId).onSuccess {
                honorRank = it.honorRank; badges.replaceAll(it.badges); medals.replaceAll(it.medals)
            }
            null -> Unit
        }
    }

    private suspend fun refreshProfile() {
        if (isProfileLoading) snapshotFlow { isProfileLoading }.first { !it }
        isProfileLoading = true
        profileLoadError = null
        try {
            repository.getProfile(userId).onSuccess { profile = it; hasLoadedProfile = true }
                .onFailure { profileLoadError = it.message ?: "Couldn't load profile." }
        } catch (error: CancellationException) { throw error }
        catch (error: Exception) { profileLoadError = error.message ?: "Couldn't load profile." }
        finally { isProfileLoading = false }
    }

    private suspend fun refreshStats() {
        if (isStatsLoading) snapshotFlow { isStatsLoading }.first { !it }
        isStatsLoading = true
        statsLoadError = null
        try {
            repository.getUserStats(userId).onSuccess { stats = it; hasLoadedStats = true }
                .onFailure { statsLoadError = it.message ?: "Couldn't load profile stats." }
        } catch (error: CancellationException) { throw error }
        catch (error: Exception) { statsLoadError = error.message ?: "Couldn't load profile stats." }
        finally { isStatsLoading = false }
    }

    private fun loadProfileRequest() {
        if (isProfileLoading || hasLoadedProfile) return
        isProfileLoading = true
        profileLoadError = null
        viewModelScope.launch {
            try {
                repository.getProfile(userId)
                    .onSuccess {
                        profile = it
                        hasLoadedProfile = true
                    }
                    .onFailure {
                        profileLoadError = it.message ?: "Couldn't load profile."
                    }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                profileLoadError = error.message ?: "Couldn't load profile."
            } finally {
                isProfileLoading = false
            }
        }
    }

    private fun loadStatsRequest() {
        if (isStatsLoading || hasLoadedStats) return
        isStatsLoading = true
        statsLoadError = null
        viewModelScope.launch {
            try {
                repository.getUserStats(userId)
                    .onSuccess {
                        stats = it
                        hasLoadedStats = true
                    }
                    .onFailure {
                        statsLoadError = it.message ?: "Couldn't load profile stats."
                    }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                statsLoadError = error.message ?: "Couldn't load profile stats."
            } finally {
                isStatsLoading = false
            }
        }
    }

    // ---------------------------------------------------------
    // Connection actions
    // ---------------------------------------------------------

    fun sendConnectionRequest() {
        viewModelScope.launch {
            repository
                .sendConnectionRequest(userId)
                .onSuccess {
                    profile = profile.copy(
                        relationshipStatus =
                            ConnectionStatus.PENDING
                    )
                }
                .onFailure {
                    errorMessage = it.message
                }
        }
    }

    fun removeConnection() {
        viewModelScope.launch {
            repository
                .removeConnection(userId)
                .onSuccess {
                    profile = profile.copy(
                        relationshipStatus =
                            ConnectionStatus.NOT_CONNECTED
                    )
                }
                .onFailure {
                    errorMessage = it.message
                }
        }
    }

    // ---------------------------------------------------------
    // Lazy loading - Connections
    // ---------------------------------------------------------

    private fun loadConnections() {

        if (
            connectionsLoaded ||
            connectionsLoading
        ) {
            return
        }

        connectionsLoading = true

        viewModelScope.launch {

            repository
                .getUserConnections(userId)
                .onSuccess {

                    connections.clear()
                    connections.addAll(it)

                    // Mark loaded even if result is empty
                    connectionsLoaded = true
                }
                .onFailure {

                    errorMessage = it.message
                }

            connectionsLoading = false
        }
    }

    // ---------------------------------------------------------
    // Lazy loading - Clubs
    // ---------------------------------------------------------

    private fun loadClubs() {

        if (
            clubsLoaded ||
            clubsLoading
        ) {
            return
        }

        clubsLoading = true

        viewModelScope.launch {

            repository
                .getUserClubs(userId)
                .onSuccess {

                    clubs.clear()
                    clubs.addAll(it)

                    clubsLoaded = true
                }
                .onFailure {

                    errorMessage = it.message
                }

            clubsLoading = false
        }
    }

    // ---------------------------------------------------------
    // Lazy loading - Interests
    // ---------------------------------------------------------

    private fun loadInterests() {

        if (
            interestsLoaded ||
            interestsLoading
        ) {
            return
        }

        interestsLoading = true

        viewModelScope.launch {

            repository
                .getUserInterests(userId)
                .onSuccess {

                    interests.clear()
                    interests.addAll(it)

                    interestsLoaded = true
                }
                .onFailure {

                    errorMessage = it.message
                }

            interestsLoading = false
        }
    }

    // ---------------------------------------------------------
    // Lazy loading - Honors
    // ---------------------------------------------------------

    private fun loadHonor() {

        if (
            honorsLoaded ||
            honorsLoading
        ) {
            return
        }

        honorsLoading = true

        viewModelScope.launch {

            repository
                .getUserHonors(userId)
                .onSuccess { honors ->

                    honorRank = honors.honorRank

                    badges.clear()
                    badges.addAll(honors.badges)

                    medals.clear()
                    medals.addAll(honors.medals)

                    honorsLoaded = true
                }
                .onFailure {

                    errorMessage = it.message
                }

            honorsLoading = false
        }
    }

    // ---------------------------------------------------------
    // Panel handling
    // ---------------------------------------------------------

    override fun togglePanel(
        panel: StatPanel
    ) {

        super.togglePanel(panel)

        // Only load when panel becomes active
        if (activePanel != panel) {
            return
        }

        when (panel) {

            StatPanel.CONNECTIONS -> {
                loadConnections()
            }

            StatPanel.CLUBS -> {
                loadClubs()
            }

            StatPanel.INTERESTS -> {
                loadInterests()
            }

            StatPanel.HONOR -> {
                loadHonor()
            }

            else -> Unit
        }
    }

    // ---------------------------------------------------------
    // Factory
    // ---------------------------------------------------------

    companion object {

        fun factory(
            application: Application,
            userId: Int
        ) = object : ViewModelProvider.Factory {

            override fun <T : ViewModel> create(
                modelClass: Class<T>
            ): T {

                @Suppress("UNCHECKED_CAST")

                return ViewProfileViewModel(
                    application = application,
                    userId = userId
                ) as T
            }
        }
    }
}

private fun <T> androidx.compose.runtime.snapshots.SnapshotStateList<T>.replaceAll(items: List<T>) {
    clear()
    addAll(items)
}

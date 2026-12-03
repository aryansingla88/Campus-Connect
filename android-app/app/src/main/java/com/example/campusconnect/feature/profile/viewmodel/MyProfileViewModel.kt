package com.example.campusconnect.feature.profile.viewmodel

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

import com.example.campusconnect.feature.profile.model.*
import com.example.campusconnect.feature.metadata.hostels.Hostel
import com.example.campusconnect.feature.metadata.hostels.HostelRepositoryProvider

class MyProfileViewModel(
    application: Application
) : BaseProfileViewModel(application) {

    private val hostelRepository = HostelRepositoryProvider.getRepository(application.applicationContext)
    private val honorReorderMutex = Mutex()

    val hostels = mutableStateListOf<Hostel>()
    var hostelsLoading by mutableStateOf(false)
        private set
    var hostelsError by mutableStateOf<String?>(null)
        private set

    override var profile by mutableStateOf(PublicUserProfile())

    var stats by mutableStateOf(ProfileStats())
        private set

    // per‑panel loaded flags – in‑memory cache
    private var connectionsLoaded = false
    private var clubsLoaded = false
    private var honorsLoaded = false
    private var interestsLoaded = false

    var editableProfile by mutableStateOf(PublicUserProfile())
        private set

    var isEditMode by mutableStateOf(false)
        private set

    var activeManagePanel by mutableStateOf<StatPanel?>(null)
        private set

    val incomingRequests = mutableStateListOf<ConnectionRequest>()

    val sentInvites = mutableStateListOf<ConnectionRequest>()

    val searchResults = mutableStateListOf<Connection>()

    var selectedAvatarUri by mutableStateOf<Uri?>(null)
        private set

    var isSavingHonorOrder by mutableStateOf(false)
        private set

    init {
        loadMyData()
        loadHostelOptions()
    }

    fun loadHostelOptions() {
        if (hostelsLoading) return
        viewModelScope.launch {
            hostelsLoading = true
            hostelsError = null
            val cached = runCatching { hostelRepository.getAllHostels() }.getOrDefault(emptyList())
            hostels.clear()
            hostels.addAll(cached)
            hostelRepository.ensureHostelsCached()
                .onSuccess {
                    hostels.clear()
                    hostels.addAll(hostelRepository.getAllHostels())
                }
                .onFailure { hostelsError = it.message ?: "Couldn't load residence options" }
            hostelsLoading = false
        }
    }

    fun updateAvatar(uri: Uri) {
        selectedAvatarUri = uri
    }

    private fun loadMyData() {
        loadProfileRequest()
        loadStatsRequest()
    }

    fun retryProfileLoad() = loadProfileRequest()

    fun retryStatsLoad() = loadStatsRequest()

    suspend fun refreshProfileData() {
        coroutineScope {
            awaitAll(
                async { fetchProfile(force = true) },
                async { fetchStats(force = true) }
            )
        }
        activePanel?.let { panel -> refreshPanel(panel) }
    }

    private suspend fun refreshPanel(panel: StatPanel) {
        when (panel) {
            StatPanel.CONNECTIONS -> repository.getMyConnections().onSuccess { connections.replaceAll(it) }
            StatPanel.CLUBS -> repository.getMyClubs().onSuccess { clubs.replaceAll(it) }
            StatPanel.HONOR -> repository.getProfileHonors().onSuccess {
                honorRank = it.honorRank; badges.replaceAll(it.badges); medals.replaceAll(it.medals)
            }
            StatPanel.INTERESTS -> repository.getSelectedInterests().onSuccess { interests.replaceAll(it) }
        }
    }

    private suspend fun fetchProfile(force: Boolean) {
        if (isProfileLoading) snapshotFlow { isProfileLoading }.first { !it }
        if (!force && hasLoadedProfile) return
        isProfileLoading = true
        profileLoadError = null
        try {
            repository.getMyProfile().onSuccess {
                profile = it
                if (!isEditMode) editableProfile = it.copy()
                hasLoadedProfile = true
            }
                .onFailure { profileLoadError = it.message ?: "Couldn't load profile." }
        } catch (error: CancellationException) { throw error }
        catch (error: Exception) { profileLoadError = error.message ?: "Couldn't load profile." }
        finally { isProfileLoading = false }
    }

    private suspend fun fetchStats(force: Boolean) {
        if (isStatsLoading) snapshotFlow { isStatsLoading }.first { !it }
        if (!force && hasLoadedStats) return
        isStatsLoading = true
        statsLoadError = null
        try {
            repository.getMyStats().onSuccess { stats = it; hasLoadedStats = true }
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
                repository.getMyProfile()
                    .onSuccess {
                        profile = it
                        editableProfile = it.copy()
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
                repository.getMyStats()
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

    override fun togglePanel(panel: StatPanel) {
        super.togglePanel(panel)
        if (activePanel == panel) {
            loadPanelData(panel)
        }
    }

    private fun loadPanelData(panel: StatPanel) {
        when (panel) {
            StatPanel.CONNECTIONS -> if (!connectionsLoaded) loadConnections()
            StatPanel.CLUBS -> if (!clubsLoaded) loadClubs()
            StatPanel.HONOR -> if (!honorsLoaded) loadHonors()
            StatPanel.INTERESTS -> if (!interestsLoaded) loadInterests()
        }
    }

    fun openManagePanel(panel: StatPanel) {
        activeManagePanel = panel
        when (panel) {
            StatPanel.CONNECTIONS -> loadConnectionRequests()
            StatPanel.INTERESTS -> loadAllInterestsIfNeeded()
            else -> {}
        }
    }

    fun closeManagePanel() {
        activeManagePanel = null
    }

    fun startEditing() {
        editableProfile = profile.copy()
        isEditMode = true
    }

    fun updateEditableProfile(updated: PublicUserProfile) {
        editableProfile = updated
    }

    fun cancelEditing() {
        editableProfile = profile.copy()
        selectedAvatarUri = null
        isEditMode = false
    }

    fun saveProfileChanges() {
        viewModelScope.launch {
            repository
                .updateProfile(
                    profile = editableProfile,
                    imageUri = selectedAvatarUri
                )
                .onSuccess {
                    profile = it
                    editableProfile = it.copy()
                    selectedAvatarUri = null
                    isEditMode = false
                }
                .onFailure {
                    errorMessage = it.message
                }
        }
    }

    fun sendConnectionRequest(userId: Int) {
        viewModelScope.launch {
            repository
                .sendConnectionRequest(userId)
                .onSuccess {

                    val connectionIndex = connections.indexOfFirst {
                        it.userId == userId
                    }

                    if (connectionIndex != -1) {
                        connections[connectionIndex] =
                            connections[connectionIndex].copy(
                                status = ConnectionStatus.PENDING
                            )
                    }

                    val searchIndex = searchResults.indexOfFirst {
                        it.userId == userId
                    }

                    if (searchIndex != -1) {
                        searchResults[searchIndex] =
                            searchResults[searchIndex].copy(
                                status = ConnectionStatus.PENDING
                            )
                    }
                }
                .onFailure {
                    errorMessage = it.message
                }
        }
    }

    fun cancelConnectionRequest(userId: Int) {
        viewModelScope.launch {
            repository
                .removeConnectionRequest(userId)
                .onSuccess {
                    val connectionIndex =
                        connections.indexOfFirst { it.userId == userId }

                    if (connectionIndex != -1) {
                        connections[connectionIndex] =
                            connections[connectionIndex].copy(
                                status = ConnectionStatus.NOT_CONNECTED
                            )
                    }

                    val searchIndex =
                        searchResults.indexOfFirst { it.userId == userId }

                    if (searchIndex != -1) {
                        searchResults[searchIndex] =
                            searchResults[searchIndex].copy(
                                status = ConnectionStatus.NOT_CONNECTED
                            )
                    }
                }
                .onFailure {
                    errorMessage = it.message
                }
        }
    }
    fun removeConnection(userId: Int) {
        viewModelScope.launch {
            repository
                .removeConnection(userId)
                .onSuccess {

                    val connectionIndex = connections.indexOfFirst {
                        it.userId == userId
                    }

                    if (connectionIndex != -1) {
                        connections[connectionIndex] =
                            connections[connectionIndex].copy(
                                status = ConnectionStatus.NOT_CONNECTED
                            )
                    }

                    val searchIndex = searchResults.indexOfFirst {
                        it.userId == userId
                    }

                    if (searchIndex != -1) {
                        searchResults[searchIndex] =
                            searchResults[searchIndex].copy(
                                status = ConnectionStatus.NOT_CONNECTED
                            )
                    }
                    loadStats()
                }
                .onFailure {
                    errorMessage = it.message
                }
        }
    }

    fun acceptRequest(userId: Int) {
        viewModelScope.launch {
            repository
                .acceptConnectionRequest(userId)
                .onSuccess {
                    incomingRequests.removeAll {
                        it.userId == userId
                    }

                    loadConnections()
                    loadConnectionRequests()
                    loadStats()
                }
                .onFailure {
                    errorMessage = it.message
                }
        }
    }

    fun declineRequest(userId: Int) {
        viewModelScope.launch {
            repository
                .removeConnectionRequest(userId)
                .onSuccess {
                    incomingRequests.removeAll {
                        it.userId == userId
                    }

                    loadConnectionRequests()
                }
                .onFailure {
                    errorMessage = it.message
                }
        }
    }

    fun cancelInvite(userId: Int) {
        viewModelScope.launch {
            repository
                .removeConnectionRequest(userId)
                .onSuccess {
                    sentInvites.removeAll {
                        it.userId == userId
                    }

                    loadConnectionRequests()
                }
                .onFailure {
                    errorMessage = it.message
                }
        }
    }

    fun searchUsers(query: String) {
        if (query.isBlank()) {
            searchResults.clear()
            return
        }

        viewModelScope.launch {
            repository
                .searchUsers(query)
                .onSuccess { result ->
                    searchResults.clear()
                    searchResults.addAll(result)
                }
                .onFailure {
                    errorMessage = it.message
                }
        }
    }

    override suspend fun onMembershipChanged() {
        refreshClubs()
        loadStats()
    }

    private fun loadConnections() {
        viewModelScope.launch {
            repository
                .getMyConnections()
                .onSuccess { result ->
                    connections.clear()
                    connections.addAll(result)
                    connectionsLoaded = true
                }
                .onFailure {
                    errorMessage = it.message
                }
        }
    }

    private fun loadClubs() {
        viewModelScope.launch {
            repository
                .getMyClubs()
                .onSuccess { result ->
                    clubs.clear()
                    clubs.addAll(result)
                    clubsLoaded = true
                }
            if (allClubs.isEmpty()) {
                loadAllClubs()
            }
        }
    }

    private fun loadHonors() {
        viewModelScope.launch {
            repository
                .getProfileHonors()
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
        }
    }

    private fun loadInterests() {
        viewModelScope.launch {
            repository
                .getSelectedInterests()
                .onSuccess { result ->
                    interests.clear()
                    interests.addAll(result)
                    interestsLoaded = true
                }
                .onFailure {
                    errorMessage = it.message
                }
        }
    }

    private fun loadAllInterestsIfNeeded() {
        viewModelScope.launch {
            if (allInterests.isEmpty()) {
                loadAllInterests()
            }
        }
    }

    private fun loadStats() {
        viewModelScope.launch {
            repository
                .getMyStats()
                .onSuccess {
                    stats = it
                }
        }
    }

    private fun loadConnectionRequests() {
        viewModelScope.launch {
            repository
                .getConnectionRequests()
                .onSuccess { requests ->

                    incomingRequests.clear()
                    incomingRequests.addAll(
                        requests.filter {
                            it.type == RequestType.INCOMING
                        }
                    )

                    sentInvites.clear()
                    sentInvites.addAll(
                        requests.filter {
                            it.type == RequestType.OUTGOING
                        }
                    )
                }
                .onFailure {
                    errorMessage = it.message
                }
        }
    }

    private suspend fun refreshClubs() {
        repository
            .getMyClubs()
            .onSuccess { result ->
                clubs.clear()
                clubs.addAll(result)
            }
        if (allClubs.isNotEmpty()) {
            loadAllClubs()
        }
    }

    fun addInterest(interest: Interest) {
        if (interest in interests) return

        viewModelScope.launch {
            repository.addInterest(interest.interestId)
                .onSuccess {
                    interests.add(interest)
                    loadStats()
                }
        }
    }

    fun removeInterest(interest: Interest) {
        viewModelScope.launch {
            repository.removeInterest(interest.interestId)
                .onSuccess {
                    interests.remove(interest)
                    loadStats()
                }
        }
    }



    // ----------------------------------------------------
    // Honor collection reordering
    // ----------------------------------------------------

    fun moveBadgeUp(index: Int) {
        moveBadgeTo(index, index - 1)
    }

    fun moveBadgeDown(index: Int) {
        moveBadgeTo(index, index + 1)
    }

    fun moveBadgeTo(fromIndex: Int, toIndex: Int) {
        if (isSavingHonorOrder) return
        if (fromIndex !in badges.indices) return
        if (toIndex !in badges.indices) return
        if (fromIndex == toIndex) return

        val updated = badges.toMutableList()
        val movedHonor = updated.removeAt(fromIndex)
        updated.add(toIndex, movedHonor)

        badges.clear()
        badges.addAll(
            updated.mapIndexed { index, honor ->
                honor.copy(priority = index + 1)
            }
        )
    }

    fun moveMedalUp(index: Int) {
        moveMedalTo(index, index - 1)
    }

    fun moveMedalDown(index: Int) {
        moveMedalTo(index, index + 1)
    }

    fun moveMedalTo(fromIndex: Int, toIndex: Int) {
        if (isSavingHonorOrder) return
        if (fromIndex !in medals.indices) return
        if (toIndex !in medals.indices) return
        if (fromIndex == toIndex) return

        val updated = medals.toMutableList()
        val movedHonor = updated.removeAt(fromIndex)
        updated.add(toIndex, movedHonor)

        medals.clear()
        medals.addAll(
            updated.mapIndexed { index, honor ->
                honor.copy(priority = index + 1)
            }
        )
    }

    // Called only when the user presses Done.
    fun saveHonorPriorities() {
        if (isSavingHonorOrder) return

        viewModelScope.launch {
            isSavingHonorOrder = true

            try {
                // Save badges in their final displayed order.
                val badgeResult = saveHonorOrder(badges.toList())

                if (badgeResult.isFailure) {
                    errorMessage = badgeResult.exceptionOrNull()?.message
                        ?: "Couldn't save badge order."

                    refreshHonorsAfterReorderFailure()
                    return@launch
                }

                // Save medals in their final displayed order.
                val medalResult = saveHonorOrder(medals.toList())

                if (medalResult.isFailure) {
                    errorMessage = medalResult.exceptionOrNull()?.message
                        ?: "Couldn't save medal order."

                    refreshHonorsAfterReorderFailure()
                    return@launch
                }

                // Reload the server's final priorities.
                repository.getProfileHonors()
                    .onSuccess { honors ->
                        honorRank = honors.honorRank

                        badges.clear()
                        badges.addAll(honors.badges)

                        medals.clear()
                        medals.addAll(honors.medals)

                        closeManagePanel()
                    }
                    .onFailure {
                        errorMessage =
                            "Order saved, but couldn't refresh honors. Reopen the panel to verify."
                    }

            } finally {
                isSavingHonorOrder = false
            }
        }
    }

    private suspend fun saveHonorOrder(
        items: List<ProfileHonor>
    ): Result<Unit> {
        items.forEachIndexed { index, honor ->

            val result = repository.updateHonorPriority(
                honorId = honor.honorId,
                priority = index + 1
            )

            if (result.isFailure) {
                return result
            }
        }

        return Result.success(Unit)
    }

    private suspend fun refreshHonorsAfterReorderFailure() {
        repository.getProfileHonors()
            .onSuccess { honors ->
                honorRank = honors.honorRank

                badges.clear()
                badges.addAll(honors.badges)

                medals.clear()
                medals.addAll(honors.medals)
            }
    }
}

private fun <T> SnapshotStateList<T>.replaceAll(items: List<T>) {
    clear()
    addAll(items)
}

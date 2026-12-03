package com.example.campusconnect.feature.profile.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.campusconnect.core.ui.LegacyRefreshOverlay
import androidx.lifecycle.viewmodel.compose.viewModel

import com.example.campusconnect.core.utils.Image.ImagePickerSheet
import com.example.campusconnect.core.utils.Image.ImageSource
import com.example.campusconnect.core.utils.Image.rememberImagePicker
import com.example.campusconnect.feature.profile.model.ConnectionStatus
import com.example.campusconnect.feature.profile.model.Club as ProfileClub
import com.example.campusconnect.feature.profile.model.ProfileMode
import com.example.campusconnect.feature.profile.model.StatPanel
import com.example.campusconnect.feature.profile.ui.components.*
import com.example.campusconnect.feature.profile.ui.panels.clubs.ClubsPanel
import com.example.campusconnect.feature.profile.ui.panels.connections.ConnectionsPanel
import com.example.campusconnect.feature.profile.ui.panels.connections.ManageConnectionsPanel
import com.example.campusconnect.feature.profile.ui.panels.honor.HonorPanel
import com.example.campusconnect.feature.profile.ui.panels.honor.ManageCollectionPanel
import com.example.campusconnect.feature.profile.ui.panels.interests.InterestsPanel
import com.example.campusconnect.feature.profile.ui.panels.interests.ManageInterestsPanel
import com.example.campusconnect.feature.profile.viewmodel.MyProfileViewModel
import com.example.clubs.ui.ClubDetailRoute

//-------------------------------
// My Profile Screen
//-------------------------------

@Composable
@OptIn(ExperimentalMaterialApi::class)
fun MyProfileScreen(
    onBack: () -> Unit = {},
    onSettings: () -> Unit = {},
    onNavigateToProfile: (Int) -> Unit = {},
    onNavigateToPosts: (Int) -> Unit = {},
    initialEditMode: Boolean = false,
    vm: MyProfileViewModel = viewModel()
) {

    //-------------------------------
    // Local State
    //-------------------------------

    var showImagePicker by remember {
        mutableStateOf(false)
    }
    var selectedClub by remember { mutableStateOf<ProfileClub?>(null) }
    var selectedManagementClub by remember { mutableStateOf<ProfileClub?>(null) }

    val snackbarHostState = remember {
        SnackbarHostState()
    }
    val refreshScope = rememberCoroutineScope()
    var isPullRefreshing by remember { mutableStateOf(false) }
    val startProfileRefresh: () -> Unit = {
        if (!isPullRefreshing) {
            isPullRefreshing = true
            refreshScope.launch {
                try { vm.refreshProfileData() } finally { isPullRefreshing = false }
            }
        }
    }

    LaunchedEffect(initialEditMode) {
        if (initialEditMode && !vm.isEditMode) {
            vm.startEditing()
        }
    }

    val currentProfile =
        if (vm.isEditMode) {
            vm.editableProfile
        } else {
            vm.profile
        }

    //-------------------------------
    // Back Handling
    //-------------------------------

    BackHandler(
        enabled =
            selectedClub != null ||
                    selectedManagementClub != null ||
                    showImagePicker ||
                    vm.isEditMode ||
                    vm.activeManagePanel != null ||
                    vm.activePanel != null
    ) {
        when {
            selectedManagementClub != null -> selectedManagementClub = null

            selectedClub != null -> selectedClub = null

            showImagePicker -> {
                showImagePicker = false
            }

            vm.isEditMode -> {
                vm.cancelEditing()
            }

            vm.activeManagePanel != null -> {
                vm.closeManagePanel()
            }

            vm.activePanel != null -> {
                vm.togglePanel(vm.activePanel!!)
            }
        }
    }

    selectedManagementClub?.let { club ->
        ClubManagementRoute(club = club, vm = vm, onBack = { selectedManagementClub = null })
        return
    }

    selectedClub?.let { club ->
        ClubDetailRoute(
            club = club,
            vm = vm,
            onBack = { selectedClub = null },
            onMemberClick = onNavigateToProfile,
            onManageClub = { selectedManagementClub = it }
        )
        return
    }

    //-------------------------------
    // Image Picker
    //-------------------------------

    val pickImage = rememberImagePicker { uri ->
        vm.updateAvatar(uri)
    }

    if (showImagePicker) {
        ImagePickerSheet(
            onDismiss = {
                showImagePicker = false
            },
            onCameraClick = {
                showImagePicker = false
                pickImage(ImageSource.CAMERA)
            },
            onGalleryClick = {
                showImagePicker = false
                pickImage(ImageSource.GALLERY)
            }
        )
    }

    //-------------------------------
    // Scaffold
    //-------------------------------

    Scaffold(
        containerColor = PageBg,
        snackbarHost = {
            SnackbarHost(snackbarHostState)
        },
        bottomBar = {

            when {
                vm.isEditMode -> {
                    ProfileBottomBar(
                        buttons = listOf(
                            BottomBarButton(
                                text = "Cancel",
                                icon = Icons.Outlined.Close,
                                onClick = vm::cancelEditing
                            ),
                        ) + if (vm.hasLoadedProfile) listOf(BottomBarButton(
                                text = "Save Changes",
                                icon = Icons.Outlined.Check,
                                onClick = vm::saveProfileChanges
                            )) else emptyList()
                    )
                }

                vm.activeManagePanel != null -> {
                    ProfileBottomBar(
                        buttons = listOf(
                            BottomBarButton(
                                text = "Done",
                                icon = Icons.Outlined.Check,
                                onClick = vm::saveHonorPriorities
                            )
                        )
                    )
                }

                vm.activePanel == null -> {
                    ProfileBottomBar(
                        buttons = listOf(
                            BottomBarButton(
                                text = "Edit Profile",
                                icon = Icons.Outlined.Edit,
                                onClick = vm::startEditing
                            )
                        )
                    )
                }

                vm.activePanel == StatPanel.CONNECTIONS -> {
                    ProfileBottomBar(
                        buttons = listOf(
                            BottomBarButton(
                                text = "Requests",
                                icon = Icons.Outlined.PersonAdd,
                                onClick = {
                                    vm.openManagePanel(
                                        StatPanel.CONNECTIONS
                                    )
                                }
                            )
                        )
                    )
                }

                vm.activePanel == StatPanel.HONOR -> {
                    ProfileBottomBar(
                        buttons = listOf(
                            BottomBarButton(
                                text = "Manage Collection",
                                icon = Icons.Outlined.WorkspacePremium,
                                onClick = {
                                    vm.openManagePanel(
                                        StatPanel.HONOR
                                    )
                                }
                            )
                        )
                    )
                }
            }
        }
    ) { innerPadding ->

        val pullRefreshState = rememberPullRefreshState(isPullRefreshing, startProfileRefresh)
        Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().pullRefresh(pullRefreshState)) {

        //-------------------------------
        // Main Layout
        //-------------------------------

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {

            //-------------------------------
            // Profile Header
            //-------------------------------

            if (vm.isProfileLoading && !vm.hasLoadedProfile) {
                ProfileSkeleton(showHeader = true, showBody = false)
            } else if (vm.hasLoadedProfile) ProfileHeader(
                modifier = Modifier.profileHeaderPullGesture(
                    enabled = !isPullRefreshing,
                    onPull = startProfileRefresh
                ),
                entityId = currentProfile.userId,
                avatarUrl = currentProfile.avatarUrl,
                avatarUri = vm.selectedAvatarUri,
                displayName = currentProfile.fullName,
                username = currentProfile.username,
                bio = currentProfile.bio,

                headerBadges = currentProfile.headerBadges,
                headerMedals = currentProfile.headerMedals,

                isEditMode = vm.isEditMode,

                onEditAvatar = {
                    showImagePicker = true
                },

                onBioChange = { newBio ->
                    vm.updateEditableProfile(
                        currentProfile.copy(
                            bio = newBio
                        )
                    )
                },

                startAction = {
                    HeaderActionButton(
                        icon = Icons.Outlined.Description,
                        contentDescription = "Posts",
                        onClick = { onNavigateToPosts(currentProfile.userId) },
                        enabled = currentProfile.userId > 0
                    )
                },

                onBack = onBack,
                onSettings = onSettings
            )

            Spacer(
                modifier = Modifier.height(9.dp)
            )

            //-------------------------------
            // Profile Stats
            //-------------------------------

            val profileInteractionLocked =
                vm.isEditMode || vm.activeManagePanel != null

            if (vm.isStatsLoading && !vm.hasLoadedStats) {
                ProfileStatsSkeleton()
            } else if (vm.hasLoadedStats) StatsRow(
                connectionCount = vm.stats.connectionCount,
                honorCount = vm.stats.honorCount,
                clubCount = vm.stats.clubCount,
                interestCount = vm.stats.interestCount,
                activePanel = vm.activePanel,
                enabled = !profileInteractionLocked,
                onStatClick = vm::togglePanel
            ) else ProfileLoadError(vm.statsLoadError, vm::retryStatsLoad)

            //-------------------------------
            // Profile Content / Panels
            //-------------------------------

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {

                AnimatedContent(
                    modifier = Modifier.fillMaxSize(),
                    targetState = Pair(
                        vm.activePanel,
                        vm.activeManagePanel
                    ),
                    transitionSpec = {
                        (
                                fadeIn() +
                                        slideInVertically { it / 10 }
                                ).togetherWith(
                                fadeOut() +
                                        slideOutVertically { -it / 10 }
                            )
                    },
                    label = "my_profile_panel"
                ) { (panel, managePanel) ->

                    when {

                        //-------------------------------
                        // Manage Connections
                        //-------------------------------

                        managePanel == StatPanel.CONNECTIONS -> {
                            ManageConnectionsPanel(
                                incomingRequests = vm.incomingRequests,
                                sentInvites = vm.sentInvites,
                                onAccept = vm::acceptRequest,
                                onDecline = vm::declineRequest,
                                onCancelInvite = vm::cancelInvite,
                                onUserClick = onNavigateToProfile
                            )
                        }

                        //-------------------------------
                        // Manage Honors
                        //-------------------------------

                        managePanel == StatPanel.HONOR -> {
                            ManageCollectionPanel(
                                badges = vm.badges,
                                medals = vm.medals,
                                onBadgeMoveUp = vm::moveBadgeUp,
                                onBadgeMoveDown = vm::moveBadgeDown,
                                onMedalMoveUp = vm::moveMedalUp,
                                onMedalMoveDown = vm::moveMedalDown,
                                onBadgeMoveTo = vm::moveBadgeTo,
                                onMedalMoveTo = vm::moveMedalTo
                            )
                        }

                        //-------------------------------
                        // Manage Interests
                        //-------------------------------

                        managePanel == StatPanel.INTERESTS -> {
                            ManageInterestsPanel(
                                interests = vm.interests,
                                allInterests = vm.allInterests,
                                onAddInterest = vm::addInterest
                            )
                        }

                        //-------------------------------
                        // Connections
                        //-------------------------------

                        panel == StatPanel.CONNECTIONS -> {
                            ConnectionsPanel(
                                connections = vm.connections,
                                searchResults = vm.searchResults,
                                mode = ProfileMode.OWN,
                                onSearch = vm::searchUsers,

                                onStatusChange = { userId, status ->
                                    if (status == ConnectionStatus.PENDING) {
                                        vm.sendConnectionRequest(userId)
                                    }
                                },

                                onRemoveConnection = vm::removeConnection,

                                onConnectionClick = onNavigateToProfile,

                                onCancelConnectionRequest =
                                    vm::cancelConnectionRequest
                            )
                        }

                        //-------------------------------
                        // Honors
                        //-------------------------------

                        panel == StatPanel.HONOR -> {
                            HonorPanel(
                                honorRank = vm.honorRank,
                                badges = vm.badges,
                                medals = vm.medals,
                                mode = ProfileMode.OWN
                            )
                        }

                        //-------------------------------
                        // Clubs
                        //-------------------------------

                        panel == StatPanel.CLUBS -> {
                            ClubsPanel(
                                clubs = vm.clubs,
                                mode = ProfileMode.OWN,
                                allClubs = vm.allClubs,
                                onJoinClub = vm::joinClub,
                                onLeaveClub = vm::leaveClub,
                                onManageClub = { selectedManagementClub = it },
                                onClubClick = { selectedClub = it }
                            )
                        }

                        //-------------------------------
                        // Interests
                        //-------------------------------

                        panel == StatPanel.INTERESTS -> {
                            InterestsPanel(
                                interests = vm.interests,
                                mode = ProfileMode.OWN,
                                onRemove = vm::removeInterest,
                                onAddClick = {
                                    vm.openManagePanel(
                                        StatPanel.INTERESTS
                                    )
                                }
                            )
                        }

                        //-------------------------------
                        // Main Profile
                        //-------------------------------

                        else -> {
                            if (vm.isProfileLoading && !vm.hasLoadedProfile) {
                                ProfileSkeleton(showHeader = false)
                            } else if (!vm.hasLoadedProfile) {
                                ProfileLoadError(vm.profileLoadError, vm::retryProfileLoad)
                            } else {
                                ProfileContent(
                                    profile = currentProfile,
                                    mode = ProfileMode.OWN,
                                    isEditMode = vm.isEditMode,
                                    onValueChange = vm::updateEditableProfile,
                                    hostels = vm.hostels,
                                    hostelsLoading = vm.hostelsLoading,
                                    hostelsError = vm.hostelsError,
                                    onRetryHostels = vm::loadHostelOptions
                                )
                            }
                        }
                    }
                }
            }
        }
        }
        LegacyRefreshOverlay(visible = isPullRefreshing)
    }
}
}

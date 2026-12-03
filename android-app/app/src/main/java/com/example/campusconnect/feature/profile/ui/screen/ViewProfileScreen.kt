package com.example.campusconnect.feature.profile.ui.screen

import android.app.Application
import androidx.compose.material.icons.outlined.Description
import androidx.compose.animation.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import com.example.campusconnect.core.ui.LegacyRefreshOverlay

import com.example.campusconnect.feature.profile.model.ConnectionStatus
import com.example.campusconnect.feature.profile.model.Club as ProfileClub
import com.example.campusconnect.feature.profile.model.ProfileMode
import com.example.campusconnect.feature.profile.model.StatPanel
import com.example.campusconnect.feature.profile.ui.components.*
import com.example.campusconnect.feature.profile.ui.panels.clubs.ClubsPanel
import com.example.campusconnect.feature.profile.ui.panels.connections.ConnectionsPanel
import com.example.campusconnect.feature.profile.ui.panels.honor.HonorPanel
import com.example.campusconnect.feature.profile.ui.panels.interests.InterestsPanel
import com.example.campusconnect.feature.profile.viewmodel.ViewProfileViewModel
import com.example.clubs.ui.ClubDetailRoute

//-------------------------------
// View Profile Screen
//-------------------------------

@Composable
@OptIn(ExperimentalMaterialApi::class)
fun ViewProfileScreen(
    userId: Int,
    onBack: () -> Unit,
    onNavigateToProfile: (Int) -> Unit = {},
    onNavigateToPosts: (Int) -> Unit = {}
) {
    var selectedClub by remember { mutableStateOf<ProfileClub?>(null) }
    var selectedManagementClub by remember { mutableStateOf<ProfileClub?>(null) }
    var confirmRemoveConnection by remember { mutableStateOf(false) }
    val refreshScope = rememberCoroutineScope()
    var isPullRefreshing by remember { mutableStateOf(false) }
    BackHandler(enabled = selectedManagementClub != null || selectedClub != null) {
        if (selectedManagementClub != null) selectedManagementClub = null else selectedClub = null
    }

    //-------------------------------
    // ViewModel
    //-------------------------------

    val application =
        LocalContext.current.applicationContext as Application

    val vm: ViewProfileViewModel = viewModel(
        factory = ViewProfileViewModel.factory(
            application = application,
            userId = userId
        )
    )

    val startProfileRefresh: () -> Unit = {
        if (!isPullRefreshing) {
            isPullRefreshing = true
            refreshScope.launch {
                try { vm.refreshProfileData() } finally { isPullRefreshing = false }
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
    // Scaffold
    //-------------------------------

    Scaffold(
        containerColor = PageBg
    ) { innerPadding ->

        val pullRefreshState = rememberPullRefreshState(isPullRefreshing, startProfileRefresh)
        Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().pullRefresh(pullRefreshState)) {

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
                entityId = vm.profile.userId,
                avatarUrl = vm.profile.avatarUrl,
                displayName = vm.profile.fullName,
                username = vm.profile.username,
                bio = vm.profile.bio,

                headerBadges = vm.profile.headerBadges,
                headerMedals = vm.profile.headerMedals,

                onBack = onBack,

                startAction = {
                    HeaderActionButton(
                        icon = Icons.Outlined.Description,
                        contentDescription = "Posts",
                        onClick = { onNavigateToPosts(userId) }
                    )
                },

                headerAction = {
                    when (vm.profile.relationshipStatus) {
                        ConnectionStatus.NOT_CONNECTED -> HeaderActionButton(
                            icon = Icons.Default.PersonAdd,
                            contentDescription = "Connect",
                            onClick = { vm.sendConnectionRequest() }
                        )

                        ConnectionStatus.PENDING -> HeaderActionButton(
                            icon = Icons.Default.Schedule,
                            contentDescription = "Pending",
                            onClick = {},
                            enabled = false
                        )

                        ConnectionStatus.CONNECTED -> HeaderActionButton(
                            icon = Icons.Default.PersonRemove,
                            contentDescription = "Remove connection",
                            onClick = { confirmRemoveConnection = true }
                        )

                        null -> Unit
                    }
                }
            )

            Spacer(
                modifier = Modifier.height(9.dp)
            )

            //-------------------------------
            // Profile Stats
            //-------------------------------

            if (vm.isStatsLoading && !vm.hasLoadedStats) {
                ProfileStatsSkeleton()
            } else if (vm.hasLoadedStats) StatsRow(
                connectionCount = vm.stats.connectionCount,
                honorCount = vm.stats.honorCount,
                clubCount = vm.stats.clubCount,
                interestCount = vm.stats.interestCount,
                activePanel = vm.activePanel,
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
                    targetState = vm.activePanel,
                    transitionSpec = {
                        (
                                fadeIn() +
                                        slideInVertically { it / 10 }
                                ).togetherWith(
                                fadeOut() +
                                        slideOutVertically { -it / 10 }
                            )
                    },
                    label = "view_profile_panel"
                ) { panel ->

                    when (panel) {

                        //-------------------------------
                        // Connections
                        //-------------------------------

                        StatPanel.CONNECTIONS -> {
                            ConnectionsPanel(
                                connections = vm.connections,
                                searchResults = emptyList(),
                                mode = ProfileMode.VIEW,
                                onSearch = {},
                                onStatusChange = { _, _ -> },
                                onRemoveConnection = {},
                                onConnectionClick = onNavigateToProfile,
                                onCancelConnectionRequest = {}
                            )
                        }

                        //-------------------------------
                        // Honors
                        //-------------------------------

                        StatPanel.HONOR -> {
                            HonorPanel(
                                honorRank = vm.honorRank,
                                badges = vm.badges,
                                medals = vm.medals,
                                mode = ProfileMode.VIEW
                            )
                        }

                        //-------------------------------
                        // Clubs
                        //-------------------------------

                        StatPanel.CLUBS -> {
                            ClubsPanel(
                                clubs = vm.clubs,
                                mode = ProfileMode.VIEW,
                                onClubClick = { selectedClub = it }
                            )
                        }

                        //-------------------------------
                        // Interests
                        //-------------------------------

                        StatPanel.INTERESTS -> {
                            InterestsPanel(
                                interests = vm.interests,
                                mode = ProfileMode.VIEW,
                                onRemove = {}
                            )
                        }

                        //-------------------------------
                        // Main Profile
                        //-------------------------------

                        null -> {
                            if (vm.isProfileLoading && !vm.hasLoadedProfile) {
                                ProfileSkeleton(showHeader = false)
                            } else if (!vm.hasLoadedProfile) {
                                ProfileLoadError(vm.profileLoadError, vm::retryProfileLoad)
                            } else {
                                ProfileContent(
                                    profile = vm.profile,
                                    mode = ProfileMode.VIEW,
                                    isEditMode = false,
                                    hostels = vm.hostels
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

    if (confirmRemoveConnection) {
        ProfileConfirmationDialog(
            title = "Remove connection?",
            message = "Remove this person from your connections?",
            confirmLabel = "Remove",
            onConfirm = { confirmRemoveConnection = false; vm.removeConnection() },
            onDismiss = { confirmRemoveConnection = false }
        )
    }
}
}

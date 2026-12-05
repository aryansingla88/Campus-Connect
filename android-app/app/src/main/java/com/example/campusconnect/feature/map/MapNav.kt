package com.example.campusconnect.feature.map

import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.campusconnect.feature.events.EVENTS_POSTER_VIEW
import com.example.campusconnect.feature.events.EVENTS_POSTER_VIEWER_PREVIEW_KEY
import com.example.campusconnect.feature.posts.navigation.EVENTS_FEED_ROUTE
import com.example.campusconnect.feature.posts.navigation.POSTS_FEED_ROUTE
import com.example.campusconnect.feature.profile.ProfileRoutes
import com.example.campusconnect.feature.profile.navigateToUserProfile
import com.example.campusconnect.feature.map.ui.MapScreen

fun NavGraphBuilder.mapNav(
    navController: NavController
) {
    composable("map") { mapEntry ->
        val currentEntry by navController.currentBackStackEntryAsState()
        val registrationClosed by mapEntry.savedStateHandle
            .getStateFlow(REGISTRATION_CLOSED_RESULT_KEY, false)
            .collectAsState()

        MapScreen(
            showRegistrationClosed = registrationClosed,
            onDismissRegistrationClosed = {
                mapEntry.savedStateHandle[REGISTRATION_CLOSED_RESULT_KEY] = false
            },
            isFeatureActive = currentEntry?.id == mapEntry.id,

            // -------------------------------
            // Top-left profile
            // -------------------------------
            onProfileClick = {
                navController.navigate(
                    ProfileRoutes.MY_PROFILE
                )
            },
            onUserProfileClick = { userId ->
                navController.navigateToUserProfile(userId)
            },

            // -------------------------------
            // Top-right settings
            // -------------------------------
            onSettingsClick = {
                navController.navigate(
                    "settings_graph"
                )
            },

            // -------------------------------
            // Home → General Posts
            // -------------------------------
            onHomePostsClick = {
                navController.navigate(
                    POSTS_FEED_ROUTE
                )
            },

            // -------------------------------
            // Events → Event Posts
            // -------------------------------
            onEventPostsClick = {
                navController.navigate(
                    EVENTS_FEED_ROUTE
                )
            },

            // -------------------------------
            // Events mode → Events feature
            // -------------------------------
            onEventFeatureClick = {
                navController.navigate(
                    "events_root"
                )
            },

            // -------------------------------
            // Poster → Events View Mode
            // -------------------------------
            onPosterClick = {
                mapEntry.savedStateHandle[EVENTS_POSTER_VIEWER_PREVIEW_KEY] = true
                navController.navigate(
                    EVENTS_POSTER_VIEW
                )
            },
            onInAppRegistrationClick = { eventId ->
                navController.navigate("user_registration/$eventId")
            },
            onRegisteredTeamPortalClick = { eventId ->
                navController.navigate("registered_team_portal/$eventId")
            },
            onCheckRegistrationClick = { eventId ->
                navController.navigate("registered_team_portal/$eventId")
            },
            onOpenEventDiscussionPost = { postId ->
                navController.navigate("post_detail/$postId/EVENTS")
            },
        )
    }
}

internal const val REGISTRATION_CLOSED_RESULT_KEY = "participant_registration_closed"

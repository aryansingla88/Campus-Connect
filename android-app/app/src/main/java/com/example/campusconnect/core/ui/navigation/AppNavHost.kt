package com.example.campusconnect.core.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.campusconnect.feature.auth.session.AuthSessionManager
import com.example.campusconnect.feature.auth.authNav
import com.example.campusconnect.feature.events.eventNav
import com.example.campusconnect.feature.registrations.RegistrationNav
import com.example.campusconnect.feature.map.mapNav
import com.example.campusconnect.feature.posts.navigation.POSTS_FEED_ROUTE
import com.example.campusconnect.feature.posts.navigation.postNav
import com.example.campusconnect.feature.profile.ProfileNav
import com.example.campusconnect.feature.profile.ProfileRoutes
import com.example.campusconnect.feature.settings.SettingsNav
import com.example.campusconnect.feature.splash.navigation.SPLASH_ROUTE
import com.example.campusconnect.feature.splash.navigation.splashNav
import com.example.campusconnect.feature.test.TestScreen2
import com.example.campusconnect.feature.common.ui.NetworkErrorScreen
import com.example.campusconnect.core.network.GlobalNetworkErrorManager
import com.example.campusconnect.feature.map.ui.components.controls.CloudTransitionOverlay
import com.example.campusconnect.feature.map.ui.components.controls.LocalCloudTransitionState
import com.example.campusconnect.feature.map.ui.components.controls.rememberCloudTransitionState

@Composable
fun AppNavHost() {

    val navController = rememberNavController()
    val cloudTransitionState = rememberCloudTransitionState()
    val showGlobalNetworkError by GlobalNetworkErrorManager.isVisible.collectAsState()
    val isNetworkRetrying by GlobalNetworkErrorManager.isRetrying.collectAsState()

    CompositionLocalProvider(LocalCloudTransitionState provides cloudTransitionState) {
        Box(Modifier.fillMaxSize()) {
            NavHost(
                modifier = Modifier.fillMaxSize(),
                navController = navController,
                startDestination = SPLASH_ROUTE
            ) {
        // Developer-only entry remains available; network failures use a dedicated recovery screen.
        composable("test2") { TestScreenRoute(navController, "test2") }
        composable("offline_fallback/{retryRoute}") { entry ->
            val retryRoute = entry.arguments?.getString("retryRoute") ?: "splash"
            NetworkErrorScreen(
                onRetry = {
                    navController.navigate(retryRoute) {
                        popUpTo("offline_fallback/{retryRoute}") { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        // ---------------------------------------------------------
        // FEATURE NAV GRAPHS
        // ---------------------------------------------------------

        splashNav(navController)

        authNav(navController)

        postNav(navController)

        eventNav(
            navController = navController,
            onRegistrationSetup = { event ->
                navController.currentBackStackEntry?.savedStateHandle?.apply {
                    set("registration_event_name", event.title)
                    set("registration_event_published", event.isPublished)
                }
                navController.navigate("registration_setup/${event.id}")
            },
            onParticipantRegistration = { eventId -> navController.navigate("user_registration/$eventId") },
        )

        mapNav(navController)

        ProfileNav(navController)

        RegistrationNav(navController)

        SettingsNav(navController)
            }
            CloudTransitionOverlay(cloudTransitionState)

            // App-wide blocking recovery UI. The NavHost remains mounted underneath,
            // preserving the current destination and its in-memory UI state.
            AnimatedVisibility(
                visible = showGlobalNetworkError,
                enter = fadeIn(animationSpec = tween(durationMillis = 280)),
                exit = fadeOut(animationSpec = tween(durationMillis = 220))
            ) {
                NetworkErrorScreen(
                    modifier = Modifier.fillMaxSize(),
                    onRetry = { GlobalNetworkErrorManager.retryConnection() },
                    blockSystemBack = true,
                    isRetrying = isNetworkRetrying
                )
            }
        }
    }
}

@Composable
private fun TestScreenRoute(navController: NavController, route: String) {
    TestScreen2(
        onPosts = { navController.navigate(POSTS_FEED_ROUTE) },
        onEvents = { navController.navigate("events_root") },
        onMap = { navController.navigate("map") },
        onProfile = { navController.navigate(ProfileRoutes.MY_PROFILE) },
        onSettings = { navController.navigate("settings_graph") },
        onLogout = {
            AuthSessionManager.logoutCurrentDevice()
            navController.navigate("login") {
                popUpTo(route) { inclusive = true }
            }
        },
        onContinue = { navController.navigate("map") }
    )
}

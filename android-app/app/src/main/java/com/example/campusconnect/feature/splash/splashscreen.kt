package com.example.campusconnect.feature.splash

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campusconnect.core.network.GlobalNetworkErrorManager

/**
 * Existing splash entry point. Keeps the current session-routing callbacks,
 * while delegating presentation and animation to CampusConnectSplashScreen.
 */
@Composable
fun SplashScreen(
    onNavigateToHome: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onNavigateToOfflineFallback: () -> Unit,
    viewModel: SplashViewModel = viewModel()
) {
    val destination by viewModel.destination.collectAsState()
    val globalNetworkErrorVisible by GlobalNetworkErrorManager.isVisible.collectAsState()

    // Begin auth/session validation immediately; do not wait for the animation.
    LaunchedEffect(Unit) {
        viewModel.startSplash()
    }

    // If startup previously stopped at OfflineFallback, retry the splash/session
    // check after the app-wide connectivity recovery screen confirms the backend.
    LaunchedEffect(globalNetworkErrorVisible, destination) {
        if (!globalNetworkErrorVisible && destination == SplashDestination.OfflineFallback) {
            viewModel.startSplash()
        }
    }

    CampusConnectSplashScreen(
        appReady = destination != null,
        onFinished = {
            when (destination) {
                SplashDestination.Home -> onNavigateToHome()
                SplashDestination.Login -> onNavigateToLogin()
                SplashDestination.OfflineFallback -> onNavigateToOfflineFallback()
                null -> Unit
            }
        }
    )
}

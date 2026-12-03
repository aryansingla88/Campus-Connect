package com.example.campusconnect.feature.auth.session

import com.example.campusconnect.core.network.RetrofitClient
import com.example.campusconnect.core.session.SessionManager
import com.example.campusconnect.feature.auth.data.remote.request.RefreshTokenRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles local logout immediately and best-effort server-side refresh-session
 * revocation on an application-owned IO scope that survives navigation.
 */
object AuthSessionManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun logoutCurrentDevice() {
        val refreshToken = SessionManager.getRefreshToken()
        SessionManager.clearSession()

        if (!refreshToken.isNullOrBlank()) {
            scope.launch {
                runCatching {
                    // This API uses a client without an access-token authenticator.
                    RetrofitClient.refreshAuthApi.logout(RefreshTokenRequest(refreshToken))
                }
            }
        }
    }
}

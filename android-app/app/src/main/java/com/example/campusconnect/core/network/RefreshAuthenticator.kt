package com.example.campusconnect.core.network

import com.example.campusconnect.core.session.AppRole
import com.example.campusconnect.core.session.SessionManager
import com.example.campusconnect.feature.auth.data.remote.request.RefreshTokenRequest
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.io.IOException

/**
 * Refreshes an expired access JWT once and retries the original request.
 * Refresh calls use a separate Retrofit client without this authenticator,
 * preventing recursive refresh attempts.
 */
class RefreshAuthenticator : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.request.header(ApiConfig.HEADER_AUTH).isNullOrBlank()) return null
        if (responseCount(response) >= 2) return null

        val failedAccessToken = response.request.header(ApiConfig.HEADER_AUTH)
            ?.removePrefix("Bearer ")
            ?: return null

        synchronized(refreshLock) {
            val currentAccessToken = SessionManager.getToken()
            // Another request already refreshed the session while this request waited.
            if (!currentAccessToken.isNullOrBlank() && currentAccessToken != failedAccessToken) {
                return response.request.newBuilder()
                    .header(ApiConfig.HEADER_AUTH, "Bearer $currentAccessToken")
                    .build()
            }

            val refreshToken = SessionManager.getRefreshToken()
            if (refreshToken.isNullOrBlank()) {
                SessionManager.clearSession()
                return null
            }

            val refreshResponse = try {
                runBlocking {
                    RetrofitClient.refreshAuthApi.refresh(
                        RefreshTokenRequest(refreshToken)
                    )
                }
            } catch (exception: Exception) {
                // A network/server failure is transient. Preserve credentials so the
                // app can show its offline state and retry later.
                throw IOException("Unable to refresh the Campus Connect session.", exception)
            }

            if (refreshResponse.code() == 401 || refreshResponse.code() == 400) {
                SessionManager.clearSession()
                return null
            }

            if (!refreshResponse.isSuccessful) {
                throw IOException("Session refresh failed with HTTP ${refreshResponse.code()}.")
            }

            val auth = refreshResponse.body()?.data
            val role = AppRole.parse(auth?.role)
            val newRefreshToken = auth?.refreshToken

            if (auth == null || auth.token.isBlank() ||
                newRefreshToken.isNullOrBlank() || role == null
            ) {
                SessionManager.clearSession()
                return null
            }

            SessionManager.saveSession(auth.token, newRefreshToken, role)

            return response.request.newBuilder()
                .header(ApiConfig.HEADER_AUTH, "Bearer ${auth.token}")
                .build()
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    private companion object {
        val refreshLock = Any()
    }
}

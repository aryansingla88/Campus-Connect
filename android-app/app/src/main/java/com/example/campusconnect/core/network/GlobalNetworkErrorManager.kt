package com.example.campusconnect.core.network

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * App-wide state for backend connectivity failures.
 * Any Retrofit request can raise the blocking recovery screen; any later HTTP
 * response proves that the backend is reachable and clears it again.
 */
object GlobalNetworkErrorManager {
    private val _isVisible = MutableStateFlow(false)
    val isVisible: StateFlow<Boolean> = _isVisible.asStateFlow()

    private val _isRetrying = MutableStateFlow(false)
    val isRetrying: StateFlow<Boolean> = _isRetrying.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val probeClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .build()

    fun show() {
        _isVisible.value = true
    }

    fun onBackendReachable() {
        _isVisible.value = false
    }

    /** Runs a lightweight request to the configured API base URL. Any HTTP
     * response (including 401/404/405) confirms that the server is reachable.
     */
    @Synchronized
    fun retryConnection() {
        // Ignore rapid/repeated taps while the current connectivity probe is running.
        if (_isRetrying.value) return

        // Update synchronously so the button responds on the very first tap.
        _isRetrying.value = true
        scope.launch {
            try {
                val request = Request.Builder()
                    .url(ApiConfig.BASE_URL)
                    .head()
                    .build()

                probeClient.newCall(request).execute().use { response ->
                    // Any HTTP response proves that the backend host is reachable.
                    if (response.isSuccessful || response.code in 300..599) {
                        onBackendReachable()
                    } else {
                        show()
                    }
                }
            } catch (_: IOException) {
                show()
            } finally {
                _isRetrying.value = false
            }
        }
    }
}

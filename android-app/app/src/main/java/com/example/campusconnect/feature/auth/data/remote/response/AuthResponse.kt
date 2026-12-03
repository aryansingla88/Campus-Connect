package com.example.campusconnect.feature.auth.data.remote.response

data class AuthResponse(
    /** Short-lived access JWT. Kept as "token" to match the existing backend contract. */
    val token: String,
    val tokenType: String = "Bearer",
    val role: String,
    val refreshToken: String? = null,
    val expiresInSeconds: Long? = null
)

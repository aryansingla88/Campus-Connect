package com.example.campusconnect.feature.settings.data

import com.example.campusconnect.core.network.RetrofitClient
import com.example.campusconnect.feature.profile.data.remote.ProfileApi
import com.example.campusconnect.feature.profile.data.remote.response.ProfileVisibilityPreferencesResponse
import com.example.campusconnect.core.visibility.VisibilityApiConfiguration
import com.example.campusconnect.core.visibility.VisibilityScope

class ProfileVisibilityRepository(
    private val api: ProfileApi = RetrofitClient.profileApi
) {
    suspend fun get(): Result<ProfileVisibilityPreferencesResponse> = runCatching {
        val response = api.getUserPreferences()
        require(response.isSuccessful) { "Couldn't load profile visibility settings" }
        response.body()?.data ?: error("Profile visibility settings are empty")
    }

    suspend fun update(
        request: UpdateProfileVisibilityPreferencesRequest
    ): Result<ProfileVisibilityPreferencesResponse> = runCatching {
        val response = api.updateUserPreferences(request)
        require(response.isSuccessful) { "Couldn't save profile visibility settings" }
        response.body()?.data ?: error("Updated profile visibility settings are empty")
    }

    suspend fun updateLocationVisibility(
        showPresence: Boolean,
        visibility: VisibilityApiConfiguration? = null
    ): Result<ProfileVisibilityPreferencesResponse> = runCatching {
        val resetToPublic = visibility?.let {
            it.scope == null || it.scope == VisibilityScope.PUBLIC
        }
        val response = api.updateLocationVisibility(
            UpdateLocationVisibilityRequest(
                showPresence = showPresence,
                visibilityType = visibility?.scope
                    ?.takeUnless { it == VisibilityScope.PUBLIC }
                    ?.name,
                visibilityValue = visibility?.value,
                resetVisibilityToPublic = resetToPublic
            )
        )
        require(response.isSuccessful) { "Couldn't save location visibility settings" }
        response.body()?.data ?: error("Updated location visibility settings are empty")
    }
}

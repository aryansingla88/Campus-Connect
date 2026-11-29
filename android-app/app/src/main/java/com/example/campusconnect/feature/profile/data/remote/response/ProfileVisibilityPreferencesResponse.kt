package com.example.campusconnect.feature.profile.data.remote.response

data class ProfileVisibilityPreferencesResponse(
    val visibilityType: String? = null,
    val visibilityValue: String? = null,
    val showPresence: Boolean? = null,
    val showPhone: Boolean? = null,
    val showSocials: Boolean? = null,
    val showHometown: Boolean? = null,
    val showGender: Boolean? = null,
    val showAge: Boolean? = null,
    val showHonor: Boolean? = null
)

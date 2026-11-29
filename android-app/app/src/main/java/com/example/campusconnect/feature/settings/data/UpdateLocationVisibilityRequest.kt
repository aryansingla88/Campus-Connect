package com.example.campusconnect.feature.settings.data

data class UpdateLocationVisibilityRequest(
    val showPresence: Boolean,
    val visibilityType: String?,
    val visibilityValue: String?,
    val resetVisibilityToPublic: Boolean?
)

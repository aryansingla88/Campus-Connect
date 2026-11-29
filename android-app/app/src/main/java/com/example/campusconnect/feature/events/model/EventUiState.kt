package com.example.campusconnect.feature.events.model

import android.net.Uri
import com.example.campusconnect.core.visibility.VisibilityApiConfiguration
import com.example.campusconnect.core.visibility.VisibilityScope

data class EventUiState(
    val title: String = "",
    val description: String = "",

    val isPoster: Boolean = false,
    val posterUrl: String = "",
    val selectedPosterUri: Uri? = null,

    val selectedLocation: Pair<Double, Double>? = null,
    val selectedRatio: Pair<Float, Float>? = null,

    val date: String = "",
    val venue: String = "",

    val startTime: String = "",
    val endTime: String = "",

    val clubName: String = "",
    val selectedClubId: Int? = null,

    val category: String = "",
    val selectedCategoryId: Int? = null,

    val visibilityConfiguration: VisibilityApiConfiguration = VisibilityApiConfiguration(VisibilityScope.PUBLIC),

    val registrationType: String = "No",
    val registrationLink: String = "",
    val inAppRegistration: Boolean = false,

    val error: String? = null,
    val success: Boolean = false,

    val enableChat: Boolean = false
)

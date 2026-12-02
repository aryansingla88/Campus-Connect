package com.example.campusconnect.feature.map.data.remote.response

import com.example.campusconnect.feature.profile.data.remote.response.HonorResponse

data class UserPreviewResponse(
    val userId: Int,
    val fullName: String,
    val courseId: Int?,
    val admissionYear: Int?,
    val academicStatus: String? = null,
    val avatarUrl: String?,
    val bio: String?,
    val mutualConnectionsCount: Int?,
    val relationshipStatus: String? = null,
    val headerBadges: List<HonorResponse>? = null,
    val headerMedals: List<HonorResponse>? = null
)

package com.example.campusconnect.feature.map.data.remote.response

import com.example.campusconnect.feature.metadata.eventcategories.remote.EventCategoryResponse

data class EventPreviewResponse(
    val id: Int,
    val title: String,
    val description: String? = null,
    val posterUrl: String? = null,
    val subtitle: String? = null,
    val registrationCount: Int? = null,
    val categories: List<EventCategoryResponse>? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val venue: String? = null,
    val registrationType: String? = null,
    val registrationLink: String? = null,
    val registrationStatus: String? = null,
    val isReminderEnabled: Boolean? = null,
    val priority: Int? = null,
    val hosts: List<EventHostResponse>? = null
)


data class EventHostResponse(

    val userId: Int,
    val fullName: String,
    val avatarUrl: String? = null,
    val role: String? = null
)

package com.example.campusconnect.feature.events.model

enum class EventStatus { LIVE, PAST, UPCOMING }

data class Event(

    val id: Int,

    // 🔹 BASIC
    val title: String,
    val description: String? = null,

    // 🔹 LOCATION
    val latitude: Double,
    val longitude: Double,

    // UI positioning (temporary for map)
    val xRatio: Float = 0.5f,
    val yRatio: Float = 0.5f,

    // 🔹 TIME
    val date: String = "",
    val startTime: String = "",
    val endTime: String? = null,

    // 🔹 ORGANIZATION
    val createdBy: Int = 0,
    val creatorName: String = "",
    val clubName: String = "",
    val clubId: Int? = null,

    // 🔹 MEDIA
    val isPoster: Boolean = false,
    val posterUrl: String? = null,

    // 🔹 CLASSIFICATION
    val category: String = "",
    val categoryId: Int? = null,

    // 🔹 VISIBILITY
    val visibilityType: String = "PUBLIC",
    val visibilityValue: String = "",

    // 🔹 REGISTRATION
    val registrationRequired: Boolean = false,
    val registrationLink: String = "",
    val inAppRegistration: Boolean = false,

    // Approval state used by the host registration setup header.
    val approvalStatus: String = "",

    // 🔹 EXTRA
    val venue: String = "",
    val enableChat: Boolean = false,

    // 🔹 STATUS — LIVE events show on map in orange, PAST events show in grey
    val status: EventStatus = EventStatus.UPCOMING
) {
    val isPublished: Boolean
        get() = approvalStatus.trim().uppercase() in setOf("VERIFIED", "APPROVED")

    val isPendingPublication: Boolean
        get() = approvalStatus.trim().equals("PENDING", ignoreCase = true)
}

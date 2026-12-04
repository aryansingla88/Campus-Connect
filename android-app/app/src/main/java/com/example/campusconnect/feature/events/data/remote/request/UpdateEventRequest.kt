package com.example.campusconnect.feature.events.data.remote.request

data class UpdateEventRequest(

    // =========================
    // Backend-supported fields
    // =========================

    val description: String? = null,

    val latitude: Double? = null,

    val longitude: Double? = null,

    val startTime: String? = null,

    val endTime: String? = null,

    val endTimeSpecified: Boolean = false,

    val venue: String? = null,

    val clubId: Int? = null,

    val clubSpecified: Boolean = false,

    val hostName: String? = null,

    val categoryId: Int? = null,

    val visibilityType: String? = null,

    val visibilityValue: String? = null,

    val visibilitySpecified: Boolean = false,

    val registrationLink: String? = null,


    // =========================
    // TODO: Backend support
    // =========================



    // TODO: Derived from startTime
    val date: String? = null,

    // TODO: Add poster support to backend later
    val isPoster: Boolean? = null,

    // TODO: Add posterUrl to backend later
    val posterUrl: String? = null,

    // TODO: Add category to backend later
    val category: String? = null,


)

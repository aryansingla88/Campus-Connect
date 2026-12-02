package com.example.campusconnect.feature.profile.data.remote.response


data class ProfileResponse(

    // User ----------------------------------------------------------

    val userId: Int?,
    val username: String?,
    val email: String?,


    // Profile header -------------------------------------------------

    val fullName: String?,
    val bio: String?,
    val avatarUrl: String?,


    // Academic -------------------------------------------------------

    val courseId: Int?,
    val admissionYear: Int?,
    val academicStatus: String? = null,


    // Other profile details ------------------------------------------

    val hostelId: Int? = null,
    val hometown: String?,
    val gender: String?,
    val dob: String?,
    val age: Int?,
    val phone: String?,

    val github: String?,
    val linkedin: String?,
    val instagram: String?,

    val memberSince: String?,


    // Owner-only privacy setting retained by GET /users/me.
    val showHonor: Boolean? = null,

    // Null when the profile owner hides header honor markers.
    val headerBadges: List<HonorResponse>? = null,
    val headerMedals: List<HonorResponse>? = null,

    val relationshipStatus: String? = null

)

package com.example.campusconnect.feature.map.data.mapper

import com.example.campusconnect.core.utils.AcademicUtils
import com.example.campusconnect.core.academic.AcademicStatus
import com.example.campusconnect.feature.map.data.remote.response.UserMapResponse
import com.example.campusconnect.feature.map.data.remote.response.UserPreviewResponse
import com.example.campusconnect.feature.map.model.MapUserProfile
import com.example.campusconnect.feature.map.model.UserMarkerData
import com.example.campusconnect.feature.profile.data.mapper.HonorMapper
import com.example.campusconnect.feature.profile.model.ConnectionStatus
import com.example.campusconnect.feature.metadata.courses.Course

object MapUserMapper {

    fun toMarker(response: UserMapResponse): UserMarkerData = UserMarkerData(
        sourceId = response.userId,
        latitude = response.latitude,
        longitude = response.longitude,
        username = response.username,
        insideCampus = response.insideCampus,
        userGender = response.gender?.lowercase()
    )

    fun toProfile(
        response: UserPreviewResponse,
        course: Course?
    ): MapUserProfile {
        val courseName = course?.let(AcademicUtils::getCourseName) ?: "Unknown Course"
        val status = AcademicStatus.fromApiValue(response.academicStatus)
            ?: AcademicStatus.current(
                response.admissionYear,
                course?.durationYears,
                java.time.LocalDate.now()
            )

        val batch = if (course != null && response.admissionYear != null) {
            AcademicUtils.getBatch(response.admissionYear, course.durationYears)
        } else {
            "Unknown Batch"
        }

        return MapUserProfile(
            id = response.userId,
            fullName = response.fullName,
            course = courseName,
            batch = listOfNotNull(status?.displayLabel, batch).joinToString(" • "),
            description = response.bio.orEmpty(),
            badges = response.headerBadges.orEmpty().map(HonorMapper::toHonor),
            medals = response.headerMedals.orEmpty().map(HonorMapper::toHonor),
            mutualFriendsCount = response.mutualConnectionsCount ?: 0,
            avatarUrl = response.avatarUrl,
            connectionStatus = when (response.relationshipStatus) {
                "PENDING_SENT", "PENDING_RECEIVED" -> ConnectionStatus.PENDING
                "CONNECTED" -> ConnectionStatus.CONNECTED
                else -> ConnectionStatus.NOT_CONNECTED
            }
        )
    }
}

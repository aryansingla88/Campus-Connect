package com.example.campusconnect.feature.profile.data.mapper

import com.example.campusconnect.core.utils.AcademicUtils
import com.example.campusconnect.core.academic.AcademicStatus
import com.example.campusconnect.feature.metadata.courses.CourseRepository
import com.example.campusconnect.feature.profile.data.remote.response.ProfileResponse
import com.example.campusconnect.feature.profile.model.ConnectionStatus
import com.example.campusconnect.feature.profile.model.PublicUserProfile

object ProfileMapper {

    suspend fun toPublicUserProfile(
        response: ProfileResponse,
        courseRepository: CourseRepository? = null
    ): PublicUserProfile {

        val course = response.courseId?.let { courseId ->
            courseRepository?.getCourseById(courseId)
        }

        val programName = course?.programName.orEmpty()

        val academicYear = (AcademicStatus.fromApiValue(response.academicStatus)?.displayLabel
            ?: AcademicStatus.current(response.admissionYear, course?.durationYears, java.time.LocalDate.now())?.displayLabel)
            .orEmpty()

        val batch = course?.let {
            response.admissionYear?.let { admissionYear ->
                AcademicUtils.getBatch(
                    admissionYear = admissionYear,
                    durationYears = it.durationYears
                )
            }
        }.orEmpty()

        return PublicUserProfile(
            // Identity
            userId = response.userId ?: 0,
            username = response.username.orEmpty(),
            email = response.email.orEmpty(),

            // Profile header
            fullName = response.fullName.orEmpty(),
            bio = response.bio.orEmpty(),

            // Keep null so AppAvatar can show initials
            avatarUrl = response.avatarUrl,

            // Academic
            programName = programName,
            academicYear = academicYear,
            batch = batch,

            // Other profile details
            hostelId = response.hostelId,
            hometown = response.hometown.orEmpty(),

            // Personal
            gender = response.gender.orEmpty(),
            dob = response.dob.orEmpty(),
            age = response.age,

            // Contact
            phone = response.phone.orEmpty(),

            // Social
            github = response.github.orEmpty(),
            linkedin = response.linkedin.orEmpty(),
            instagram = response.instagram.orEmpty(),

            // Metadata
            memberSince = response.memberSince.orEmpty(),

            // Owner privacy setting. Viewed-profile fields have already been filtered by the backend.
            showHonor = response.showHonor ?: false,
            headerBadges = response.headerBadges.orEmpty().map(HonorMapper::toHonor),
            headerMedals = response.headerMedals.orEmpty().map(HonorMapper::toHonor),

            // Relationship status (null for /users/me)
            relationshipStatus = when (response.relationshipStatus) {
                "NOT_CONNECTED"   -> ConnectionStatus.NOT_CONNECTED
                "PENDING_SENT",
                "PENDING_RECEIVED" -> ConnectionStatus.PENDING
                "CONNECTED"       -> ConnectionStatus.CONNECTED
                else              -> null
            }
        )
    }
}

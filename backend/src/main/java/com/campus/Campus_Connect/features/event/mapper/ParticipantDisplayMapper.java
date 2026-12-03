package com.campus.Campus_Connect.features.event.mapper;

import com.campus.Campus_Connect.common.exception.ResourceNotFoundException;
import com.campus.Campus_Connect.common.util.UserDisplayUtils;
import com.campus.Campus_Connect.common.academic.AcademicStatusCalculator;
import com.campus.Campus_Connect.common.academic.AcademicStatus;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.dto.response.ParticipantDisplayResponse;
import com.campus.Campus_Connect.features.metadata.courses.CourseRepository;
import com.campus.Campus_Connect.features.metadata.courses.entity.Course;
import com.campus.Campus_Connect.features.profile.entity.UserProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ParticipantDisplayMapper {

    private final CourseRepository courseRepository;

    public ParticipantDisplayResponse toDisplay(
            User user
    ) {

        UserProfile profile = user.getProfile();

        // Teachers do not have student course/admission details.
        // Keep participant display generation safe when those fields are NULL.
        Course course = profile.getCourseId() == null
                ? null
                : courseRepository.findById(profile.getCourseId())
                        .orElseThrow(() -> new ResourceNotFoundException("Course not found."));

        AcademicStatus academicStatus = course == null
                ? null
                : AcademicStatusCalculator.currentStatus(
                        profile.getAdmissionYear(),
                        course.getDurationYears(),
                        java.time.Clock.systemDefaultZone()
                );

        String subtitle = course == null
                ? "Academic details unavailable"
                : UserDisplayUtils.buildSubtitle(course, academicStatus);

        return ParticipantDisplayResponse.builder()
                .name(profile.getFullName())
                .subtitle(subtitle)
                .academicStatus(academicStatus == null ? null : academicStatus.apiValue())
                .avatarUrl(profile.getAvatarUrl())
                .build();
    }
}

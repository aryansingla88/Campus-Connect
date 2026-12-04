package com.campus.Campus_Connect.features.registration.dto.response;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class TeamMemberSummaryResponse {
    Integer userId;
    String name;
    String avatarUrl;
    Integer courseId;
    String courseCode;
    Integer admissionYear;
    String academicStatus;
    Boolean leader;
}

package com.campus.Campus_Connect.features.event.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeamMemberResponse {

    private Integer registrationId;

    private Integer userId;

    private String name;

    private Integer courseId;

    private String courseName;

    private Integer admissionYear;

    private String academicStatus;

    private String avatarUrl;

    private Boolean leader;
}

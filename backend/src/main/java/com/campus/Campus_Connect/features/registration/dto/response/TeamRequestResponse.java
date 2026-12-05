package com.campus.Campus_Connect.features.registration.dto.response;

import lombok.*;

import java.time.Instant;
import java.util.List;
import com.campus.Campus_Connect.features.event.dto.response.TeamMemberResponse;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeamRequestResponse {
    private Integer requestId;
    private Integer teamId;
    private String teamName;
    private Integer registrationId;
    private Integer participantId;
    private String participantName;
    private String participantAvatarUrl;
    private Integer courseId;
    private String courseName;
    private Integer admissionYear;
    private String academicStatus;
    private String inviterName;
    private Integer memberCount;
    private Integer maxMembers;
    private List<TeamMemberResponse> members;
    private String initiatedBy;
    private String status;
    private Instant createdAt;
}

package com.campus.Campus_Connect.features.map.dto.response;

import lombok.*;
import com.campus.Campus_Connect.features.connection.dto.ConnectionRelationshipStatus;
import com.campus.Campus_Connect.features.honor.dto.response.HonorResponse;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserPreviewResponse {

    private Integer userId;

    private String fullName;

    private Integer courseId;

    private Integer admissionYear;

    private String academicStatus;

    private String avatarUrl;

    private String bio;

    private Integer mutualConnectionsCount;

    private ConnectionRelationshipStatus relationshipStatus;
    private List<HonorResponse> headerBadges;
    private List<HonorResponse> headerMedals;
}

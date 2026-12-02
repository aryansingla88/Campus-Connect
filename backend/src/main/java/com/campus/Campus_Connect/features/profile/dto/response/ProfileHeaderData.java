package com.campus.Campus_Connect.features.profile.dto.response;

import com.campus.Campus_Connect.features.connection.dto.ConnectionRelationshipStatus;
import com.campus.Campus_Connect.features.honor.dto.response.HonorResponse;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProfileHeaderData {

    private ConnectionRelationshipStatus relationshipStatus;
    private List<HonorResponse> headerBadges;
    private List<HonorResponse> headerMedals;
}
package com.campus.Campus_Connect.features.registration.dto.response;

import java.util.List;
import com.campus.Campus_Connect.features.event.dto.response.TeamMemberResponse;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class AvailableTeamResponse {
    Integer teamId;
    String teamName;
    Integer memberCount;
    Integer capacity;
    String leaderName;
    List<String> memberNames;
    List<TeamMemberResponse> members;
}

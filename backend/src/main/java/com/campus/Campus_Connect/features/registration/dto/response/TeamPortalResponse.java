package com.campus.Campus_Connect.features.registration.dto.response;

import lombok.Builder;
import lombok.Value;

import java.util.List;
import com.campus.Campus_Connect.features.event.dto.response.TeamMemberResponse;

@Value
@Builder
public class TeamPortalResponse {
    Integer teamId;
    Integer leaderUserId;
    String teamName;
    String leaderName;
    Integer memberCount;
    Integer minMembers;
    Integer maxMembers;
    String status;
    Boolean currentUserIsLeader;
    Boolean registrationOpen;
    List<TeamRequestResponse> pendingJoinRequests;
    List<String> memberNames;
    List<TeamMemberResponse> members;

}

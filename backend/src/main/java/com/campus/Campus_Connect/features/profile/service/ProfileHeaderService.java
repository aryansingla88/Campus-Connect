package com.campus.Campus_Connect.features.profile.service;

import com.campus.Campus_Connect.features.connection.ConnectionService;
import com.campus.Campus_Connect.features.connection.dto.ConnectionRelationshipStatus;
import com.campus.Campus_Connect.features.honor.dto.response.HonorResponse;
import com.campus.Campus_Connect.features.honor.entity.UserHonor;
import com.campus.Campus_Connect.features.honor.enums.HonorType;
import com.campus.Campus_Connect.features.honor.repository.UserHonorRepository;
import com.campus.Campus_Connect.features.profile.dto.response.ProfileHeaderData;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProfileHeaderService {

    private final ConnectionService connectionService;
    private final UserHonorRepository userHonorRepository;

    public ProfileHeaderData getHeaderData(
            Integer profileUserId,
            Integer viewerUserId,
            boolean showHonor
    ) {
        ConnectionRelationshipStatus relationshipStatus =
                viewerUserId == null
                        ? null
                        : connectionService.getRelationshipStatus(
                        viewerUserId,
                        profileUserId
                );

        List<HonorResponse> headerBadges = null;
        List<HonorResponse> headerMedals = null;

        if (showHonor) {
            headerBadges = userHonorRepository
                    .findTop3ByUser_IdAndHonor_TypeOrderByPriorityAsc(
                            profileUserId,
                            HonorType.BADGE
                    )
                    .stream()
                    .map(userHonor -> toHeaderHonorResponse(userHonor, false))
                    .toList();

            headerMedals = userHonorRepository
                    .findTop3ByUser_IdAndHonor_TypeInOrderByPriorityAsc(
                            profileUserId,
                            medalTypes()
                    )
                    .stream()
                    .map(userHonor -> toHeaderHonorResponse(userHonor, true))
                    .toList();
        }

        return ProfileHeaderData.builder()
                .relationshipStatus(relationshipStatus)
                .headerBadges(headerBadges)
                .headerMedals(headerMedals)
                .build();
    }

    private List<HonorType> medalTypes() {
        return List.of(
                HonorType.GOLD,
                HonorType.SILVER,
                HonorType.BRONZE
        );
    }

    private HonorResponse toHeaderHonorResponse(
            UserHonor userHonor,
            boolean medal
    ) {
        var honor = userHonor.getHonor();

        return HonorResponse.builder()
                .honorId(honor.getId())
                .type(honor.getType())
                .title(honor.getTitle())
                .subtitle(honor.getSubtitle())
                .iconUrl(medal ? null : honor.getIconUrl())
                .eventId(honor.getEvent() == null
                        ? null
                        : honor.getEvent().getId())
                .priority(userHonor.getPriority())
                .awardedAt(userHonor.getAwardedAt())
                .build();
    }
}

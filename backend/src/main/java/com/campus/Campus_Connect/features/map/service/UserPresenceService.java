package com.campus.Campus_Connect.features.map.service;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.common.security.SecurityUtils;
import com.campus.Campus_Connect.common.academic.AcademicStatusCalculator;
import com.campus.Campus_Connect.features.metadata.courses.CourseRepository;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.auth.repository.UserRepository;
import com.campus.Campus_Connect.features.map.dto.request.UpdatePresenceRequest;
import com.campus.Campus_Connect.features.map.dto.response.PresenceResponse;
import com.campus.Campus_Connect.features.map.dto.response.UserPreviewResponse;
import com.campus.Campus_Connect.features.map.dto.response.VisibleUserResponse;
import com.campus.Campus_Connect.features.map.entity.CampusBoundaryPoint;
import com.campus.Campus_Connect.features.map.entity.UserPresence;
import com.campus.Campus_Connect.features.map.repository.CampusBoundaryRepository;
import com.campus.Campus_Connect.features.map.repository.UserPresenceRepository;
import com.campus.Campus_Connect.features.club.entity.ClubMember;
import com.campus.Campus_Connect.features.club.entity.enums.ClubMemberStatus;
import com.campus.Campus_Connect.features.club.repository.ClubMemberRepository;
import com.campus.Campus_Connect.features.profile.entity.UserProfile;
import com.campus.Campus_Connect.features.profile.repository.UserProfileRepository;
import com.campus.Campus_Connect.features.settings.entity.UserPreference;
import com.campus.Campus_Connect.features.settings.repository.UserPreferenceRepository;
import com.campus.Campus_Connect.features.visibility.domain.VisibilityContext;
import com.campus.Campus_Connect.features.visibility.domain.VisibilityScope;
import com.campus.Campus_Connect.features.settings.security.UserPreferenceVisibilityQuerySpecifications;
import com.campus.Campus_Connect.features.visibility.service.VisibilityContextResolver;
import com.campus.Campus_Connect.features.profile.dto.response.ProfileHeaderData;
import com.campus.Campus_Connect.features.profile.service.ProfileHeaderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class UserPresenceService {

    private final UserRepository userRepository;
    private final UserPresenceRepository userPresenceRepository;
    private final UserPreferenceRepository userPreferenceRepository;
    private final CampusBoundaryRepository campusBoundaryRepository;
    private final UserProfileRepository userProfileRepository;
    private final ClubMemberRepository clubMemberRepository;
    private final CourseRepository courseRepository;
    private final VisibilityContextResolver visibilityContextResolver;
    private final ProfileHeaderService profileHeaderService;

    // Movement threshold in meters (e.g., don't update DB if movement is < 2 meters)
    private static final double MOVEMENT_THRESHOLD_METERS = 2.0;

    // ---------------------------------------------------------
    // Update My Presence
    // ---------------------------------------------------------

    public ApiResponse<PresenceResponse> updateMyPresence(
            UpdatePresenceRequest request
    ) {
        User currentUser = SecurityUtils.getCurrentUser();
        UserPresence presence = getOrCreatePresence(currentUser);

        // Movement Threshold Logic
        if (presence.getLatitude() != 0.0 && presence.getLongitude() != 0.0) {
            double distanceMoved = calculateDistanceInMeters(
                    presence.getLatitude(), presence.getLongitude(),
                    request.getLatitude(), request.getLongitude()
            );

            if (distanceMoved < MOVEMENT_THRESHOLD_METERS) {
                // Refresh presence freshness even when coordinate noise is below the
                // movement threshold. The coordinates remain unchanged, but this is
                // still a successful heartbeat for remote presence queries.
                presence.setLastUpdated(LocalDateTime.now());
                UserPresence refreshedPresence = userPresenceRepository.save(presence);
                return ApiResponse.success(
                        mapToPresenceResponse(refreshedPresence),
                        "Presence heartbeat refreshed; coordinates unchanged."
                );
            }
        }

        presence.setLatitude(request.getLatitude());
        presence.setLongitude(request.getLongitude());

        UserPresence savedPresence = userPresenceRepository.save(presence);

        return ApiResponse.success(
                mapToPresenceResponse(savedPresence),
                "Location updated successfully."
        );
    }

    // ---------------------------------------------------------
    // Get My Presence
    // ---------------------------------------------------------

    public ApiResponse<PresenceResponse> getMyPresence() {
        User currentUser = SecurityUtils.getCurrentUser();
        UserPresence presence = getOrCreatePresence(currentUser);

        return ApiResponse.success(
                mapToPresenceResponse(presence),
                "Presence fetched successfully."
        );
    }

    // ---------------------------------------------------------
    // Create Presence Row if Missing
    // ---------------------------------------------------------

    private UserPresence getOrCreatePresence(User user) {
        return userPresenceRepository
                .findById(user.getId())
                .orElseGet(() -> {
                    User managedUser = userRepository
                            .findById(user.getId())
                            .orElseThrow();

                    UserPresence presence = UserPresence.builder()
                            .user(managedUser)
                            .latitude(0.0)
                            .longitude(0.0)
                            .build();

                    return userPresenceRepository.save(presence);
                });
    }

    // ---------------------------------------------------------
    // Get Visible Users
    // ---------------------------------------------------------

    public ApiResponse<List<VisibleUserResponse>> getVisibleUsers(Integer clubId) {
        User currentUser = SecurityUtils.getCurrentUser();

        Set<Integer> clubMemberUserIds = null;
        if (clubId != null) {
            boolean currentUserJoinedClub = clubMemberRepository
                    .findAllByIdUserIdAndMemberStatus(currentUser.getId(), ClubMemberStatus.APPROVED)
                    .stream()
                    .anyMatch(member -> clubId.equals(member.getId().getClubId()));
            if (!currentUserJoinedClub) {
                return ApiResponse.success(List.of(), "No approved membership for the selected club.");
            }
            clubMemberUserIds = clubMemberRepository
                    .findAllByIdClubIdAndMemberStatus(clubId, ClubMemberStatus.APPROVED)
                    .stream()
                    .map(ClubMember::getId)
                    .map(id -> id.getUserId())
                    .collect(Collectors.toSet());
        }

        UserPresence myPresence = getOrCreatePresence(currentUser);
        boolean amIInsideCampus = isInsideCampus(myPresence.getLatitude(), myPresence.getLongitude());

        List<VisibleUserResponse> response = new ArrayList<>();

        if (!amIInsideCampus) {
            if (clubMemberUserIds == null || clubMemberUserIds.contains(currentUser.getId())) {
                response.add(mapToVisibleUserResponse(myPresence));
            }
            return ApiResponse.success(
                    response,
                    "You are outside campus. Only showing your location."
            );
        }

        LocalDateTime activeThreshold = LocalDateTime.now().minusMinutes(15);
        VisibilityContext viewerContext = visibilityContextResolver.resolve(currentUser.getId());
        Specification<UserPreference> eligiblePreferences = UserPreferenceVisibilityQuerySpecifications
                .visibleTo(viewerContext)
                .and((root, query, builder) -> builder.isTrue(root.<Boolean>get("showPresence")));
        Set<Integer> selectedClubMemberUserIds = clubMemberUserIds;
        if (selectedClubMemberUserIds != null) {
            eligiblePreferences = eligiblePreferences.and(
                    (root, query, builder) -> root.get("userId").in(selectedClubMemberUserIds)
            );
        }

        Set<Integer> eligibleUserIds = userPreferenceRepository.findBy(
                        eligiblePreferences,
                        query -> query.as(UserPreferenceRepository.UserIdProjection.class).all()
                )
                .stream()
                .map(UserPreferenceRepository.UserIdProjection::getUserId)
                .collect(Collectors.toSet());
        eligibleUserIds.remove(currentUser.getId());

        if (eligibleUserIds.isEmpty()) {
            if ((clubMemberUserIds == null || clubMemberUserIds.contains(currentUser.getId()))
                    && myPresence.getLastUpdated() != null
                    && myPresence.getLastUpdated().isAfter(activeThreshold)) {
                response.add(mapToVisibleUserResponse(myPresence));
            }
            return ApiResponse.success(response, "Visible users fetched successfully.");
        }

        Set<Integer> presenceUserIds = new HashSet<>(eligibleUserIds);
        if (clubMemberUserIds == null || clubMemberUserIds.contains(currentUser.getId())) {
            presenceUserIds.add(currentUser.getId());
        }
        List<UserPresence> presences = userPresenceRepository
                .findByUserIdInAndLastUpdatedAfter(presenceUserIds, activeThreshold);

        for (UserPresence presence : presences) {
            Integer targetUserId = presence.getUser().getId();

            if (clubMemberUserIds != null && !clubMemberUserIds.contains(targetUserId)) {
                continue;
            }

            if (targetUserId.equals(currentUser.getId())) {
                response.add(mapToVisibleUserResponse(presence));
                continue;
            }

            boolean isTargetInside = isInsideCampus(presence.getLatitude(), presence.getLongitude());
            if (!isTargetInside) {
                continue;
            }

            if (!eligibleUserIds.contains(targetUserId)) {
                continue;
            }

            response.add(mapToVisibleUserResponse(presence));
        }

        return ApiResponse.success(
                response,
                "Visible users fetched successfully."
        );
    }

    // ---------------------------------------------------------
    // Get User Preview Details for Map Card (Alternative Approach)
    // ---------------------------------------------------------

    public ApiResponse<UserPreviewResponse> getUserPreview(Integer userId) {
        User targetUser = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User not found with ID: " + userId)
                );

        UserProfile profile = userProfileRepository
                .findById(userId)
                .orElse(null);

        String fullName =
                (profile != null
                        && profile.getFullName() != null
                        && !profile.getFullName().isBlank())
                        ? profile.getFullName()
                        : targetUser.getUsername();

        Integer courseId =
                profile != null ? profile.getCourseId() : null;

        Integer admissionYear =
                profile != null ? profile.getAdmissionYear() : null;

        String avatarUrl =
                profile != null ? profile.getAvatarUrl() : null;

        String bio =
                profile != null ? profile.getBio() : null;

        Integer mutualConnectionsCount = 0;

        UserPreference preference = userPreferenceRepository
                .findById(userId)
                .orElse(null);

        boolean showHonor = preference != null
                && Boolean.TRUE.equals(preference.getShowHonor());

        ProfileHeaderData headerData = profileHeaderService.getHeaderData(
                userId,
                SecurityUtils.getCurrentUser().getId(),
                showHonor
        );

        UserPreviewResponse preview = UserPreviewResponse.builder()
                .userId(targetUser.getId())
                .fullName(fullName)
                .courseId(courseId)
                .admissionYear(admissionYear)
                .academicStatus(courseId == null ? null : courseRepository.findById(courseId)
                        .map(course -> AcademicStatusCalculator.currentStatus(
                                admissionYear, course.getDurationYears(), java.time.Clock.systemDefaultZone()))
                        .map(com.campus.Campus_Connect.common.academic.AcademicStatus::apiValue)
                        .orElse(null))
                .avatarUrl(avatarUrl)
                .bio(bio)
                .mutualConnectionsCount(mutualConnectionsCount)
                .relationshipStatus(headerData.getRelationshipStatus())
                .headerBadges(headerData.getHeaderBadges())
                .headerMedals(headerData.getHeaderMedals())
                .build();

        return ApiResponse.success(
                preview,
                "User preview fetched successfully."
        );
    }

    // ---------------------------------------------------------
    // Entity -> Visible User Response
    // ---------------------------------------------------------

    private VisibleUserResponse mapToVisibleUserResponse(UserPresence presence) {
        UserProfile profile = presence.getUser().getProfile();

        return VisibleUserResponse.builder()
                .userId(presence.getUser().getId())
                .username(presence.getUser().getUsername())
                .latitude(presence.getLatitude())
                .longitude(presence.getLongitude())
                .insideCampus(isInsideCampus(
                        presence.getLatitude(),
                        presence.getLongitude()
                ))
                .gender(profile != null ? profile.getGender() : null)
                .build();
    }

    // ---------------------------------------------------------
    // Entity -> Presence Response
    // ---------------------------------------------------------

    private PresenceResponse mapToPresenceResponse(UserPresence presence) {
        String visibility = VisibilityScope.CONNECTIONS.name();

        UserPreference preference = userPreferenceRepository
                .findById(presence.getUser().getId())
                .orElse(null);

        if (preference != null) {
            // A null scope/value is the centralized Public representation.
            visibility = preference.getVisibilityType() == null
                    ? null
                    : preference.getVisibilityType().name();
        }

        UserProfile profile = userProfileRepository
                .findById(presence.getUser().getId())
                .orElse(null);

        String gender = profile != null
                ? profile.getGender()
                : null;

        return PresenceResponse.builder()
                .latitude(presence.getLatitude())
                .longitude(presence.getLongitude())
                .insideCampus(
                        isInsideCampus(
                                presence.getLatitude(),
                                presence.getLongitude()
                        )
                )
                .visibility(visibility)
                .lastUpdated(presence.getLastUpdated())
                .gender(gender)
                .build();
    }

    // ---------------------------------------------------------
    // Ray Casting Algorithm for Campus Boundary
    // ---------------------------------------------------------

    private boolean isInsideCampus(Double latitude, Double longitude) {
        if (latitude == null || longitude == null || latitude == 0.0 || longitude == 0.0) {
            return false;
        }

        List<CampusBoundaryPoint> boundary = campusBoundaryRepository.findAllByOrderByPointOrderAsc();

        if (boundary.size() < 3) {
            return false;
        }

        boolean isInside = false;
        int i, j;
        int numPoints = boundary.size();

        for (i = 0, j = numPoints - 1; i < numPoints; j = i++) {
            double latI = boundary.get(i).getLatitude().doubleValue();
            double lonI = boundary.get(i).getLongitude().doubleValue();
            double latJ = boundary.get(j).getLatitude().doubleValue();
            double lonJ = boundary.get(j).getLongitude().doubleValue();

            boolean intersect = ((lonI > longitude) != (lonJ > longitude))
                    && (latitude < (latJ - latI) * (longitude - lonI) / (lonJ - lonI) + latI);

            if (intersect) {
                isInside = !isInside;
            }
        }

        return isInside;
    }

    // ---------------------------------------------------------
    // Utility: Haversine Formula for Distance Calculation
    // ---------------------------------------------------------

    private double calculateDistanceInMeters(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371;
        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c * 1000;
    }
}

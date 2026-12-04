package com.campus.Campus_Connect.features.map;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.auth.repository.UserRepository;
import com.campus.Campus_Connect.features.club.repository.ClubMemberRepository;
import com.campus.Campus_Connect.features.map.dto.request.UpdatePresenceRequest;
import com.campus.Campus_Connect.features.map.dto.response.PresenceResponse;
import com.campus.Campus_Connect.features.map.dto.response.VisibleUserResponse;
import com.campus.Campus_Connect.features.map.entity.CampusBoundaryPoint;
import com.campus.Campus_Connect.features.map.entity.UserPresence;
import com.campus.Campus_Connect.features.map.repository.CampusBoundaryRepository;
import com.campus.Campus_Connect.features.map.repository.UserPresenceRepository;
import com.campus.Campus_Connect.features.map.service.UserPresenceService;
import com.campus.Campus_Connect.features.metadata.courses.CourseRepository;
import com.campus.Campus_Connect.features.profile.repository.UserProfileRepository;
import com.campus.Campus_Connect.features.profile.service.ProfileHeaderService;
import com.campus.Campus_Connect.features.settings.repository.UserPreferenceRepository;
import com.campus.Campus_Connect.features.settings.entity.UserPreference;
import com.campus.Campus_Connect.features.visibility.domain.VisibilityContext;
import com.campus.Campus_Connect.features.visibility.service.VisibilityContextResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserPresenceHeartbeatTest {

    private final User viewer = User.builder().id(1).username("viewer").build();
    private UserPresence savedPresence;
    private List<UserPresence> queryResults = List.of();
    private List<Integer> eligiblePreferenceIds = List.of();
    private List<CampusBoundaryPoint> boundary = List.of();
    private Set<Integer> queriedPresenceIds = Set.of();
    private LocalDateTime queriedFreshnessCutoff;
    private int saveCount;
    private UserPreference currentPreference;
    private UserPresenceRepository userPresenceRepository;
    private UserPreferenceRepository userPreferenceRepository;
    private CampusBoundaryRepository campusBoundaryRepository;
    private UserPresenceService service;

    @BeforeEach
    void authenticateViewer() {
        savedPresence = null;
        queryResults = List.of();
        eligiblePreferenceIds = List.of();
        boundary = List.of();
        queriedPresenceIds = Set.of();
        queriedFreshnessCutoff = null;
        saveCount = 0;
        currentPreference = null;
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(viewer, null, List.of())
        );

        UserRepository userRepository = repository(UserRepository.class, (method, args) -> {
            if (method.equals("findById")) return Optional.empty();
            return null;
        });
        userPresenceRepository = repository(UserPresenceRepository.class, (method, args) -> switch (method) {
            case "findById" -> Optional.ofNullable(savedPresence);
            case "save" -> {
                saveCount++;
                savedPresence = (UserPresence) args[0];
                yield savedPresence;
            }
            case "findByUserIdInAndLastUpdatedAfter" -> {
                queriedPresenceIds = Set.copyOf((Set<Integer>) args[0]);
                queriedFreshnessCutoff = (LocalDateTime) args[1];
                yield queryResults;
            }
            default -> null;
        });
        userPreferenceRepository = repository(UserPreferenceRepository.class, (method, args) -> switch (method) {
            case "findById" -> Optional.ofNullable(currentPreference);
            case "findBy" -> eligiblePreferenceIds.stream()
                    .map(id -> (UserPreferenceRepository.UserIdProjection) () -> id)
                    .toList();
            default -> null;
        });
        campusBoundaryRepository = repository(CampusBoundaryRepository.class, (method, args) ->
                method.equals("findAllByOrderByPointOrderAsc") ? boundary : null);
        UserProfileRepository userProfileRepository = repository(UserProfileRepository.class, (method, args) -> {
            if (method.equals("findById") || method.equals("findByUserIdWithUser")) return Optional.empty();
            return null;
        });
        ClubMemberRepository clubMemberRepository = repository(ClubMemberRepository.class, (method, args) ->
                method.equals("findAllByIdUserIdAndMemberStatus") ? List.of() : null);
        CourseRepository courseRepository = repository(CourseRepository.class, (method, args) ->
                method.equals("findById") ? Optional.empty() : null);
        VisibilityContextResolver contextResolver = new VisibilityContextResolver(
                userProfileRepository, clubMemberRepository, courseRepository);
        service = new UserPresenceService(
                userRepository,
                userPresenceRepository,
                userPreferenceRepository,
                campusBoundaryRepository,
                userProfileRepository,
                clubMemberRepository,
                courseRepository,
                contextResolver,
                Mockito.mock(ProfileHeaderService.class)
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void movementAboveThresholdUpdatesCoordinates() {
        LocalDateTime timestamp = LocalDateTime.now().minusMinutes(1);
        savedPresence = presence(viewer, 29.9, 76.8, timestamp);

        ApiResponse<PresenceResponse> response = service.updateMyPresence(UpdatePresenceRequest.builder()
                .latitude(29.9002)
                .longitude(76.8)
                .build());

        assertEquals(29.9002, savedPresence.getLatitude());
        assertEquals(76.8, savedPresence.getLongitude());
        assertEquals("Location updated successfully.", response.getMessage());
        assertEquals(1, saveCount);
    }

    @Test
    void subThresholdHeartbeatRefreshesTimestampAndPreservesCoordinates() {
        LocalDateTime oldTimestamp = LocalDateTime.now().minusMinutes(3);
        savedPresence = presence(viewer, 29.9, 76.8, oldTimestamp);

        ApiResponse<PresenceResponse> response = service.updateMyPresence(UpdatePresenceRequest.builder()
                .latitude(29.900001)
                .longitude(76.8)
                .build());

        assertEquals(29.9, savedPresence.getLatitude());
        assertEquals(76.8, savedPresence.getLongitude());
        assertTrue(savedPresence.getLastUpdated().isAfter(oldTimestamp));
        assertEquals("Presence heartbeat refreshed; coordinates unchanged.", response.getMessage());
        assertEquals(savedPresence.getLastUpdated(), response.getData().getLastUpdated());
        assertEquals(1, saveCount);
    }

    @Test
    void publicNullScopeDoesNotBreakPresenceUpdateResponse() {
        LocalDateTime timestamp = LocalDateTime.now().minusMinutes(3);
        savedPresence = presence(viewer, 29.9, 76.8, timestamp);
        currentPreference = UserPreference.builder()
                .userId(1)
                .user(viewer)
                .visibilityType(null)
                .visibilityValue(null)
                .build();

        ApiResponse<PresenceResponse> response = service.updateMyPresence(UpdatePresenceRequest.builder()
                .latitude(29.900001)
                .longitude(76.8)
                .build());

        assertTrue(response.isSuccess());
        assertEquals("Presence heartbeat refreshed; coordinates unchanged.", response.getMessage());
        assertNull(response.getData().getVisibility());
    }

    @Test
    void visiblePresenceQueryUsesFifteenMinuteFreshnessCutoff() {
        LocalDateTime beforeQuery = LocalDateTime.now();
        UserPresence myPresence = presence(viewer, 0.5, 0.5, beforeQuery);
        User target = User.builder().id(2).username("target").build();
        UserPresence targetPresence = presence(target, 0.6, 0.6, beforeQuery);
        savedPresence = myPresence;
        queryResults = List.of(myPresence, targetPresence);
        eligiblePreferenceIds = List.of(2);
        boundary = squareBoundary();

        ApiResponse<List<VisibleUserResponse>> response = service.getVisibleUsers(null);

        LocalDateTime afterQuery = LocalDateTime.now();
        assertEquals(Set.of(1, 2), queriedPresenceIds);
        assertTrue(!queriedFreshnessCutoff.isBefore(beforeQuery.minusMinutes(15)));
        assertTrue(!queriedFreshnessCutoff.isAfter(afterQuery.minusMinutes(15)));
        assertEquals(Set.of(1, 2), response.getData().stream()
                .map(VisibleUserResponse::getUserId)
                .collect(java.util.stream.Collectors.toSet()));
    }

    private static UserPresence presence(User user, double latitude, double longitude, LocalDateTime updatedAt) {
        return UserPresence.builder()
                .userId(user.getId())
                .user(user)
                .latitude(latitude)
                .longitude(longitude)
                .lastUpdated(updatedAt)
                .build();
    }

    private static List<CampusBoundaryPoint> squareBoundary() {
        return List.of(
                boundary(1, "0", "0"),
                boundary(2, "0", "1"),
                boundary(3, "1", "1"),
                boundary(4, "1", "0")
        );
    }

    private static CampusBoundaryPoint boundary(int order, String latitude, String longitude) {
        return CampusBoundaryPoint.builder()
                .pointOrder(order)
                .latitude(new BigDecimal(latitude))
                .longitude(new BigDecimal(longitude))
                .build();
    }

    @SuppressWarnings("unchecked")
    private static <T> T repository(Class<T> type, RepositoryCall handler) {
        InvocationHandler proxyHandler = (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "toString" -> type.getSimpleName() + " test proxy";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                };
            }
            return handler.invoke(method.getName(), args == null ? new Object[0] : args);
        };
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, proxyHandler);
    }

    @FunctionalInterface
    private interface RepositoryCall {
        Object invoke(String method, Object[] args);
    }
}

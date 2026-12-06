package com.campus.Campus_Connect.features.map.service;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.common.exception.ResourceNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.entity.EventCategory;
import com.campus.Campus_Connect.features.event.entity.EventMember;
import com.campus.Campus_Connect.features.event.entity.EventPoster;
import com.campus.Campus_Connect.features.event.entity.enums.RegistrationType;
import com.campus.Campus_Connect.features.event.entity.enums.EventMemberRole;
import com.campus.Campus_Connect.features.event.entity.enums.EventState;
import com.campus.Campus_Connect.features.event.mapper.EventMapper;
import com.campus.Campus_Connect.features.event.repository.EventMemberRepository;
import com.campus.Campus_Connect.features.event.repository.EventRepository;
import com.campus.Campus_Connect.features.event.security.EventPermissionService;
import com.campus.Campus_Connect.features.event.security.EventVisibilityQuerySpecifications;
import com.campus.Campus_Connect.features.visibility.domain.VisibilityContext;
import com.campus.Campus_Connect.features.visibility.service.VisibilityContextResolver;
import com.campus.Campus_Connect.features.club.repository.ClubRepository;
import com.campus.Campus_Connect.features.registration.repository.EventRegistrationRepository;
import com.campus.Campus_Connect.features.map.dto.response.EventMarkerResponse;
import com.campus.Campus_Connect.features.map.dto.response.EventPreviewResponse;
import com.campus.Campus_Connect.features.map.dto.response.RegistrationBootstrapResponse;
import com.campus.Campus_Connect.features.profile.entity.UserProfile;
import com.campus.Campus_Connect.features.profile.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MapEventService {

    private final EventRepository eventRepository;
    private final EventMemberRepository eventMemberRepository;
    private final UserProfileRepository userProfileRepository;
    private final ClubRepository clubRepository;
    private final EventRegistrationRepository eventRegistrationRepository;
    private final EventPermissionService eventPermissionService;
    private final VisibilityContextResolver visibilityContextResolver;
    private final EventMapper eventMapper;

    // ---------------------------------------------------------
    // Get Event Preview for Map Card (Poster & Detail View)
    // ---------------------------------------------------------

    public ApiResponse<RegistrationBootstrapResponse> getRegistrationBootstrap(Integer eventId) {
        VisibilityContext context = visibilityContextResolver.resolveCurrentViewer();
        Event event = eventRepository.findOne(
                        discoverableEventsTo(context)
                                .and((root, query, builder) -> builder.equal(root.get("id"), eventId)))
                .filter(this::hasDiscoverableLifecycleState)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found."));

        RegistrationType type = event.getRegistrationType() != null
                ? event.getRegistrationType()
                : RegistrationType.NONE;
        String link = type == RegistrationType.THROUGH_LINK ? event.getRegistrationLink() : null;
        return ApiResponse.success(
                RegistrationBootstrapResponse.builder()
                        .registrationType(type)
                        .registrationLink(link)
                        .build(),
                "Registration options fetched successfully."
        );
    }

    public ApiResponse<EventPreviewResponse> getEventPreview(Integer eventId) {
        VisibilityContext context = visibilityContextResolver.resolveCurrentViewer();
        Event event = eventRepository.findOne(
                        discoverableEventsTo(context)
                                .and((root, query, builder) -> builder.equal(root.get("id"), eventId)))
                .filter(this::hasDiscoverableLifecycleState)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found."));
        return buildEventPreview(event);
    }

    public ApiResponse<EventPreviewResponse> getHostEventPreview(Integer eventId) {
        eventPermissionService.requireManager(eventId);
        return buildEventPreview(eventId);
    }

    private ApiResponse<EventPreviewResponse> buildEventPreview(Integer eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found with ID: " + eventId));
        return buildEventPreview(event);
    }

    private ApiResponse<EventPreviewResponse> buildEventPreview(Event event) {
        Integer eventId = event.getId();
        // Sirf CREATOR, ADMIN, aur HOST roles ke members fetch honge
        List<EventMemberRole> allowedHostRoles = Arrays.asList(
                EventMemberRole.CREATOR,
                EventMemberRole.ADMIN
        );

        List<EventMember> members = eventMemberRepository.findByEventIdAndRoleIn(
                eventId,
                allowedHostRoles
        );

        List<EventPreviewResponse.HostPreview> hostPreviews = new ArrayList<>();

        for (EventMember member : members) {
            Integer userId = member.getId().getUserId();

            // Strictly using UserProfileRepository only for fullName and avatarUrl
            UserProfile profile = userProfileRepository.findById(userId).orElse(null);

            if (profile != null) {
                String fullName = profile.getFullName();
                String avatarUrl = profile.getAvatarUrl();
                String role = (member.getRole() != null) ? member.getRole().name() : "HOST";

                hostPreviews.add(EventPreviewResponse.HostPreview.builder()
                        .userId(userId)
                        .fullName(fullName)
                        .avatarUrl(avatarUrl)
                        .role(role)
                        .build());
            }
        }

        // Map previews may be requested without a session.
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String registrationStatus = null;
        if (authentication != null
                && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof User currentUser) {
            registrationStatus = eventRegistrationRepository
                    .findByEventIdAndUserId(eventId, currentUser.getId())
                    .map(registration -> registration.getStatus().name())
                    .orElse("NOT_REGISTERED");
        }

        boolean isReminderEnabled = false;
        Integer priority = 1;

        EventPreviewResponse preview = EventPreviewResponse.builder()
                .id(event.getId())
                .title(event.getTitle())
                .description(event.getDescription())
                .posterUrl(event.getPosters().stream()
                        .map(EventPoster::getPosterUrl)
                        .filter(url -> url != null && !url.isBlank())
                        .findFirst()
                        .orElse(null))
                .subtitle(getClubName(event.getClubId()))
                .registrationCount(Math.toIntExact(eventRegistrationRepository.countByEventId(eventId)))
                .categories(event.getCategories().stream()
                        .sorted(java.util.Comparator.comparing(EventCategory::getId))
                        .map(category -> EventPreviewResponse.CategoryPreview.builder()
                                .id(category.getId())
                                .name(category.getName())
                                .build())
                        .toList())
                .startTime(event.getStartTime())
                .endTime(event.getEndTime())
                .venue(event.getVenue())
                .registrationType(
                        event.getRegistrationType() != null
                                ? event.getRegistrationType()
                                : RegistrationType.NONE
                )
                .registrationLink(event.getRegistrationLink())
                .registrationStatus(registrationStatus)
                .isReminderEnabled(isReminderEnabled)
                .priority(priority)
                .hosts(hostPreviews)
                .build();

        return ApiResponse.success(
                preview,
                "Event preview fetched successfully."
        );
    }

    public ApiResponse<List<EventMarkerResponse>> getEventMarkers(Integer categoryId) {

        VisibilityContext context = visibilityContextResolver.resolveCurrentViewer();
        Specification<Event> specification = discoverableEventsTo(context);

        if (categoryId != null) {
            specification = specification.and((root, query, builder) -> {
                query.distinct(true);
                return builder.equal(root.join("categories").get("id"), categoryId);
            });
        }

        List<Event> events = eventRepository.findAll(specification).stream()
                .filter(this::hasDiscoverableLifecycleState)
                .toList();

        List<EventMarkerResponse> markers = events.stream()
                .filter(event ->
                        event.getLatitude() != null
                                && event.getLongitude() != null
                )
                .map(event -> EventMarkerResponse.builder()
                        .id(event.getId())
                        .title(event.getTitle())
                        .latitude(event.getLatitude())
                        .longitude(event.getLongitude())
                        .priority(1)
                        .build()
                )
                .toList();

        return ApiResponse.success(
                markers,
                "Event markers fetched successfully."
        );
    }

    private Specification<Event> discoverableEventsTo(VisibilityContext context) {
        return EventVisibilityQuerySpecifications.discoverableTo(context);
    }

    private boolean hasDiscoverableLifecycleState(Event event) {
        EventState state = eventMapper.resolveEventState(event);
        return state == EventState.UPCOMING || state == EventState.ONGOING;
    }

    private String getClubName(Integer clubId) {
        if (clubId == null) return null;
        return clubRepository.findById(clubId).map(club -> club.getName()).orElse(null);
    }
}

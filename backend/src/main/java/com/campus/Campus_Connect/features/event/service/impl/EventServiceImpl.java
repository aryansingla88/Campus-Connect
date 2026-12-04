package com.campus.Campus_Connect.features.event.service.impl;

import com.campus.Campus_Connect.common.exception.ResourceNotFoundException;
import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.common.security.SecurityUtils;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.dto.request.CreateEventRequest;
import com.campus.Campus_Connect.features.event.dto.request.UpdateEventRequest;
import com.campus.Campus_Connect.features.event.dto.response.EventResponse;
import com.campus.Campus_Connect.features.event.entity.*;
import com.campus.Campus_Connect.features.event.entity.enums.EventState;
import com.campus.Campus_Connect.features.event.entity.enums.EventMemberRole;
import com.campus.Campus_Connect.features.event.mapper.EventMapper;
import com.campus.Campus_Connect.features.event.repository.EventCategoryRepository;
import com.campus.Campus_Connect.features.event.repository.EventMemberRepository;
import com.campus.Campus_Connect.features.event.repository.EventRepository;
import com.campus.Campus_Connect.features.event.service.EventService;
import com.campus.Campus_Connect.features.event.security.EventPermissionService;
import com.campus.Campus_Connect.common.storage.MediaStorageService;
import com.campus.Campus_Connect.common.storage.MediaType;
import com.campus.Campus_Connect.features.honor.service.BadgeEvaluatorService;
import com.campus.Campus_Connect.features.honor.enums.StatisticType;
import com.campus.Campus_Connect.features.notification.service.NotificationService;
import com.campus.Campus_Connect.features.post.repository.PostRepository;
import com.campus.Campus_Connect.features.registration.entity.EventRegistration;
import com.campus.Campus_Connect.features.registration.entity.enums.RegistrationStatus;
import com.campus.Campus_Connect.features.registration.repository.EventRegistrationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EventServiceImpl implements EventService {

    private final EventRepository eventRepository;
    private final EventMapper eventMapper;
    private final EventMemberRepository eventMemberRepository;
    private final EventPermissionService permissionService;
    private final EventCategoryRepository eventCategoryRepository;
    private final BadgeEvaluatorService badgeEvaluatorService;
    private final MediaStorageService mediaStorageService;
    private final NotificationService notificationService;
    private final PostRepository postRepository;
    private final EventRegistrationRepository registrationRepository;

    @Override
    @Transactional
    public ApiResponse<List<EventResponse>> getMyEvents() {

        List<EventResponse> events =
                toEventResponses(findCurrentUserCreatedEvents());

        return ApiResponse.success(
                events,
                "My events fetched successfully."
        );
    }

    @Override
    @Transactional
    public ApiResponse<List<EventResponse>> getMyEventsAvailableForPost() {
        List<Event> events = findCurrentUserCreatedEvents().stream()
                .map(this::refreshEventState)
                .filter(event -> event.getEventState() != EventState.COMPLETED)
                .filter(event -> event.getVisibilityType() == null)
                .filter(event -> !postRepository.existsByEventIdAndDeletedAtIsNull(event.getId()))
                .toList();

        return ApiResponse.success(
                toEventResponses(events),
                "Events available for posts fetched successfully."
        );
    }

    private List<Event> findCurrentUserCreatedEvents() {
        User currentUser = SecurityUtils.getCurrentUser();
        return eventMemberRepository.findMyEvents(currentUser.getId());
    }

    private List<EventResponse> toEventResponses(List<Event> events) {
        return events.stream()
                .map(this::refreshEventState)
                .map(eventMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public ApiResponse<List<EventResponse>> getSharedEvents() {

        User currentUser = SecurityUtils.getCurrentUser();

        List<EventResponse> events =
                eventMemberRepository
                        .findSharedEvents(currentUser.getId())
                        .stream()
                        .map(this::refreshEventState)
                        .map(eventMapper::toResponse)
                        .toList();

        return ApiResponse.success(
                events,
                "Shared events fetched successfully."
        );
    }

    private Event refreshEventState(Event event) {
        if (event.getEndTime() == null) {
            event.setEndTime(eventMapper.effectiveEndTime(event));
        }
        event.setEventState(eventMapper.resolveEventState(event));
        return event;
    }

    @Override
    @Transactional
    public ApiResponse<EventResponse> createEvent(
            CreateEventRequest request,
            MultipartFile poster
    ) {

        User creator = SecurityUtils.getCurrentUser();

        EventVisibilityNormalizer.NormalizedVisibility visibility = EventVisibilityNormalizer.normalize(
                request.getVisibilityType(),
                request.getVisibilityValue()
        );

        Event event =
                eventMapper.toEntity(
                        request,
                        creator,
                        visibility
                );

        EventCategory category =
                eventCategoryRepository.findById(request.getCategoryId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Event category not found."
                                ));

        event.getCategories().add(category);

        if (poster != null && !poster.isEmpty()) {

            String posterUrl =
                    mediaStorageService.store(
                            poster,
                            MediaType.EVENT_POSTER
                    );

            EventPoster eventPoster = EventPoster.builder()
                    .event(event)
                    .posterUrl(posterUrl)
                    .uploadedAt(Instant.now())
                    .build();

            event.getPosters().add(eventPoster);
        }

        event = eventRepository.save(event);

        notificationService.notifyEventCreated(event);

        EventMember creatorMember =
                EventMember.builder()
                        .id(
                                new EventMemberId(
                                        event.getId(),
                                        creator.getId()
                                )
                        )
                        .event(event)
                        .user(creator)
                        .role(EventMemberRole.CREATOR)
                        .build();

        eventMemberRepository.save(creatorMember);

        return ApiResponse.success(
                eventMapper.toResponse(event),
                "Event created successfully."
        );
    }


    @Override
    @Transactional
    public ApiResponse<EventResponse> updateEvent(
            Integer eventId,
            UpdateEventRequest request,
            MultipartFile poster
    ) {

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Event not found."));

        permissionService.requireManager(eventId);

        boolean visibilitySpecified = Boolean.TRUE.equals(request.getVisibilitySpecified())
                || request.getVisibilityType() != null
                || request.getVisibilityValue() != null;
        EventVisibilityNormalizer.NormalizedVisibility visibility = visibilitySpecified
                ? EventVisibilityNormalizer.normalize(request.getVisibilityType(), request.getVisibilityValue())
                : null;

        eventMapper.updateEntity(
                event,
                request
        );

        if (request.getCategoryId() != null) {
            EventCategory category = eventCategoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Event category not found."));
            event.getCategories().clear();
            event.getCategories().add(category);
        }

        if (visibilitySpecified) {
            event.setVisibilityType(visibility.type());
            event.setVisibilityValue(visibility.value());
        }

        if (poster != null && !poster.isEmpty()) {

            if (event.getPosters() != null && !event.getPosters().isEmpty()) {

                EventPoster oldPoster =
                        event.getPosters().get(0);

                mediaStorageService.delete(
                        oldPoster.getPosterUrl()
                );

                event.getPosters().remove(oldPoster);
            }

            String posterUrl =
                    mediaStorageService.store(
                            poster,
                            MediaType.EVENT_POSTER
                    );

            EventPoster newPoster =
                    EventPoster.builder()
                            .event(event)
                            .posterUrl(posterUrl)
                            .uploadedAt(Instant.now())
                            .build();

            event.getPosters().add(newPoster);
        }

        event = eventRepository.saveAndFlush(event);

        if (event.getCreator() != null) {
            badgeEvaluatorService.evaluateCurrentStatistic(event.getCreator().getId(), StatisticType.HOSTED_EVENTS);
        }

        return ApiResponse.success(
                eventMapper.toResponse(event),
                "Event updated successfully."
        );
    }


    @Override
    @Transactional
    public ApiResponse<Void> deleteEvent(
            Integer eventId
    ) {

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Event not found."));

        permissionService.requireCreator(eventId);

        Integer creatorId = event.getCreator() == null ? null : event.getCreator().getId();
        List<Integer> confirmedRegistrantIds = registrationRepository.findByEventIdAndStatus(
                        eventId, RegistrationStatus.CONFIRMED).stream()
                .map(EventRegistration::getUser)
                .filter(java.util.Objects::nonNull)
                .map(User::getId)
                .distinct()
                .toList();

        eventRepository.delete(event);

        if (creatorId != null) {
            badgeEvaluatorService.evaluateCurrentStatistic(creatorId, StatisticType.HOSTED_EVENTS);
        }
        confirmedRegistrantIds.forEach(userId ->
                badgeEvaluatorService.evaluateCurrentStatistic(userId, StatisticType.EVENTS_REGISTERED));

        return ApiResponse.success(
                null,
                "Event deleted successfully."
        );
    }
}

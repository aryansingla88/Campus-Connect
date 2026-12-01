package com.campus.Campus_Connect.features.event.service.impl;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.dto.response.EventResponse;
import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.entity.enums.ApprovalStatus;
import com.campus.Campus_Connect.features.event.entity.enums.EventState;
import com.campus.Campus_Connect.features.event.entity.enums.RegistrationType;
import com.campus.Campus_Connect.features.event.entity.enums.VisibilityType;
import com.campus.Campus_Connect.features.event.mapper.EventMapper;
import com.campus.Campus_Connect.features.event.repository.EventMemberRepository;
import com.campus.Campus_Connect.features.post.repository.PostRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventServiceImplAvailableForPostTest {

    private static final int CREATOR_ID = 42;
    private final List<Integer> ownershipLookups = new ArrayList<>();
    private final List<Integer> postLookups = new ArrayList<>();
    private final List<Event> creatorEvents = List.of(
            event(1, VisibilityType.PUBLIC),
            event(2, VisibilityType.PUBLIC),
            event(3, VisibilityType.CONNECTIONS),
            event(4, VisibilityType.PUBLIC),
            event(5, null)
    );
    private final Set<Integer> eventsWithNonDeletedPosts = Set.of(2);
    private EventServiceImpl eventService;

    @BeforeEach
    void setUp() {
        User creator = User.builder().id(CREATOR_ID).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(creator, "test")
        );

        EventMemberRepository eventMemberRepository = proxy(
                EventMemberRepository.class,
                (methodName, args) -> {
                    if ("findMyEvents".equals(methodName)) {
                        ownershipLookups.add((Integer) args[0]);
                        return creatorEvents;
                    }
                    throw new UnsupportedOperationException(methodName);
                }
        );
        PostRepository postRepository = proxy(
                PostRepository.class,
                (methodName, args) -> {
                    if ("existsByEventIdAndDeletedAtIsNull".equals(methodName)) {
                        Integer eventId = (Integer) args[0];
                        postLookups.add(eventId);
                        return eventsWithNonDeletedPosts.contains(eventId);
                    }
                    throw new UnsupportedOperationException(methodName);
                }
        );

        eventService = new EventServiceImpl(
                null,
                new EventMapper(),
                eventMemberRepository,
                null,
                null,
                null,
                null,
                null,
                postRepository,
                null
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void availableForPostIncludesOnlyEventsWithoutVisibilityTypeOrActivePosts() {
        ApiResponse<List<EventResponse>> response = eventService.getMyEventsAvailableForPost();

        assertTrue(response.isSuccess());
        assertEquals(List.of(5), eventIds(response));
        assertEquals(List.of(CREATOR_ID), ownershipLookups);
        assertEquals(List.of(5), postLookups);
    }

    @Test
    void mineStillReturnsAllCreatorEventsWithoutCheckingPosts() {
        ApiResponse<List<EventResponse>> response = eventService.getMyEvents();

        assertTrue(response.isSuccess());
        assertEquals(List.of(1, 2, 3, 4, 5), eventIds(response));
        assertEquals(List.of(CREATOR_ID), ownershipLookups);
        assertTrue(postLookups.isEmpty());
    }

    private static List<Integer> eventIds(ApiResponse<List<EventResponse>> response) {
        return response.getData().stream().map(EventResponse::getId).toList();
    }

    private static Event event(int id, VisibilityType visibilityType) {
        return Event.builder()
                .id(id)
                .creator(User.builder().id(CREATOR_ID).build())
                .title("Event " + id)
                .latitude(0.0)
                .longitude(0.0)
                .startTime(Instant.parse("2027-01-01T10:00:00Z"))
                .eventState(EventState.UPCOMING)
                .approvalStatus(ApprovalStatus.PENDING)
                .visibilityType(visibilityType)
                .registrationType(RegistrationType.NONE)
                .categories(new HashSet<>())
                .build();
    }

    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        Object proxy = Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class<?>[]{type},
                (ignored, method, args) -> handler.invoke(method.getName(), args)
        );
        return type.cast(proxy);
    }

    @FunctionalInterface
    private interface InvocationHandler {
        Object invoke(String methodName, Object[] args);
    }
}

package com.campus.Campus_Connect.features.event.service.impl;

import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.dto.request.UpdateEventRequest;
import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.entity.enums.ApprovalStatus;
import com.campus.Campus_Connect.features.event.entity.enums.EventState;
import com.campus.Campus_Connect.features.event.entity.enums.RegistrationType;
import com.campus.Campus_Connect.features.event.entity.enums.VisibilityType;
import com.campus.Campus_Connect.features.event.mapper.EventMapper;
import com.campus.Campus_Connect.features.event.entity.EventMember;
import com.campus.Campus_Connect.features.event.entity.enums.EventMemberRole;
import com.campus.Campus_Connect.features.event.repository.EventMemberRepository;
import com.campus.Campus_Connect.features.event.repository.EventRepository;
import com.campus.Campus_Connect.features.event.security.EventPermissionService;
import com.campus.Campus_Connect.features.honor.service.BadgeEvaluatorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EventServiceImplVisibilityUpdateTest {

    private Event event;
    private EventServiceImpl service;

    @BeforeEach
    void setUp() {
        User creator = User.builder().id(42).username("creator").build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(creator, "test")
        );
        event = Event.builder()
                .id(9)
                .creator(User.builder().id(42).username("creator").build())
                .title("Event")
                .startTime(Instant.parse("2030-01-01T10:00:00Z"))
                .registrationType(RegistrationType.NONE)
                .approvalStatus(ApprovalStatus.PENDING)
                .eventState(EventState.UPCOMING)
                .visibilityType(VisibilityType.CLUB)
                .visibilityValue("5")
                .categories(new HashSet<>())
                .posters(new ArrayList<>())
                .build();

        EventRepository eventRepository = proxy(EventRepository.class, (name, args) -> switch (name) {
            case "findById" -> Optional.of(event);
            case "save", "saveAndFlush" -> args[0];
            default -> throw new UnsupportedOperationException(name);
        });
        EventMemberRepository members = proxy(EventMemberRepository.class, (name, args) -> {
            if ("findByEventIdAndUserId".equals(name)) {
                return Optional.of(EventMember.builder().role(EventMemberRole.CREATOR).build());
            }
            throw new UnsupportedOperationException(name);
        });
        EventPermissionService permissions = new EventPermissionService(members, null);
        service = new EventServiceImpl(eventRepository, new EventMapper(), members, permissions,
                null, org.mockito.Mockito.mock(BadgeEvaluatorService.class), null, null, null, null);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void connectionsUpdateClearsPreviousValueAndPublicUpdateClearsBothFields() {
        service.updateEvent(9, UpdateEventRequest.builder()
                .visibilitySpecified(true)
                .visibilityType(" CONNECTIONS ")
                .build(), null);
        assertEquals(VisibilityType.CONNECTIONS, event.getVisibilityType());
        assertNull(event.getVisibilityValue());

        service.updateEvent(9, UpdateEventRequest.builder()
                .visibilitySpecified(true)
                .visibilityType("PUBLIC")
                .build(), null);
        assertNull(event.getVisibilityType());
        assertNull(event.getVisibilityValue());
    }

    @Test
    void valueBearingUpdateCanonicalizesNewValueAndUnspecifiedVisibilityIsPreserved() {
        service.updateEvent(9, UpdateEventRequest.builder()
                .visibilitySpecified(true)
                .visibilityType("HOSTEL")
                .visibilityValue(" 0008 ")
                .build(), null);
        assertEquals(VisibilityType.HOSTEL, event.getVisibilityType());
        assertEquals("8", event.getVisibilityValue());

        service.updateEvent(9, UpdateEventRequest.builder()
                .description("Partial update")
                .build(), null);
        assertEquals(VisibilityType.HOSTEL, event.getVisibilityType());
        assertEquals("8", event.getVisibilityValue());
        assertEquals("Partial update", event.getDescription());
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

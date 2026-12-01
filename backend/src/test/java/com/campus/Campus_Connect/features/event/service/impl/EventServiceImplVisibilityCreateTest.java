package com.campus.Campus_Connect.features.event.service.impl;

import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.dto.request.CreateEventRequest;
import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.entity.EventCategory;
import com.campus.Campus_Connect.features.event.entity.EventMember;
import com.campus.Campus_Connect.features.event.entity.enums.EventMemberRole;
import com.campus.Campus_Connect.features.event.entity.enums.RegistrationType;
import com.campus.Campus_Connect.features.event.mapper.EventMapper;
import com.campus.Campus_Connect.features.event.repository.EventCategoryRepository;
import com.campus.Campus_Connect.features.event.repository.EventMemberRepository;
import com.campus.Campus_Connect.features.event.repository.EventRepository;
import com.campus.Campus_Connect.features.honor.enums.StatisticType;
import com.campus.Campus_Connect.features.honor.service.BadgeEvaluatorService;
import com.campus.Campus_Connect.features.notification.service.NotificationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertNull;

class EventServiceImplVisibilityCreateTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createPersistsPublicAsNullColumns() {
        User creator = User.builder().id(42).username("creator").build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(creator, "test")
        );
        AtomicReference<Event> savedEvent = new AtomicReference<>();

        EventRepository events = proxy(EventRepository.class, (name, args) -> {
            if ("save".equals(name)) {
                Event saved = (Event) args[0];
                saved.setId(11);
                savedEvent.set(saved);
                return saved;
            }
            throw new UnsupportedOperationException(name);
        });
        EventCategory category = EventCategory.builder().id(3).name("Talk").build();
        EventCategoryRepository categories = proxy(EventCategoryRepository.class,
                (name, args) -> "findById".equals(name) ? Optional.of(category) : unexpected(name));
        EventMemberRepository members = proxy(EventMemberRepository.class, (name, args) -> switch (name) {
            case "save" -> args[0];
            case "countByUser_IdAndRole" -> 0L;
            default -> throw new UnsupportedOperationException(name);
        });
        NotificationService notifications = new NotificationService(null, null, null, null, null) {
            @Override
            public void notifyEventCreated(Event event) { }
        };
        BadgeEvaluatorService badges = new BadgeEvaluatorService(null, null, null, null, null, null, null, null, null) {
            @Override
            public void evaluateBadges(Integer userId, StatisticType statisticType, int currentValue) { }
            @Override
            public void evaluateCurrentStatistic(Integer userId, StatisticType statisticType) { }
        };
        EventServiceImpl service = new EventServiceImpl(
                events, new EventMapper(), members, null, categories, badges, null, notifications, null, null);

        service.createEvent(CreateEventRequest.builder()
                .title("Event")
                .description("Description")
                .latitude(0.0)
                .longitude(0.0)
                .startTime(Instant.parse("2027-01-01T10:00:00Z"))
                .visibilityType(" PUBLIC ")
                .visibilityValue(null)
                .registrationType(RegistrationType.NONE)
                .priority(1)
                .categoryId(3)
                .build(), null);

        assertNull(savedEvent.get().getVisibilityType());
        assertNull(savedEvent.get().getVisibilityValue());
    }

    private static Object unexpected(String methodName) {
        throw new UnsupportedOperationException(methodName);
    }

    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        Object proxy = Proxy.newProxyInstance(
                type.getClassLoader(), new Class<?>[]{type},
                (ignored, method, args) -> handler.invoke(method.getName(), args));
        return type.cast(proxy);
    }

    @FunctionalInterface
    private interface InvocationHandler {
        Object invoke(String methodName, Object[] args);
    }
}

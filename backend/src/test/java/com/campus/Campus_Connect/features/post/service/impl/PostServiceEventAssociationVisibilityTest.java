package com.campus.Campus_Connect.features.post.service.impl;

import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.entity.EventCategory;
import com.campus.Campus_Connect.features.event.entity.enums.VisibilityType;
import com.campus.Campus_Connect.features.event.repository.EventCategoryRepository;
import com.campus.Campus_Connect.features.post.dto.request.CreatePostRequest;
import com.campus.Campus_Connect.features.post.dto.response.PostResponse;
import com.campus.Campus_Connect.features.post.entity.Post;
import com.campus.Campus_Connect.features.post.mapper.PostMapper;
import com.campus.Campus_Connect.features.post.repository.CommentRepository;
import com.campus.Campus_Connect.features.post.repository.PostRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import com.campus.Campus_Connect.features.post.repository.PostTagRepository;
import com.campus.Campus_Connect.features.post.repository.PostVoteRepository;
import com.campus.Campus_Connect.features.club.repository.ClubRepository;
import com.campus.Campus_Connect.features.post.security.PostVisibilityAccessService;
import java.time.Instant;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PostServiceEventAssociationVisibilityTest {

    private static final int CREATOR_ID = 42;
    private Event selectedEvent;
    private PostServiceImpl postService;

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        User creator = User.builder().id(CREATOR_ID).username("creator").build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(creator, "test")
        );

        selectedEvent = Event.builder()
                .id(7)
                .creator(creator)
                .title("Campus Event")
                .startTime(Instant.parse("2030-01-01T10:00:00Z"))
                .visibilityType(null)
                .categories(new HashSet<>())
                .build();

        EventCategory category = EventCategory.builder().id(3).name("Workshop").build();
        EventCategoryRepository categoryRepository = proxy(
                EventCategoryRepository.class,
                (methodName, args) -> "findById".equals(methodName)
                        ? Optional.of(category)
                        : throwUnexpected(methodName)
        );
        PostRepository postRepository = proxy(
                PostRepository.class,
                (methodName, args) -> switch (methodName) {
                    case "existsByEventIdAndDeletedAtIsNull" -> false;
                    case "save" -> args[0];
                    default -> throwUnexpected(methodName);
                }
        );
        CommentRepository commentRepository = proxy(
                CommentRepository.class,
                (methodName, args) -> "countByPost".equals(methodName)
                        ? 0L
                        : throwUnexpected(methodName)
        );

        postService = new PostServiceImpl(
                null,                  // MediaStorageService
                postRepository,        // PostRepository
                null,                  // PostTagRepository
                commentRepository,     // CommentRepository
                null,                  // PostVoteRepository
                categoryRepository,    // EventCategoryRepository
                new com.campus.Campus_Connect.features.event.mapper.EventMapper(), // EventMapper
                null,                  // ClubRepository
                new PostMapper(),      // PostMapper
                null,                  // PostVisibilityAccessService
                new com.campus.Campus_Connect.features.honor.service.BadgeEvaluatorService(
                        null, null, null, null, null, null, null, null, null
                ) {
                    @Override
                    public void evaluateCurrentStatistic(
                            Integer userId,
                            com.campus.Campus_Connect.features.honor.enums.StatisticType statisticType
                    ) {}
                }
        );
        EntityManager entityManager = proxy(
                EntityManager.class,
                (methodName, args) -> "find".equals(methodName)
                        ? selectedEvent
                        : throwUnexpected(methodName)
        );
        Field entityManagerField = PostServiceImpl.class.getDeclaredField("entityManager");
        entityManagerField.setAccessible(true);
        entityManagerField.set(postService, entityManager);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void eventWithoutVisibilityTypeCanBeAssociatedThroughPostCreation() {
        PostResponse response = postService.createPost(createEventPostRequest());

        assertEquals(7, response.getEventId());
        assertEquals("EVENTS", response.getPostType());
    }

    @Test
    void explicitPublicVisibilityIsRejectedByPostCreation() {
        selectedEvent.setVisibilityType(VisibilityType.PUBLIC);

        assertThrows(
                com.campus.Campus_Connect.common.exception.BadRequestException.class,
                () -> postService.createPost(createEventPostRequest())
        );
    }

    @Test
    void restrictedEventAssociationIsRejectedByPostCreation() {
        selectedEvent.setVisibilityType(VisibilityType.CONNECTIONS);

        assertThrows(
                com.campus.Campus_Connect.common.exception.BadRequestException.class,
                () -> postService.createPost(createEventPostRequest())
        );
    }

    private static CreatePostRequest createEventPostRequest() {
        return CreatePostRequest.builder()
                .title("Campus Event")
                .body("Event details")
                .eventId(7)
                .eventCategoryId(3)
                .build();
    }

    private static Object throwUnexpected(String methodName) {
        throw new UnsupportedOperationException(methodName);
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

package com.campus.Campus_Connect.features.event.mapper;

import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.dto.request.CreateEventRequest;
import com.campus.Campus_Connect.features.event.entity.enums.ApprovalStatus;
import com.campus.Campus_Connect.features.event.entity.enums.RegistrationType;
import com.campus.Campus_Connect.features.event.service.impl.EventVisibilityNormalizer;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EventMapperVisibilityTest {

    private final EventMapper mapper = new EventMapper();

    @Test
    void createEntityUsesNormalizedPublicRepresentation() {
        var visibility = EventVisibilityNormalizer.normalize(" public ", null);
        var event = mapper.toEntity(request("PUBLIC", null), User.builder().id(42).build(), visibility);

        assertNull(event.getVisibilityType());
        assertNull(event.getVisibilityValue());
    }

    @Test
    void createEntityUsesCanonicalRestrictedRepresentation() {
        var visibility = EventVisibilityNormalizer.normalize(" club ", " 0012 ");
        var event = mapper.toEntity(request("club", "0012"), User.builder().id(42).build(), visibility);

        assertEquals("CLUB", event.getVisibilityType().name());
        assertEquals("12", event.getVisibilityValue());
    }

    private static CreateEventRequest request(String type, String value) {
        return CreateEventRequest.builder()
                .title("Test event")
                .startTime(Instant.parse("2027-01-01T10:00:00Z"))
                .visibilityType(type)
                .visibilityValue(value)
                .registrationType(RegistrationType.NONE)
                .priority(1)
                .build();
    }

    @Test
    void onlyInAppRegistrationStartsPending() {
        var creator = User.builder().id(42).build();

        var inApp = mapper.toEntity(
                request(RegistrationType.THROUGH_APP),
                creator,
                EventVisibilityNormalizer.normalize("PUBLIC", null)
        );

        var throughLink = mapper.toEntity(
                request(RegistrationType.THROUGH_LINK),
                creator,
                EventVisibilityNormalizer.normalize("PUBLIC", null)
        );

        var noRegistration = mapper.toEntity(
                request(RegistrationType.NONE),
                creator,
                EventVisibilityNormalizer.normalize("PUBLIC", null)
        );

        assertEquals(ApprovalStatus.PENDING, inApp.getApprovalStatus());
        assertEquals(ApprovalStatus.VERIFIED, throughLink.getApprovalStatus());
        assertEquals(ApprovalStatus.VERIFIED, noRegistration.getApprovalStatus());
    }

    private static CreateEventRequest request(RegistrationType type) {
        return CreateEventRequest.builder()
                .title("Test event")
                .startTime(Instant.parse("2027-01-01T10:00:00Z"))
                .registrationType(type)
                .priority(1)
                .build();
    }
}

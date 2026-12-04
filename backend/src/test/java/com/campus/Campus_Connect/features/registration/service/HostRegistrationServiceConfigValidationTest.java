package com.campus.Campus_Connect.features.registration.service;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.repository.EventRepository;
import com.campus.Campus_Connect.features.event.repository.EventTeamRepository;
import com.campus.Campus_Connect.features.honor.service.BadgeEvaluatorService;
import com.campus.Campus_Connect.features.registration.dto.request.RegistrationConfigRequest;
import com.campus.Campus_Connect.features.registration.dto.response.RegistrationConfigResponse;
import com.campus.Campus_Connect.features.registration.entity.RegistrationConfig;
import com.campus.Campus_Connect.features.registration.repository.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HostRegistrationServiceConfigValidationTest {

    private static final int EVENT_ID = 3;

    @Mock private EventRepository eventRepository;
    @Mock private EventTeamRepository teamRepository;
    @Mock private RegistrationConfigRepository configRepository;
    @Mock private EventRegistrationRepository registrationRepository;
    @Mock private RegistrationAnswerRepository answerRepository;
    @Mock private RegistrationFieldRepository fieldRepository;
    @Mock private RegistrationFieldOptionRepository optionRepository;
    @Mock private BadgeEvaluatorService badgeEvaluatorService;

    @InjectMocks private HostRegistrationService service;

    private Event event;

    @BeforeEach
    void setUp() {
        User organizer = User.builder().id(7).build();
        event = Event.builder().id(EVENT_ID).creator(organizer).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(organizer, "test"));
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createRejectsNullRequestWithoutSaving() {
        ApiResponse<RegistrationConfigResponse> response =
                service.createRegistrationConfig(EVENT_ID, null);

        assertFalse(response.isSuccess());
        assertEquals("Registration configuration is required.", response.getMessage());
        verify(configRepository, never()).save(any());
    }

    @Test
    void updateRejectsNullRequestWithoutSaving() {
        ApiResponse<RegistrationConfigResponse> response =
                service.updateRegistrationConfig(EVENT_ID, null);

        assertFalse(response.isSuccess());
        verify(configRepository, never()).save(any());
    }

    @Test
    void rejectsMinimumTeamSizeBelowOne() {
        assertRejected(request(0, 4, null, null));
    }

    @Test
    void rejectsMaximumTeamSizeBelowMinimum() {
        assertRejected(request(3, 2, null, null));
    }

    @Test
    void rejectsEndTimestampEqualToStartTimestamp() {
        Instant start = Instant.parse("2026-12-04T10:00:00Z");
        assertRejected(request(1, 5, start, start));
    }

    @Test
    void rejectsEndTimestampBeforeStartTimestamp() {
        Instant start = Instant.parse("2026-12-04T10:00:00Z");
        Instant end = Instant.parse("2026-12-04T09:59:59Z");
        assertRejected(request(1, 5, start, end));
    }

    @Test
    void acceptsIndividualRegistrationAndOptionalDates() {
        when(configRepository.findByEventId(EVENT_ID)).thenReturn(Optional.empty());
        when(configRepository.save(any(RegistrationConfig.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ApiResponse<RegistrationConfigResponse> response = service.createRegistrationConfig(
                EVENT_ID, request(1, 1, null, null));

        assertTrue(response.isSuccess());
        assertEquals(1, response.getData().getMinTeamMembers());
        assertEquals(1, response.getData().getMaxTeamMembers());
        verify(configRepository).save(any(RegistrationConfig.class));
    }

    @Test
    void acceptsTeamConfigurationWithEndAfterStart() {
        Instant start = Instant.parse("2026-12-04T10:00:00Z");
        Instant end = Instant.parse("2026-12-05T10:00:00Z");
        when(configRepository.findByEventId(EVENT_ID)).thenReturn(Optional.empty());
        when(configRepository.save(any(RegistrationConfig.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ApiResponse<RegistrationConfigResponse> response = service.createRegistrationConfig(
                EVENT_ID, request(2, 6, start, end));

        assertTrue(response.isSuccess());
        assertEquals(2, response.getData().getMinTeamMembers());
        assertEquals(6, response.getData().getMaxTeamMembers());
        verify(configRepository).save(any(RegistrationConfig.class));
    }

    private void assertRejected(RegistrationConfigRequest request) {
        ApiResponse<RegistrationConfigResponse> response =
                service.createRegistrationConfig(EVENT_ID, request);

        assertFalse(response.isSuccess());
        verify(configRepository, never()).save(any());
    }

    private RegistrationConfigRequest request(
            Integer min, Integer max, Instant registrationStart, Instant registrationEnd) {
        return RegistrationConfigRequest.builder()
                .minTeamMembers(min)
                .maxTeamMembers(max)
                .quickFieldMask(0L)
                .registrationCreatedAt(registrationStart)
                .registrationEndAt(registrationEnd)
                .build();
    }
}

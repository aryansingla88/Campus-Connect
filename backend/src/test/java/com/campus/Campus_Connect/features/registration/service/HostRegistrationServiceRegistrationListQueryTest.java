package com.campus.Campus_Connect.features.registration.service;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.entity.EventTeam;
import com.campus.Campus_Connect.features.event.repository.EventRepository;
import com.campus.Campus_Connect.features.event.repository.EventTeamRepository;
import com.campus.Campus_Connect.features.honor.service.BadgeEvaluatorService;
import com.campus.Campus_Connect.features.registration.dto.response.RegistrationShortResponse;
import com.campus.Campus_Connect.features.registration.entity.EventRegistration;
import com.campus.Campus_Connect.features.registration.entity.enums.RegistrationStatus;
import com.campus.Campus_Connect.features.registration.repository.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HostRegistrationServiceRegistrationListQueryTest {

    private static final Integer EVENT_ID = 41;

    @Mock private EventRepository eventRepository;
    @Mock private EventTeamRepository teamRepository;
    @Mock private RegistrationConfigRepository configRepository;
    @Mock private EventRegistrationRepository registrationRepository;
    @Mock private RegistrationAnswerRepository answerRepository;
    @Mock private RegistrationFieldRepository fieldRepository;
    @Mock private RegistrationFieldOptionRepository optionRepository;
    @Mock private BadgeEvaluatorService badgeEvaluatorService;

    @InjectMocks private HostRegistrationService service;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void loadsLeaderRegistrationsAndTeamCountsInBatches() {
        User organizer = User.builder().id(7).username("organizer").build();
        User leader = User.builder().id(11).username("leader").email("leader@example.com").build();
        Event event = Event.builder().id(EVENT_ID).creator(organizer).build();
        EventTeam team = EventTeam.builder()
                .id(51).event(event).teamName("Team One").leader(leader).build();
        EventRegistration leaderRegistration = EventRegistration.builder()
                .id(61).event(event).user(leader).team(team)
                .status(RegistrationStatus.CONFIRMED).build();
        authenticate(organizer);

        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(teamRepository.findAllByEvent_Id(EVENT_ID)).thenReturn(List.of(team));
        when(registrationRepository.findByEventIdAndUserIdIn(EVENT_ID, List.of(11)))
                .thenReturn(List.of(leaderRegistration));
        when(registrationRepository.countRegistrationsByTeamIds(EVENT_ID, List.of(51), RegistrationStatus.HOST_VISIBLE))
                .thenReturn(List.<Object[]>of(new Object[]{51, 3L}));
        when(registrationRepository.findShortRegistrations(EVENT_ID, RegistrationStatus.HOST_VISIBLE))
                .thenReturn(List.of(leaderRegistration));

        ApiResponse<List<RegistrationShortResponse>> response =
                service.getEventRegistrations(EVENT_ID);

        assertTrue(response.isSuccess());
        assertEquals(1, response.getData().size());
        assertEquals("TEAM", response.getData().get(0).getType());
        assertEquals("Team One", response.getData().get(0).getName());
        assertEquals(3, response.getData().get(0).getTeamCount());

        verify(registrationRepository, times(1))
                .findByEventIdAndUserIdIn(EVENT_ID, List.of(11));
        verify(registrationRepository, times(1))
                .countRegistrationsByTeamIds(EVENT_ID, List.of(51), RegistrationStatus.HOST_VISIBLE);
        verify(registrationRepository, never()).findByEventIdAndUserId(anyInt(), anyInt());
        verify(registrationRepository, never()).countByEventIdAndTeamId(anyInt(), anyInt());
    }

    @Test
    void rejectsTeamWithMissingLeaderWithoutDereferencingNullOrQueryingPerTeam() {
        User organizer = User.builder().id(7).username("organizer").build();
        Event event = Event.builder().id(EVENT_ID).creator(organizer).build();
        EventTeam malformedTeam = EventTeam.builder()
                .id(52).event(event).teamName("Broken Team").leader(null).build();
        authenticate(organizer);

        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(teamRepository.findAllByEvent_Id(EVENT_ID)).thenReturn(List.of(malformedTeam));

        ApiResponse<List<RegistrationShortResponse>> response =
                service.getEventRegistrations(EVENT_ID);

        assertFalse(response.isSuccess());
        assertTrue(response.getMessage().contains("Team ID: 52"));
        verify(registrationRepository, never()).findByEventIdAndUserId(anyInt(), anyInt());
        verify(registrationRepository, never()).findShortRegistrations(anyInt(), anyCollection());
    }

    @Test
    void rejectsLeaderRegistrationAttachedToDifferentTeam() {
        User organizer = User.builder().id(7).username("organizer").build();
        User leader = User.builder().id(11).username("leader").build();
        Event event = Event.builder().id(EVENT_ID).creator(organizer).build();
        EventTeam expectedTeam = EventTeam.builder()
                .id(51).event(event).teamName("Expected").leader(leader).build();
        EventTeam otherTeam = EventTeam.builder()
                .id(52).event(event).teamName("Other").leader(leader).build();
        EventRegistration wrongRegistration = EventRegistration.builder()
                .id(61).event(event).user(leader).team(otherTeam)
                .status(RegistrationStatus.CONFIRMED).build();
        authenticate(organizer);

        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(teamRepository.findAllByEvent_Id(EVENT_ID)).thenReturn(List.of(expectedTeam));
        when(registrationRepository.findByEventIdAndUserIdIn(EVENT_ID, List.of(11)))
                .thenReturn(List.of(wrongRegistration));

        ApiResponse<List<RegistrationShortResponse>> response =
                service.getEventRegistrations(EVENT_ID);

        assertFalse(response.isSuccess());
        assertTrue(response.getMessage().contains("Team ID: 51"));
        verify(registrationRepository, never()).countRegistrationsByTeamIds(anyInt(), anyList(), anyCollection());
        verify(registrationRepository, never()).findShortRegistrations(anyInt(), anyCollection());
    }

    private static void authenticate(User user) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, "test"));
    }
}

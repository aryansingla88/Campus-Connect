package com.campus.Campus_Connect.features.registration.service;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.entity.EventTeam;
import com.campus.Campus_Connect.features.event.repository.EventRepository;
import com.campus.Campus_Connect.features.event.repository.EventTeamRepository;
import com.campus.Campus_Connect.features.honor.service.BadgeEvaluatorService;
import com.campus.Campus_Connect.features.registration.dto.response.RegistrationDetailResponse;
import com.campus.Campus_Connect.features.registration.entity.*;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HostRegistrationServiceTeamDetailIntegrityTest {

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
    void returnsLeaderFirstAndUsesLeaderRegistrationForSharedAnswers() {
        User organizer = User.builder().id(7).username("organizer").build();
        User leader = User.builder().id(11).username("leader").build();
        User member = User.builder().id(12).username("member").build();
        Event event = Event.builder().id(EVENT_ID).creator(organizer).build();
        EventTeam team = EventTeam.builder()
                .id(51).event(event).teamName("Team One").leader(leader).build();

        EventRegistration memberRegistration = EventRegistration.builder()
                .id(62).event(event).user(member).team(team)
                .status(RegistrationStatus.CONFIRMED).build();
        EventRegistration leaderRegistration = EventRegistration.builder()
                .id(61).event(event).user(leader).team(team)
                .status(RegistrationStatus.CONFIRMED).build();

        RegistrationField sharedField = RegistrationField.builder()
                .id(91).event(event).fieldLabel("Project").fieldType("TEXT")
                .individual(false).required(false).fieldOrder(0).build();

        RegistrationAnswer leaderAnswer = RegistrationAnswer.builder()
                .id(new RegistrationAnswerId(61, 91))
                .registration(leaderRegistration).field(sharedField)
                .answer("Leader's shared answer").build();
        RegistrationAnswer memberAnswer = RegistrationAnswer.builder()
                .id(new RegistrationAnswerId(62, 91))
                .registration(memberRegistration).field(sharedField)
                .answer("Member's unrelated answer").build();

        authenticate(organizer);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(registrationRepository.findDetailByIdAndEventId(62, EVENT_ID))
                .thenReturn(Optional.of(memberRegistration));
        // Deliberately return the member before the leader to verify ordering.
        when(registrationRepository.findTeamMembersWithDetails(EVENT_ID, 51))
                .thenReturn(List.of(memberRegistration, leaderRegistration));
        when(answerRepository.findByRegistrationIdsWithFields(List.of(61, 62)))
                .thenReturn(List.of(memberAnswer, leaderAnswer));
        when(configRepository.findByEventId(EVENT_ID)).thenReturn(Optional.empty());

        ApiResponse<RegistrationDetailResponse> response =
                service.getEventRegistration(EVENT_ID, 62);

        assertTrue(response.isSuccess());
        assertEquals(List.of(11, 12), response.getData().getMembers().stream()
                .map(RegistrationDetailResponse.Member::getUserId).toList());
        assertEquals(List.of(61, 62), response.getData().getMembers().stream()
                .map(RegistrationDetailResponse.Member::getRegistrationId).toList());
        assertEquals(1, response.getData().getTeamAnswers().size());
        assertEquals("Leader's shared answer",
                response.getData().getTeamAnswers().get(0).getAnswer());
        assertEquals(0,
                response.getData().getTeamAnswers().get(0).getFieldOrder());
        verify(registrationRepository, never()).findByIdAndEventId(anyInt(), anyInt());
        verify(registrationRepository, never()).findByEventIdAndTeamId(anyInt(), anyInt());
        verify(answerRepository, never()).findByIdRegistrationIdIn(anyCollection());
    }

    @Test
    void rejectsTeamDetailWhenLeaderRegistrationIsMissing() {
        User organizer = User.builder().id(7).username("organizer").build();
        User leader = User.builder().id(11).username("leader").build();
        User member = User.builder().id(12).username("member").build();
        Event event = Event.builder().id(EVENT_ID).creator(organizer).build();
        EventTeam team = EventTeam.builder()
                .id(51).event(event).teamName("Team One").leader(leader).build();
        EventRegistration memberRegistration = EventRegistration.builder()
                .id(62).event(event).user(member).team(team)
                .status(RegistrationStatus.CONFIRMED).build();

        authenticate(organizer);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(registrationRepository.findDetailByIdAndEventId(62, EVENT_ID))
                .thenReturn(Optional.of(memberRegistration));
        when(registrationRepository.findTeamMembersWithDetails(EVENT_ID, 51))
                .thenReturn(List.of(memberRegistration));

        ApiResponse<RegistrationDetailResponse> response =
                service.getEventRegistration(EVENT_ID, 62);

        assertFalse(response.isSuccess());
        assertTrue(response.getMessage().contains("leader registration"));
        verifyNoInteractions(answerRepository);
    }

    private static void authenticate(User user) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, "test"));
    }
}

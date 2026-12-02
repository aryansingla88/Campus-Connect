package com.campus.Campus_Connect.features.honor.service.impl;

import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.auth.repository.UserRepository;
import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.mapper.ParticipantDisplayMapper;
import com.campus.Campus_Connect.features.event.repository.EventTeamRepository;
import com.campus.Campus_Connect.features.event.security.EventPermissionService;
import com.campus.Campus_Connect.features.event.security.EventValidationService;
import com.campus.Campus_Connect.features.honor.dto.request.AwardMedalRequest;
import com.campus.Campus_Connect.features.honor.entity.HonorItem;
import com.campus.Campus_Connect.features.honor.entity.UserHonor;
import com.campus.Campus_Connect.features.honor.enums.HonorType;
import com.campus.Campus_Connect.features.honor.enums.MedalType;
import com.campus.Campus_Connect.features.honor.mapper.HonorMapper;
import com.campus.Campus_Connect.features.honor.repository.HonorItemRepository;
import com.campus.Campus_Connect.features.honor.repository.HonorPointsRepository;
import com.campus.Campus_Connect.features.honor.repository.UserHonorRepository;
import com.campus.Campus_Connect.features.honor.service.BadgeEvaluatorService;
import com.campus.Campus_Connect.features.registration.entity.EventRegistration;
import com.campus.Campus_Connect.features.registration.entity.enums.RegistrationStatus;
import com.campus.Campus_Connect.features.registration.repository.EventRegistrationRepository;
import com.campus.Campus_Connect.features.event.entity.EventTeam;
import com.campus.Campus_Connect.features.event.dto.response.ParticipantDisplayResponse;
import com.campus.Campus_Connect.features.honor.dto.response.MedalCandidateResponse;
import com.campus.Campus_Connect.common.exception.BadRequestException;
import com.campus.Campus_Connect.features.profile.entity.UserProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HonorServiceImplMedalPriorityTest {

    @Mock private EventRegistrationRepository eventRegistrationRepository;
    @Mock private EventTeamRepository eventTeamRepository;
    @Mock private ParticipantDisplayMapper participantDisplayMapper;
    @Mock private HonorItemRepository honorItemRepository;
    @Mock private UserHonorRepository userHonorRepository;
    @Mock private EventValidationService eventValidationService;
    @Mock private EventPermissionService permissionService;
    @Mock private HonorMapper honorMapper;
    @Mock private BadgeEvaluatorService badgeEvaluatorService;
    @Mock private UserRepository userRepository;
    @Mock private HonorPointsRepository honorPointsRepository;

    @InjectMocks private HonorServiceImpl honorService;

    private Event event;
    private User user;
    private EventRegistration registration;

    @BeforeEach
    void setUp() {
        event = Event.builder()
                .id(7)
                .title("Campus Hackathon")
                .endTime(Instant.now().minusSeconds(60))
                .build();
        user = User.builder().id(11).username("participant").build();
        registration = EventRegistration.builder()
                .id(19)
                .event(event)
                .user(user)
                .status(RegistrationStatus.CONFIRMED)
                .build();

        when(eventValidationService.getEvent(7)).thenReturn(event);
    }

    private void stubAwardRequest() {
        when(eventRegistrationRepository.findByIdAndEventId(19, 7))
                .thenReturn(Optional.of(registration));
    }

    private void stubHonorSave() {
        when(honorItemRepository.save(any(HonorItem.class))).thenAnswer(invocation -> {
            HonorItem honor = invocation.getArgument(0);
            honor.setId(23);
            return honor;
        });
    }

    @Test
    void firstMedalStartsAtPriorityOne() {
        stubAwardRequest();
        stubHonorSave();
        when(userHonorRepository.findMaxPriorityByUserAndHonorTypes(eq(11), anyCollection()))
                .thenReturn(0);

        awardGold();

        assertSavedPriority(1);
    }

    @Test
    void nextMedalAppendsAfterAllExistingTiers() {
        stubAwardRequest();
        stubHonorSave();
        when(userHonorRepository.findMaxPriorityByUserAndHonorTypes(eq(11), anyCollection()))
                .thenReturn(4);

        awardGold();

        assertSavedPriority(5);
        verify(userHonorRepository).findMaxPriorityByUserAndHonorTypes(
                eq(11),
                argThat(types -> types.containsAll(List.of(
                        HonorType.GOLD, HonorType.SILVER, HonorType.BRONZE)) && types.size() == 3)
        );
    }

    @Test
    void candidateListIncludesOnlyConfirmedRegistrations() {
        User confirmedUser = userWithProfile(11);
        User pendingUser = userWithProfile(12);
        EventRegistration confirmed = EventRegistration.builder()
                .id(19).event(event).user(confirmedUser)
                .status(RegistrationStatus.CONFIRMED).build();
        EventRegistration pending = EventRegistration.builder()
                .id(20).event(event).user(pendingUser)
                .status(RegistrationStatus.PENDING).build();
        EventRegistration waitlisted = EventRegistration.builder()
                .id(21).event(event).user(userWithProfile(13))
                .status(RegistrationStatus.WAITLISTED).build();
        EventRegistration rejected = EventRegistration.builder()
                .id(22).event(event).user(userWithProfile(14))
                .status(RegistrationStatus.REJECTED).build();
        when(eventRegistrationRepository.findByEventId(7))
                .thenReturn(List.of(confirmed, pending, waitlisted, rejected));
        when(honorItemRepository.findAllByEventIdAndTypeIn(eq(7), anyCollection())).thenReturn(List.of());
        when(userHonorRepository.findAllByHonorIn(anyList())).thenReturn(List.of());
        when(participantDisplayMapper.toDisplay(confirmedUser)).thenReturn(
                ParticipantDisplayResponse.builder().name("Confirmed").build());

        List<MedalCandidateResponse> candidates = honorService.getEligibleParticipants(7).getData();

        assertEquals(1, candidates.size());
        assertEquals(19, candidates.get(0).getRegistrationId());
        assertEquals(11, candidates.get(0).getUserId());
    }

    @Test
    void awardRejectsNonConfirmedRegistration() {
        stubAwardRequest();
        registration.setStatus(RegistrationStatus.WAITLISTED);

        assertThrows(BadRequestException.class, this::awardGold);

        verify(honorItemRepository, never()).save(any(HonorItem.class));
        verify(userHonorRepository, never()).save(any(UserHonor.class));
    }

    @Test
    void teamAwardIncludesOnlyConfirmedMembers() {
        stubAwardRequest();
        stubHonorSave();
        EventTeam team = EventTeam.builder().id(31).teamName("Team A").build();
        registration.setTeam(team);
        User confirmedMember = User.builder().id(11).username("confirmed").build();
        User pendingMember = User.builder().id(12).username("pending").build();
        EventRegistration confirmed = EventRegistration.builder()
                .id(19).event(event).user(confirmedMember).team(team)
                .status(RegistrationStatus.CONFIRMED).build();
        EventRegistration pending = EventRegistration.builder()
                .id(20).event(event).user(pendingMember).team(team)
                .status(RegistrationStatus.PENDING).build();
        EventRegistration rejected = EventRegistration.builder()
                .id(21).event(event).user(User.builder().id(13).username("rejected").build()).team(team)
                .status(RegistrationStatus.REJECTED).build();
        EventRegistration waitlisted = EventRegistration.builder()
                .id(22).event(event).user(User.builder().id(14).username("waitlisted").build()).team(team)
                .status(RegistrationStatus.WAITLISTED).build();
        when(eventRegistrationRepository.findByEventIdAndTeamId(7, 31))
                .thenReturn(List.of(confirmed, pending, rejected, waitlisted));
        when(userHonorRepository.findMaxPriorityByUserAndHonorTypes(eq(11), anyCollection()))
                .thenReturn(0);
        honorService.awardMedal(7, AwardMedalRequest.builder()
                .registrationId(19).medalType(MedalType.GOLD).build());

        ArgumentCaptor<UserHonor> captor = ArgumentCaptor.forClass(UserHonor.class);
        verify(userHonorRepository).save(captor.capture());
        assertEquals(11, captor.getValue().getUser().getId());
        verify(userHonorRepository, never()).save(argThat(saved -> saved.getUser().getId() == 12));
    }

    private User userWithProfile(Integer id) {
        return User.builder().id(id).profile(UserProfile.builder()
                .courseId(1).admissionYear(2024).build()).build();
    }

    private void awardGold() {
        honorService.awardMedal(7, AwardMedalRequest.builder()
                .registrationId(19)
                .medalType(MedalType.GOLD)
                .build());
    }

    private void assertSavedPriority(int expectedPriority) {
        ArgumentCaptor<UserHonor> captor = ArgumentCaptor.forClass(UserHonor.class);
        verify(userHonorRepository).save(captor.capture());
        UserHonor savedHonor = captor.getValue();
        assertEquals(expectedPriority, savedHonor.getPriority());
        assertEquals(HonorType.GOLD, savedHonor.getHonor().getType());
    }
}

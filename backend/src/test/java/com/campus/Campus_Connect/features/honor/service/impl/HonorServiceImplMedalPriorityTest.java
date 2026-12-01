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
import com.campus.Campus_Connect.features.registration.repository.EventRegistrationRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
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

    @BeforeEach
    void setUp() {
        event = Event.builder()
                .id(7)
                .title("Campus Hackathon")
                .endTime(Instant.now().minusSeconds(60))
                .build();
        user = User.builder().id(11).username("participant").build();
        EventRegistration registration = EventRegistration.builder()
                .id(19)
                .event(event)
                .user(user)
                .build();

        when(eventValidationService.getEvent(7)).thenReturn(event);
        when(eventRegistrationRepository.findByIdAndEventId(19, 7))
                .thenReturn(Optional.of(registration));
        when(honorItemRepository.save(any(HonorItem.class))).thenAnswer(invocation -> {
            HonorItem honor = invocation.getArgument(0);
            honor.setId(23);
            return honor;
        });
        when(userHonorRepository.countByUser_IdAndHonor_TypeIn(eq(11), anyCollection()))
                .thenReturn(1L);
    }

    @Test
    void firstMedalStartsAtPriorityOne() {
        when(userHonorRepository.findMaxPriorityByUserAndHonorTypes(eq(11), anyCollection()))
                .thenReturn(0);

        awardGold();

        assertSavedPriority(1);
    }

    @Test
    void nextMedalAppendsAfterAllExistingTiers() {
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

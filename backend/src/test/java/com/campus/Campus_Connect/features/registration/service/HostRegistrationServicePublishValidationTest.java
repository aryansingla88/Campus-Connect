package com.campus.Campus_Connect.features.registration.service;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.entity.enums.ApprovalStatus;
import com.campus.Campus_Connect.features.event.repository.EventRepository;
import com.campus.Campus_Connect.features.event.repository.EventTeamRepository;
import com.campus.Campus_Connect.features.honor.service.BadgeEvaluatorService;
import com.campus.Campus_Connect.features.registration.dto.request.RegistrationConfigRequest;
import com.campus.Campus_Connect.features.registration.dto.response.RegistrationConfigResponse;
import com.campus.Campus_Connect.features.registration.entity.RegistrationConfig;
import com.campus.Campus_Connect.features.registration.entity.RegistrationField;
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

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HostRegistrationServicePublishValidationTest {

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
        event = Event.builder().id(EVENT_ID).creator(organizer).approvalStatus(ApprovalStatus.PENDING).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(organizer, "test"));
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createAllowsEmptyDraftButDoesNotPublish() {
        when(configRepository.findByEventId(EVENT_ID)).thenReturn(Optional.empty());
        when(configRepository.save(any(RegistrationConfig.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ApiResponse<RegistrationConfigResponse> response =
                service.createRegistrationConfig(EVENT_ID, request(false));

        assertTrue(response.isSuccess());
        assertEquals(ApprovalStatus.PENDING, event.getApprovalStatus());
        verify(fieldRepository, never()).findByEventIdAndDeletedAtIsNullOrderByFieldOrderAsc(EVENT_ID);
    }

    @Test
    void createRejectsPublishWhenNoActiveQuestionsExist() {
        when(fieldRepository.findByEventIdAndDeletedAtIsNullOrderByFieldOrderAsc(EVENT_ID))
                .thenReturn(List.of());

        ApiResponse<RegistrationConfigResponse> response =
                service.createRegistrationConfig(EVENT_ID, request(true));

        assertFalse(response.isSuccess());
        assertEquals("Add at least one registration question before publishing.", response.getMessage());
        assertEquals(ApprovalStatus.PENDING, event.getApprovalStatus());
        verify(configRepository, never()).save(any());
        verify(eventRepository, never()).save(any());
    }

    @Test
    void updateRejectsPublishWhenNoActiveQuestionsExist() {
        when(fieldRepository.findByEventIdAndDeletedAtIsNullOrderByFieldOrderAsc(EVENT_ID))
                .thenReturn(List.of());

        ApiResponse<RegistrationConfigResponse> response =
                service.updateRegistrationConfig(EVENT_ID, request(true));

        assertFalse(response.isSuccess());
        assertEquals(ApprovalStatus.PENDING, event.getApprovalStatus());
        verify(configRepository, never()).save(any());
        verify(eventRepository, never()).save(any());
    }

    @Test
    void publishSucceedsWhenAtLeastOneActiveQuestionExists() {
        RegistrationField activeQuestion = RegistrationField.builder()
                .id(11).event(event).fieldLabel("Why do you want to join?")
                .fieldType("TEXT").required(true).fieldOrder(0).build();
        when(fieldRepository.findByEventIdAndDeletedAtIsNullOrderByFieldOrderAsc(EVENT_ID))
                .thenReturn(List.of(activeQuestion));
        when(configRepository.findByEventId(EVENT_ID)).thenReturn(Optional.empty());
        when(configRepository.save(any(RegistrationConfig.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ApiResponse<RegistrationConfigResponse> response =
                service.createRegistrationConfig(EVENT_ID, request(true));

        assertTrue(response.isSuccess());
        assertEquals(ApprovalStatus.VERIFIED, event.getApprovalStatus());
        verify(eventRepository).save(event);
    }

    private RegistrationConfigRequest request(boolean publish) {
        return RegistrationConfigRequest.builder()
                .minTeamMembers(1)
                .maxTeamMembers(1)
                .quickFieldMask(0L)
                .publish(publish)
                .build();
    }
}

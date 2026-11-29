package com.campus.Campus_Connect.features.registration.service;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.entity.EventMember;
import com.campus.Campus_Connect.features.event.entity.EventMemberId;
import com.campus.Campus_Connect.features.event.entity.enums.EventMemberRole;
import com.campus.Campus_Connect.features.event.repository.EventRepository;
import com.campus.Campus_Connect.features.event.repository.EventTeamRepository;
import com.campus.Campus_Connect.features.registration.dto.response.RegistrationFieldResponse;
import com.campus.Campus_Connect.features.registration.entity.RegistrationField;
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
class HostRegistrationServiceFieldsAuthorizationTest {

    private static final int EVENT_ID = 3;

    @Mock private EventRepository eventRepository;
    @Mock private EventTeamRepository teamRepository;
    @Mock private RegistrationConfigRepository configRepository;
    @Mock private EventRegistrationRepository registrationRepository;
    @Mock private RegistrationAnswerRepository answerRepository;
    @Mock private RegistrationFieldRepository fieldRepository;
    @Mock private RegistrationFieldOptionRepository optionRepository;

    @InjectMocks private HostRegistrationService service;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void creatorCanRetrieveRegistrationFields() {
        User creator = User.builder().id(7).username("creator").build();
        Event event = Event.builder().id(EVENT_ID).creator(creator).build();
        RegistrationField field = RegistrationField.builder()
                .id(12).event(event).fieldLabel("Dietary needs").fieldType("TEXT")
                .required(false).fieldOrder(0).individual(true).build();
        authenticate(creator);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(fieldRepository.findByEventIdAndDeletedAtIsNullOrderByFieldOrderAsc(EVENT_ID))
                .thenReturn(List.of(field));
        when(optionRepository.findByFieldIdOrderByOptionOrderAsc(12)).thenReturn(List.of());

        ApiResponse<List<RegistrationFieldResponse>> response = service.getRegistrationFields(EVENT_ID);

        assertTrue(response.isSuccess());
        assertEquals(1, response.getData().size());
        assertEquals("Dietary needs", response.getData().get(0).getFieldLabel());
        verify(fieldRepository).findByEventIdAndDeletedAtIsNullOrderByFieldOrderAsc(EVENT_ID);
    }

    @Test
    void sharedEventAdminCannotRetrieveCreatorOnlyRegistrationFields() {
        User creator = User.builder().id(7).username("creator").build();
        User admin = User.builder().id(8).username("admin").build();
        Event event = Event.builder().id(EVENT_ID).creator(creator).build();
        EventMember sharedAdminMembership = EventMember.builder()
                .id(new EventMemberId(EVENT_ID, admin.getId()))
                .event(event).user(admin).role(EventMemberRole.ADMIN).build();
        assertEquals(EventMemberRole.ADMIN, sharedAdminMembership.getRole());
        authenticate(admin);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        ApiResponse<List<RegistrationFieldResponse>> response = service.getRegistrationFields(EVENT_ID);

        assertFalse(response.isSuccess());
        assertEquals("Only the event organizer can view registration fields.", response.getMessage());
        verifyNoInteractions(fieldRepository, optionRepository);
    }

    @Test
    void unrelatedUserCannotRetrieveRegistrationFields() {
        User creator = User.builder().id(7).username("creator").build();
        User unrelated = User.builder().id(9).username("unrelated").build();
        Event event = Event.builder().id(EVENT_ID).creator(creator).build();
        authenticate(unrelated);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));

        ApiResponse<List<RegistrationFieldResponse>> response = service.getRegistrationFields(EVENT_ID);

        assertFalse(response.isSuccess());
        assertEquals("Only the event organizer can view registration fields.", response.getMessage());
        verifyNoInteractions(fieldRepository, optionRepository);
    }

    @Test
    void missingEventKeepsExistingNotFoundResponse() {
        authenticate(User.builder().id(9).username("unrelated").build());
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.empty());

        ApiResponse<List<RegistrationFieldResponse>> response = service.getRegistrationFields(EVENT_ID);

        assertFalse(response.isSuccess());
        assertEquals("Event not found.", response.getMessage());
        verifyNoInteractions(fieldRepository, optionRepository);
    }

    private static void authenticate(User user) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, "test"));
    }
}

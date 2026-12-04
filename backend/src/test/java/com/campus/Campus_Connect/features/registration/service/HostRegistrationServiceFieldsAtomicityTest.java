package com.campus.Campus_Connect.features.registration.service;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.repository.EventRepository;
import com.campus.Campus_Connect.features.event.repository.EventTeamRepository;
import com.campus.Campus_Connect.features.registration.dto.request.RegistrationFieldRequest;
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
class HostRegistrationServiceFieldsAtomicityTest {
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
    void createValidatesEntirePayloadBeforeSavingAnyField() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(organizerEvent()));
        List<RegistrationFieldRequest> requests = List.of(field("Name"), field("Department"), field("   "));

        ApiResponse<List<RegistrationFieldResponse>> response = service.createRegistrationFields(EVENT_ID, requests);

        assertFalse(response.isSuccess());
        assertEquals("Field 3: Field label is required.", response.getMessage());
        verifyNoInteractions(fieldRepository, optionRepository);
    }

    @Test
    void updateValidatesEntirePayloadBeforeLoadingOrMutatingFields() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(organizerEvent()));
        List<RegistrationFieldRequest> requests = List.of(field("Updated name"), field("Updated department"), field(null));

        ApiResponse<List<RegistrationFieldResponse>> response = service.updateRegistrationFields(EVENT_ID, requests);

        assertFalse(response.isSuccess());
        assertEquals("Field 3: Field label is required.", response.getMessage());
        verifyNoInteractions(fieldRepository, optionRepository);
    }

    @Test
    void updateResolvesAllSubmittedIdsBeforeSavingAnyField() {
        Event event = organizerEvent();
        RegistrationField existing = RegistrationField.builder().id(10).event(event).fieldLabel("Existing")
                .fieldType("TEXT").required(false).fieldOrder(0).individual(true).build();
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(fieldRepository.findByEventIdAndDeletedAtIsNullOrderByFieldOrderAsc(EVENT_ID)).thenReturn(List.of(existing));
        RegistrationFieldRequest validExisting = field("Changed");
        validExisting.setId(10);
        RegistrationFieldRequest unknown = field("New question");
        unknown.setId(999);

        ApiResponse<List<RegistrationFieldResponse>> response = service.updateRegistrationFields(EVENT_ID, List.of(validExisting, unknown));

        assertFalse(response.isSuccess());
        assertEquals("Registration field not found: 999", response.getMessage());
        verify(fieldRepository, never()).save(any(RegistrationField.class));
        verifyNoInteractions(optionRepository);
    }

    @Test
    void updateRejectsDuplicateIdsBeforeLoadingOrMutatingFields() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(organizerEvent()));
        RegistrationFieldRequest first = field("First version");
        first.setId(10);
        RegistrationFieldRequest duplicate = field("Second version");
        duplicate.setId(10);

        ApiResponse<List<RegistrationFieldResponse>> response = service.updateRegistrationFields(EVENT_ID, List.of(first, duplicate));

        assertFalse(response.isSuccess());
        assertEquals("Duplicate registration field ID: 10", response.getMessage());
        verifyNoInteractions(fieldRepository, optionRepository);
    }

    private Event organizerEvent() {
        User creator = User.builder().id(7).username("creator").build();
        Event event = Event.builder().id(EVENT_ID).creator(creator).build();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(creator, "test"));
        return event;
    }

    private static RegistrationFieldRequest field(String label) {
        return RegistrationFieldRequest.builder().fieldLabel(label).fieldType("TEXT").required(false)
                .fieldOrder(0).individual(true).build();
    }
}

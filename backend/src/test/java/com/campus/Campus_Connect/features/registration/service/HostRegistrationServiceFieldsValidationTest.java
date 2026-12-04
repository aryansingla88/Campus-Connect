package com.campus.Campus_Connect.features.registration.service;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.repository.EventRepository;
import com.campus.Campus_Connect.features.event.repository.EventTeamRepository;
import com.campus.Campus_Connect.features.honor.service.BadgeEvaluatorService;
import com.campus.Campus_Connect.features.registration.dto.request.RegistrationFieldRequest;
import com.campus.Campus_Connect.features.registration.dto.response.RegistrationFieldResponse;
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
class HostRegistrationServiceFieldsValidationTest {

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

    @BeforeEach
    void setUp() {
        User organizer = User.builder().id(7).username("organizer").build();
        Event event = Event.builder().id(EVENT_ID).creator(organizer).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(organizer, "test"));
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(event));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createRejectsUnsupportedQuestionTypeBeforeAnyWrites() {
        ApiResponse<List<RegistrationFieldResponse>> response =
                service.createRegistrationFields(EVENT_ID, List.of(
                        field("Valid question", "TEXT", null),
                        field("Invalid question", "RATING", null)
                ));

        assertFalse(response.isSuccess());
        assertTrue(response.getMessage().contains("Unsupported registration field type"));
        verifyNoInteractions(fieldRepository, optionRepository);
    }

    @Test
    void createRejectsChoiceQuestionWithoutOptionsBeforeAnyWrites() {
        ApiResponse<List<RegistrationFieldResponse>> response =
                service.createRegistrationFields(EVENT_ID, List.of(
                        field("Department", "SELECT", null)
                ));

        assertFalse(response.isSuccess());
        assertTrue(response.getMessage().contains("At least one option is required"));
        verifyNoInteractions(fieldRepository, optionRepository);
    }

    @Test
    void createRejectsBlankAndDuplicateChoiceOptionsBeforeAnyWrites() {
        RegistrationFieldRequest blankOption = field("Department", "SELECT", List.of(
                option("CSE"), option("   ")
        ));
        ApiResponse<List<RegistrationFieldResponse>> blankResponse =
                service.createRegistrationFields(EVENT_ID, List.of(blankOption));

        assertFalse(blankResponse.isSuccess());
        assertTrue(blankResponse.getMessage().contains("options cannot be empty"));

        RegistrationFieldRequest duplicateOption = field("Department", "MULTISELECT", List.of(
                option("CSE"), option(" cse ")
        ));
        ApiResponse<List<RegistrationFieldResponse>> duplicateResponse =
                service.createRegistrationFields(EVENT_ID, List.of(duplicateOption));

        assertFalse(duplicateResponse.isSuccess());
        assertTrue(duplicateResponse.getMessage().contains("Duplicate question option"));
        verifyNoInteractions(fieldRepository, optionRepository);
    }

    @Test
    void updateRejectsInvalidLaterQuestionBeforeChangingExistingFieldsOrOptions() {
        ApiResponse<List<RegistrationFieldResponse>> response =
                service.updateRegistrationFields(EVENT_ID, List.of(
                        field("Updated question", "TEXT", null),
                        field("Invalid question", "SELECT", List.of())
                ));

        assertFalse(response.isSuccess());
        assertTrue(response.getMessage().contains("At least one option is required"));
        verifyNoInteractions(fieldRepository, optionRepository);
    }

    @Test
    void createNormalizesLabelTypeAndOptionOrder() {
        RegistrationFieldRequest request = field("  Department  ", "select", List.of(
                option("  CSE  "), option("ECE")
        ));
        when(fieldRepository.save(any())).thenAnswer(invocation -> {
            var saved = invocation.getArgument(0,
                    com.campus.Campus_Connect.features.registration.entity.RegistrationField.class);
            saved.setId(42);
            return saved;
        });
        when(optionRepository.findByFieldIdOrderByOptionOrderAsc(42)).thenReturn(List.of());

        ApiResponse<List<RegistrationFieldResponse>> response =
                service.createRegistrationFields(EVENT_ID, List.of(request));

        assertTrue(response.isSuccess());
        assertEquals("Department", request.getFieldLabel());
        assertEquals("SELECT", request.getFieldType());
        verify(optionRepository).save(argThat(option -> option.getOptionValue().equals("CSE")
                && option.getOptionOrder() == 0));
        verify(optionRepository).save(argThat(option -> option.getOptionValue().equals("ECE")
                && option.getOptionOrder() == 1));
    }

    private static RegistrationFieldRequest field(
            String label, String type, List<RegistrationFieldRequest.Option> options) {
        return RegistrationFieldRequest.builder()
                .fieldLabel(label)
                .fieldType(type)
                .required(false)
                .individual(true)
                .options(options)
                .build();
    }

    private static RegistrationFieldRequest.Option option(String value) {
        return RegistrationFieldRequest.Option.builder()
                .optionValue(value)
                .optionOrder(99)
                .build();
    }
}

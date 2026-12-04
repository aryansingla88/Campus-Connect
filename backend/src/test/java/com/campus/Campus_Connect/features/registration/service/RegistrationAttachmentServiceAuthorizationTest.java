package com.campus.Campus_Connect.features.registration.service;

import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.entity.EventTeam;
import com.campus.Campus_Connect.features.registration.entity.EventRegistration;
import com.campus.Campus_Connect.features.registration.entity.RegistrationField;
import com.campus.Campus_Connect.features.registration.entity.enums.RegistrationStatus;
import com.campus.Campus_Connect.features.registration.repository.EventRegistrationRepository;
import com.campus.Campus_Connect.features.registration.repository.RegistrationAnswerRepository;
import com.campus.Campus_Connect.features.registration.repository.RegistrationConfigRepository;
import com.campus.Campus_Connect.features.registration.repository.RegistrationFieldRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationAttachmentServiceAuthorizationTest {
    @Mock private EventRegistrationRepository registrations;
    @Mock private RegistrationFieldRepository fields;
    @Mock private RegistrationAnswerRepository answers;
    @Mock private RegistrationConfigRepository configs;

    @AfterEach
    void clearAuth() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void teamMemberCannotUploadAFileForASharedTeamQuestion() {
        User member = User.builder().id(10).build();
        User leader = User.builder().id(11).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(member, "test"));

        Event event = Event.builder().id(3).build();
        EventTeam team = EventTeam.builder().id(7).event(event).leader(leader).build();
        EventRegistration registration = EventRegistration.builder().id(19).event(event).user(member)
                .team(team).status(RegistrationStatus.PENDING).build();
        RegistrationField sharedFile = RegistrationField.builder().id(55).event(event)
                .individual(false).fieldType("FILE").build();
        when(registrations.findById(19)).thenReturn(Optional.of(registration));
        when(fields.findById(55)).thenReturn(Optional.of(sharedFile));

        RegistrationAttachmentService service = new RegistrationAttachmentService(
                Path.of("build/test-uploads").toString(), registrations, fields, answers, configs);

        assertThrows(IllegalArgumentException.class,
                () -> service.upload(19, 55, mock(MultipartFile.class)));
        verifyNoInteractions(answers, configs);
    }
}

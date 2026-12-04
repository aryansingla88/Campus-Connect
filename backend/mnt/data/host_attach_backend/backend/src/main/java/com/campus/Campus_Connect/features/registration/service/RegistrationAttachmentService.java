package com.campus.Campus_Connect.features.registration.service;

import com.campus.Campus_Connect.common.security.SecurityUtils;
import com.campus.Campus_Connect.features.registration.entity.EventRegistration;
import com.campus.Campus_Connect.features.registration.entity.RegistrationAnswer;
import com.campus.Campus_Connect.features.registration.entity.RegistrationAnswerId;
import com.campus.Campus_Connect.features.registration.entity.RegistrationField;
import com.campus.Campus_Connect.features.registration.entity.enums.RegistrationStatus;
import com.campus.Campus_Connect.features.registration.repository.EventRegistrationRepository;
import com.campus.Campus_Connect.features.registration.repository.RegistrationAnswerRepository;
import com.campus.Campus_Connect.features.registration.repository.RegistrationFieldRepository;
import com.campus.Campus_Connect.features.event.repository.EventRepository;
import com.campus.Campus_Connect.features.event.entity.Event;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class RegistrationAttachmentService {
    private static final long MAX_BYTES = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED = Set.of("pdf", "doc", "docx", "jpg", "jpeg", "png");
    private final Path root;
    private final EventRegistrationRepository registrations;
    private final RegistrationFieldRepository fields;
    private final RegistrationAnswerRepository answers;
    private final EventRepository events;

    public RegistrationAttachmentService(
            @Value("${app.storage.local.root:uploads}") String uploadRoot,
            EventRegistrationRepository registrations,
            RegistrationFieldRepository fields,
            RegistrationAnswerRepository answers,
            EventRepository events) {
        this.root = Paths.get(uploadRoot).toAbsolutePath().normalize().resolve("registration-private").normalize();
        this.registrations = registrations;
        this.fields = fields;
        this.answers = answers;
        this.events = events;
    }

    public String upload(Integer registrationId, Integer fieldId, MultipartFile file) {
        var user = SecurityUtils.getCurrentUser();
        EventRegistration registration = registrations.findById(registrationId).orElseThrow(() -> new IllegalArgumentException("Registration not found."));
        if (!registration.getUser().getId().equals(user.getId()) || registration.getStatus() != RegistrationStatus.PENDING)
            throw new IllegalArgumentException("You cannot edit this registration.");
        RegistrationField field = fields.findById(fieldId).orElseThrow(() -> new IllegalArgumentException("Question not found."));
        if (!field.getEvent().getId().equals(registration.getEvent().getId()) || Boolean.TRUE.equals(field.getDeletedAt() != null)
                || !"FILE".equalsIgnoreCase(field.getFieldType()) && !"FILE_UPLOAD".equalsIgnoreCase(field.getFieldType()))
            throw new IllegalArgumentException("This question does not accept files.");
        if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES)
            throw new IllegalArgumentException("File must be between 1 byte and 10 MB.");
        String original = file.getOriginalFilename() == null ? "attachment" : Paths.get(file.getOriginalFilename()).getFileName().toString();
        String ext = extension(original);
        if (!ALLOWED.contains(ext)) throw new IllegalArgumentException("Allowed files: PDF, DOC, DOCX, JPG, JPEG and PNG.");
        String relative = registrationId + "/" + fieldId + "/" + UUID.randomUUID() + "." + ext;
        Path target = root.resolve(relative).normalize();
        if (!target.startsWith(root)) throw new IllegalArgumentException("Invalid file path.");
        try {
            Files.createDirectories(target.getParent());
            file.transferTo(target);
            RegistrationAnswerId id = new RegistrationAnswerId(registrationId, fieldId);
            RegistrationAnswer answer = answers.findById(id).orElseGet(() -> RegistrationAnswer.builder()
                    .id(id).registration(registration).field(field).build());
            String old = answer.getAnswer();
            String safeName = Base64.getUrlEncoder().withoutPadding().encodeToString(original.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            answer.setAnswer("registration-file:" + relative + "|" + safeName);
            answers.save(answer);
            deleteStored(old);
            return answer.getAnswer();
        } catch (IOException ex) {
            throw new IllegalStateException("Could not store registration file.", ex);
        }
    }

    public Resource download(Integer registrationId, Integer fieldId) {
        var user = SecurityUtils.getCurrentUser();
        EventRegistration registration = registrations.findById(registrationId).orElseThrow(() -> new IllegalArgumentException("Registration not found."));
        if (!registration.getUser().getId().equals(user.getId()))
            throw new IllegalArgumentException("You cannot access this registration file.");
        RegistrationAnswer answer = answers.findById(new RegistrationAnswerId(registrationId, fieldId))
                .orElseThrow(() -> new IllegalArgumentException("File not found."));
        String value = answer.getAnswer();
        if (value == null || !value.startsWith("registration-file:")) throw new IllegalArgumentException("File not found.");
        String stored = value.substring("registration-file:".length());
        int separator = stored.indexOf('|');
        String relative = separator < 0 ? stored : stored.substring(0, separator);
        Path path = root.resolve(relative).normalize();
        if (!path.startsWith(root) || !Files.isRegularFile(path)) throw new IllegalArgumentException("File not found.");
        return new FileSystemResource(path);
    }

    public Resource downloadForOrganizer(Integer eventId, Integer registrationId, Integer fieldId) {
        var user = SecurityUtils.getCurrentUser();
        Event event = events.findById(eventId).orElseThrow(() -> new IllegalArgumentException("Event not found."));
        if (user == null || event.getCreator() == null || !user.getId().equals(event.getCreator().getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the event organizer can download registration files.");
        EventRegistration registration = registrations.findById(registrationId)
                .orElseThrow(() -> new IllegalArgumentException("Registration not found."));
        if (registration.getEvent() == null || !eventId.equals(registration.getEvent().getId()))
            throw new IllegalArgumentException("Registration not found.");
        return resolveAttachment(registrationId, fieldId);
    }

    public String getOriginalFilename(Integer registrationId, Integer fieldId) {
        RegistrationAnswer answer = answers.findById(new RegistrationAnswerId(registrationId, fieldId))
                .orElseThrow(() -> new IllegalArgumentException("File not found."));
        String value = answer.getAnswer();
        if (value == null || !value.startsWith("registration-file:")) return null;
        int separator = value.indexOf('|');
        if (separator < 0) return "attachment";
        try {
            return new String(Base64.getUrlDecoder().decode(value.substring(separator + 1)), java.nio.charset.StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ignored) { return "attachment"; }
    }

    private Resource resolveAttachment(Integer registrationId, Integer fieldId) {
        RegistrationAnswer answer = answers.findById(new RegistrationAnswerId(registrationId, fieldId))
                .orElseThrow(() -> new IllegalArgumentException("File not found."));
        String value = answer.getAnswer();
        if (value == null || !value.startsWith("registration-file:")) throw new IllegalArgumentException("File not found.");
        String stored = value.substring("registration-file:".length());
        int separator = stored.indexOf('|');
        String relative = separator < 0 ? stored : stored.substring(0, separator);
        Path path = root.resolve(relative).normalize();
        if (!path.startsWith(root) || !Files.isRegularFile(path)) throw new IllegalArgumentException("File not found.");
        return new FileSystemResource(path);
    }

    private void deleteStored(String value) {
        if (value == null || !value.startsWith("registration-file:")) return;
        String stored = value.substring("registration-file:".length());
        int separator = stored.indexOf('|');
        String relative = separator < 0 ? stored : stored.substring(0, separator);
        Path path = root.resolve(relative).normalize();
        if (path.startsWith(root)) try { Files.deleteIfExists(path); } catch (IOException ignored) { }
    }
    private String extension(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}

package com.campus.Campus_Connect.features.registration.service;

import com.campus.Campus_Connect.common.security.SecurityUtils;
import com.campus.Campus_Connect.features.registration.entity.EventRegistration;
import com.campus.Campus_Connect.features.registration.entity.RegistrationAnswer;
import com.campus.Campus_Connect.features.registration.entity.RegistrationAnswerId;
import com.campus.Campus_Connect.features.registration.entity.RegistrationField;
import com.campus.Campus_Connect.features.registration.entity.RegistrationConfig;
import com.campus.Campus_Connect.features.event.entity.EventTeam;
import com.campus.Campus_Connect.features.registration.entity.enums.RegistrationStatus;
import com.campus.Campus_Connect.features.registration.repository.EventRegistrationRepository;
import com.campus.Campus_Connect.features.registration.repository.RegistrationAnswerRepository;
import com.campus.Campus_Connect.features.registration.repository.RegistrationFieldRepository;
import com.campus.Campus_Connect.features.registration.repository.RegistrationConfigRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
    private final RegistrationConfigRepository configs;

    public RegistrationAttachmentService(
            @Value("${app.storage.local.root:uploads}") String uploadRoot,
            EventRegistrationRepository registrations,
            RegistrationFieldRepository fields,
            RegistrationAnswerRepository answers,
            RegistrationConfigRepository configs) {
        this.root = Paths.get(uploadRoot).toAbsolutePath().normalize().resolve("registration-private").normalize();
        this.registrations = registrations;
        this.fields = fields;
        this.answers = answers;
        this.configs = configs;
    }

    @Transactional
    public String upload(Integer registrationId, Integer fieldId, MultipartFile file) {
        var user = SecurityUtils.getCurrentUser();
        EventRegistration registration = registrations.findById(registrationId).orElseThrow(() -> new IllegalArgumentException("Registration not found."));
        if (!registration.getUser().getId().equals(user.getId()) || registration.getStatus() != RegistrationStatus.PENDING)
            throw new IllegalArgumentException("You cannot edit this registration.");
        RegistrationField field = fields.findById(fieldId).orElseThrow(() -> new IllegalArgumentException("Question not found."));
        if (!field.getEvent().getId().equals(registration.getEvent().getId()) || field.getDeletedAt() != null
                || !"FILE".equalsIgnoreCase(field.getFieldType()) && !"FILE_UPLOAD".equalsIgnoreCase(field.getFieldType()))
            throw new IllegalArgumentException("This question does not accept files.");

        // Match the answer scope rules: individual files belong to the participant's
        // registration; shared/team files can only be uploaded by the assigned leader.
        if (!Boolean.TRUE.equals(field.getIndividual())) {
            EventTeam team = registration.getTeam();
            if (team == null) {
                RegistrationConfig config = configs.findByEventId(registration.getEvent().getId()).orElse(null);
                if (config == null || config.getMinTeamMembers() > 1)
                    throw new IllegalArgumentException("Only an eligible solo participant can upload shared files without a team.");
            } else {
                if (team.getLeader() == null || !team.getLeader().getId().equals(user.getId())
                        || team.getEvent() == null || !team.getEvent().getId().equals(registration.getEvent().getId())) {
                    throw new IllegalArgumentException("Only the assigned team's leader can upload shared files.");
                }
                EventRegistration leaderRegistration = registrations.findByEventIdAndUserId(
                        registration.getEvent().getId(), user.getId()).orElse(null);
                if (leaderRegistration == null || leaderRegistration.getTeam() == null
                        || !leaderRegistration.getTeam().getId().equals(team.getId())) {
                    throw new IllegalArgumentException("The team's leader registration is not assigned to this team.");
                }
            }
        }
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
            answer.setAnswer("registration-file:" + relative);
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
        Path path = root.resolve(value.substring("registration-file:".length())).normalize();
        if (!path.startsWith(root) || !Files.isRegularFile(path)) throw new IllegalArgumentException("File not found.");
        return new FileSystemResource(path);
    }

    private void deleteStored(String value) {
        if (value == null || !value.startsWith("registration-file:")) return;
        Path path = root.resolve(value.substring("registration-file:".length())).normalize();
        if (path.startsWith(root)) try { Files.deleteIfExists(path); } catch (IOException ignored) { }
    }
    private String extension(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}

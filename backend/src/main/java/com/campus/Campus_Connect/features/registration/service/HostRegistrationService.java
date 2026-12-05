package com.campus.Campus_Connect.features.registration.service;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.common.security.SecurityUtils;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.entity.enums.ApprovalStatus;
import com.campus.Campus_Connect.features.event.entity.EventTeam;
import com.campus.Campus_Connect.features.event.repository.EventRepository;
import com.campus.Campus_Connect.features.event.repository.EventTeamRepository;
import com.campus.Campus_Connect.features.profile.entity.UserProfile;
import com.campus.Campus_Connect.features.registration.constants.QuickFieldMask;
import com.campus.Campus_Connect.features.registration.dto.request.RegistrationConfigRequest;
import com.campus.Campus_Connect.features.registration.dto.request.QuickFieldsConfigRequest;
import com.campus.Campus_Connect.features.registration.dto.request.RegistrationFieldRequest;
import com.campus.Campus_Connect.features.registration.dto.response.*;
import com.campus.Campus_Connect.features.registration.entity.*;
import com.campus.Campus_Connect.features.registration.entity.enums.RegistrationStatus;
import com.campus.Campus_Connect.features.registration.repository.*;
import com.campus.Campus_Connect.features.honor.enums.StatisticType;
import com.campus.Campus_Connect.features.honor.service.BadgeEvaluatorService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HostRegistrationService {

    private final EventRepository eventRepository;
    private final EventTeamRepository teamRepository;
    private final RegistrationConfigRepository configRepository;
    private final EventRegistrationRepository registrationRepository;
    private final RegistrationAnswerRepository answerRepository;
    private final RegistrationFieldRepository fieldRepository;
    private final RegistrationFieldOptionRepository optionRepository;
    private final BadgeEvaluatorService badgeEvaluatorService;

    // ============================================================
    // CONFIGURATION
    // ============================================================

    public ApiResponse<RegistrationConfigResponse> getRegistrationConfig(Integer eventId) {
        Event event = eventRepository.findById(eventId).orElse(null);
        if (event == null) return ApiResponse.failure("Event not found.");
        if (!isOrganizer(event)) return ApiResponse.failure("Only the event organizer can view configuration.");

        Optional<RegistrationConfig> configOpt = configRepository.findByEventId(eventId);
        if (configOpt.isEmpty()) {
            return ApiResponse.failure("Registration configuration not found for this event.");
        }
        return ApiResponse.success(toConfigResponse(configOpt.get()), "Registration configuration fetched successfully.");
    }

    @Transactional
    public ApiResponse<RegistrationConfigResponse> createRegistrationConfig(Integer eventId, RegistrationConfigRequest request) {
        Event event = eventRepository.findById(eventId).orElse(null);
        if (event == null) return ApiResponse.failure("Event not found.");
        if (!isOrganizer(event)) return ApiResponse.failure("Only the event organizer can create configuration.");

        String valErr = validateConfigRequest(request);
        if (valErr != null) return ApiResponse.failure(valErr);

        String publishErr = validatePublishRequest(eventId, request);
        if (publishErr != null) return ApiResponse.failure(publishErr);

        RegistrationConfig config = configRepository.findByEventId(eventId).orElse(null);
        if (config == null) {
            config = RegistrationConfig.builder()
                    .event(event)
                    .minTeamMembers(request.getMinTeamMembers())
                    .maxTeamMembers(request.getMaxTeamMembers())
                    .quickFieldMask(request.getQuickFieldMask() != null ? request.getQuickFieldMask() : 0L)
                    .autoConfirm(request.getAutoConfirm() == null || request.getAutoConfirm())
                    .registrationCreatedAt(request.getRegistrationCreatedAt())
                    .registrationEndAt(request.getRegistrationEndAt())
                    .build();
        } else {
            config.setMinTeamMembers(request.getMinTeamMembers());
            config.setMaxTeamMembers(request.getMaxTeamMembers());
            config.setQuickFieldMask(request.getQuickFieldMask() != null ? request.getQuickFieldMask() : 0L);
            if (request.getAutoConfirm() != null) config.setAutoConfirm(request.getAutoConfirm());
            config.setRegistrationCreatedAt(request.getRegistrationCreatedAt());
            config.setRegistrationEndAt(request.getRegistrationEndAt());
        }

        config = configRepository.save(config);
        if (Boolean.TRUE.equals(request.getPublish())) {
            event.setApprovalStatus(ApprovalStatus.VERIFIED);
            eventRepository.save(event);
        }
        return ApiResponse.success(toConfigResponse(config), Boolean.TRUE.equals(request.getPublish())
                ? "Registration configuration published successfully."
                : "Registration configuration created successfully.");
    }

    @Transactional
    public ApiResponse<RegistrationConfigResponse> updateRegistrationConfig(Integer eventId, RegistrationConfigRequest request) {
        Event event = eventRepository.findById(eventId).orElse(null);
        if (event == null) return ApiResponse.failure("Event not found.");
        if (!isOrganizer(event)) return ApiResponse.failure("Only the event organizer can update configuration.");

        String valErr = validateConfigRequest(request);
        if (valErr != null) return ApiResponse.failure(valErr);

        String publishErr = validatePublishRequest(eventId, request);
        if (publishErr != null) return ApiResponse.failure(publishErr);

        RegistrationConfig config = configRepository.findByEventId(eventId).orElse(null);
        if (config == null) {
            config = RegistrationConfig.builder()
                    .event(event)
                    .minTeamMembers(request.getMinTeamMembers())
                    .maxTeamMembers(request.getMaxTeamMembers())
                    .quickFieldMask(request.getQuickFieldMask() != null ? request.getQuickFieldMask() : 0L)
                    .autoConfirm(request.getAutoConfirm() == null || request.getAutoConfirm())
                    .registrationCreatedAt(request.getRegistrationCreatedAt())
                    .registrationEndAt(request.getRegistrationEndAt())
                    .build();
        } else {
            config.setMinTeamMembers(request.getMinTeamMembers());
            config.setMaxTeamMembers(request.getMaxTeamMembers());
            config.setQuickFieldMask(request.getQuickFieldMask() != null ? request.getQuickFieldMask() : 0L);
            if (request.getAutoConfirm() != null) config.setAutoConfirm(request.getAutoConfirm());
            config.setRegistrationCreatedAt(request.getRegistrationCreatedAt());
            config.setRegistrationEndAt(request.getRegistrationEndAt());
        }

        config = configRepository.save(config);
        if (Boolean.TRUE.equals(request.getPublish())) {
            event.setApprovalStatus(ApprovalStatus.VERIFIED);
            eventRepository.save(event);
        }
        return ApiResponse.success(toConfigResponse(config), Boolean.TRUE.equals(request.getPublish())
                ? "Registration configuration published successfully."
                : "Registration configuration updated successfully.");
    }

    @Transactional
    public ApiResponse<RegistrationConfigResponse> updateQuickFieldsConfig(
            Integer eventId, QuickFieldsConfigRequest request) {
        Event event = eventRepository.findById(eventId).orElse(null);
        if (event == null) return ApiResponse.failure("Event not found.");
        if (!isOrganizer(event)) return ApiResponse.failure("Only the event organizer can update configuration.");
        if (request == null || request.getQuickFieldMask() == null
                || !QuickFieldMask.isValidMask(request.getQuickFieldMask())) {
            return ApiResponse.failure("Invalid quickFieldMask provided.");
        }

        RegistrationConfig config = configRepository.findByEventId(eventId).orElse(null);
        if (config == null) {
            return ApiResponse.failure("Registration configuration not found for this event.");
        }
        config.setQuickFieldMask(request.getQuickFieldMask());
        config = configRepository.save(config);
        return ApiResponse.success(toConfigResponse(config), "Quick Fields configuration updated successfully.");
    }

    private String validatePublishRequest(Integer eventId, RegistrationConfigRequest request) {
        if (request == null || !Boolean.TRUE.equals(request.getPublish())) {
            return null;
        }

        boolean hasActiveQuestion = !fieldRepository
                .findByEventIdAndDeletedAtIsNullOrderByFieldOrderAsc(eventId)
                .isEmpty();
        if (!hasActiveQuestion) {
            return "Add at least one registration question before publishing.";
        }
        return null;
    }

    private String validateConfigRequest(RegistrationConfigRequest request) {
        if (request == null) {
            return "Registration configuration is required.";
        }
        if (request.getMinTeamMembers() == null || request.getMinTeamMembers() < 1) {
            return "minTeamMembers must be greater than or equal to 1.";
        }
        if (request.getMaxTeamMembers() == null || request.getMaxTeamMembers() < 1) {
            return "maxTeamMembers must be greater than or equal to 1.";
        }
        if (request.getMaxTeamMembers() < request.getMinTeamMembers()) {
            return "maxTeamMembers must be greater than or equal to minTeamMembers.";
        }
        // Valid modes:
        // 1. Individual only: min == 1, max == 1
        // 2. Individual + Team: min == 1, max > 1
        // 3. Team only: min >= 2, max >= min
        if (!QuickFieldMask.isValidMask(request.getQuickFieldMask())) {
            return "Invalid quickFieldMask provided.";
        }
        // The start/end timestamps are optional. When both are supplied, the
        // registration end must be strictly later than its start.
        if (request.getRegistrationCreatedAt() != null
                && request.getRegistrationEndAt() != null
                && !request.getRegistrationEndAt().isAfter(request.getRegistrationCreatedAt())) {
            return "registrationEndAt must be later than registrationCreatedAt.";
        }
        return null;
    }

// ============================================================
// FIELDS
// ============================================================

    public ApiResponse<List<RegistrationFieldResponse>> getRegistrationFields(
            Integer eventId) {

        Event event = eventRepository.findById(eventId).orElse(null);
        if (event == null) {
            return ApiResponse.failure("Event not found.");
        }

        if (!isOrganizer(event)) {
            return ApiResponse.failure(
                    "Only the event organizer can view registration fields."
            );
        }

        List<RegistrationFieldResponse> response =
                fieldRepository
                        .findByEventIdAndDeletedAtIsNullOrderByFieldOrderAsc(eventId)
                        .stream()
                        .map(this::toFieldResponse)
                        .toList();

        return ApiResponse.success(
                response,
                "Registration fields fetched successfully."
        );
    }

    @Transactional
    public ApiResponse<List<RegistrationFieldResponse>> createRegistrationFields(
            Integer eventId,
            List<RegistrationFieldRequest> requests) {

        Event event = eventRepository.findById(eventId).orElse(null);
        if (event == null) {
            return ApiResponse.failure("Event not found.");
        }
        if (!isOrganizer(event)) {
            return ApiResponse.failure(
                    "Only the event organizer can manage registration fields."
            );
        }
        if (requests == null) {
            return ApiResponse.failure("Registration fields are required.");
        }

        // Validate the complete payload before performing any database writes.
        String validationError = validateAllFieldRequests(requests);
        if (validationError != null) {
            return ApiResponse.failure(validationError);
        }

        List<RegistrationField> savedFields = new ArrayList<>();
        for (RegistrationFieldRequest request : requests) {
            RegistrationField field = RegistrationField.builder()
                    .event(event)
                    .fieldLabel(request.getFieldLabel())
                    .fieldType(request.getFieldType())
                    .required(request.getRequired() != null && request.getRequired())
                    .placeholder(request.getPlaceholder())
                    .fieldOrder(request.getFieldOrder() != null ? request.getFieldOrder() : 0)
                    .individual(request.getIndividual() == null || request.getIndividual())
                    .build();

            field = fieldRepository.save(field);
            saveOptions(field, request.getOptions());
            savedFields.add(field);
        }

        return ApiResponse.success(
                savedFields.stream().map(this::toFieldResponse).toList(),
                "Registration fields created successfully."
        );
    }

    @Transactional
    public ApiResponse<List<RegistrationFieldResponse>> updateRegistrationFields(
            Integer eventId,
            List<RegistrationFieldRequest> requests) {

        Event event = eventRepository.findById(eventId).orElse(null);
        if (event == null) {
            return ApiResponse.failure("Event not found.");
        }
        if (!isOrganizer(event)) {
            return ApiResponse.failure(
                    "Only the event organizer can manage registration fields."
            );
        }
        if (requests == null) {
            return ApiResponse.failure("Registration fields are required.");
        }

        // Validate every field and reject duplicate IDs before loading anything
        // that will subsequently be mutated.
        String validationError = validateAllFieldRequests(requests);
        if (validationError != null) {
            return ApiResponse.failure(validationError);
        }

        Set<Integer> submittedIds = new HashSet<>();
        for (RegistrationFieldRequest request : requests) {
            if (request.getId() != null && !submittedIds.add(request.getId())) {
                return ApiResponse.failure(
                        "Duplicate registration field ID: " + request.getId()
                );
            }
        }

        List<RegistrationField> existingFields =
                fieldRepository.findByEventIdAndDeletedAtIsNullOrderByFieldOrderAsc(eventId);
        Map<Integer, RegistrationField> existingFieldsById = existingFields.stream()
                .collect(Collectors.toMap(RegistrationField::getId, field -> field));

        // Resolve and authorize every submitted ID before the first write.
        for (Integer submittedId : submittedIds) {
            if (!existingFieldsById.containsKey(submittedId)) {
                return ApiResponse.failure("Registration field not found: " + submittedId);
            }
        }

        List<RegistrationField> savedFields = new ArrayList<>();
        for (RegistrationFieldRequest request : requests) {
            RegistrationField field;
            if (request.getId() != null) {
                field = existingFieldsById.get(request.getId());
            } else {
                field = RegistrationField.builder().event(event).build();
            }

            field.setFieldLabel(request.getFieldLabel());
            field.setFieldType(request.getFieldType());
            field.setRequired(request.getRequired() != null && request.getRequired());
            field.setPlaceholder(request.getPlaceholder());
            field.setFieldOrder(request.getFieldOrder() != null ? request.getFieldOrder() : 0);
            field.setIndividual(request.getIndividual() == null || request.getIndividual());
            field.setDeletedAt(null);

            field = fieldRepository.save(field);

            optionRepository.deleteAll(
                    optionRepository.findByFieldIdOrderByOptionOrderAsc(field.getId())
            );
            saveOptions(field, request.getOptions());
            savedFields.add(field);
        }

        // The update endpoint uses full-replacement semantics: omitted active
        // fields are soft-deleted after all submitted fields have been applied.
        for (RegistrationField existing : existingFields) {
            if (!submittedIds.contains(existing.getId())) {
                existing.setDeletedAt(LocalDateTime.now());
                fieldRepository.save(existing);
            }
        }

        return ApiResponse.success(
                savedFields.stream().map(this::toFieldResponse).toList(),
                "Registration fields updated successfully."
        );
    }

    private String validateAllFieldRequests(List<RegistrationFieldRequest> requests) {
        for (int index = 0; index < requests.size(); index++) {
            String validationError = validateFieldRequest(requests.get(index));
            if (validationError != null) {
                return "Field " + (index + 1) + ": " + validationError;
            }
        }
        return null;
    }

    private static final Set<String> SUPPORTED_FIELD_TYPES = Set.of(
            "TEXT",
            "TEXTAREA",
            "LONG_TEXT",
            "PARAGRAPH",
            "NUMBER",
            "PHONE",
            "SELECT",
            "DROPDOWN",
            "MULTISELECT",
            "DATE"
    );

    private static final Set<String> CHOICE_FIELD_TYPES = Set.of(
            "SELECT",
            "DROPDOWN",
            "MULTISELECT"
    );

    private String validateFieldRequest(RegistrationFieldRequest request) {
        if (request == null) {
            return "Registration field cannot be null.";
        }

        String label = request.getFieldLabel();
        if (label == null || label.isBlank()) {
            return "Field label is required.";
        }
        label = label.trim();
        if (label.length() > 255) {
            return "Field label cannot exceed 255 characters.";
        }

        String rawType = request.getFieldType();
        if (rawType == null || rawType.isBlank()) {
            return "Field type is required.";
        }
        String type = rawType.trim().toUpperCase(Locale.ROOT);
        if (!SUPPORTED_FIELD_TYPES.contains(type)) {
            return "Unsupported registration field type: " + rawType;
        }

        String placeholder = request.getPlaceholder();
        if (placeholder != null && placeholder.trim().length() > 255) {
            return "Placeholder cannot exceed 255 characters.";
        }

        if (request.getFieldOrder() != null && request.getFieldOrder() < 0) {
            return "Field order cannot be negative.";
        }

        List<RegistrationFieldRequest.Option> options = request.getOptions();
        if (CHOICE_FIELD_TYPES.contains(type)) {
            if (options == null || options.isEmpty()) {
                return "At least one option is required for " + type + " questions.";
            }

            Set<String> normalizedOptions = new HashSet<>();
            for (RegistrationFieldRequest.Option option : options) {
                if (option == null || option.getOptionValue() == null
                        || option.getOptionValue().isBlank()) {
                    return "Choice question options cannot be empty.";
                }

                String value = option.getOptionValue().trim();
                if (value.length() > 255) {
                    return "Question options cannot exceed 255 characters.";
                }
                if (!normalizedOptions.add(value.toLowerCase(Locale.ROOT))) {
                    return "Duplicate question option: " + value;
                }
            }
        } else if (options != null && !options.isEmpty()) {
            return "Options are only allowed for SELECT, DROPDOWN, and MULTISELECT questions.";
        }

        // Normalize accepted values before persistence. Option order is assigned
        // sequentially by saveOptions(), rather than trusting client-supplied order.
        request.setFieldLabel(label);
        request.setFieldType(type);
        request.setPlaceholder(placeholder == null ? null : placeholder.trim());
        if (options != null) {
            for (RegistrationFieldRequest.Option option : options) {
                if (option != null && option.getOptionValue() != null) {
                    option.setOptionValue(option.getOptionValue().trim());
                }
            }
        }

        return null;
    }

    // ============================================================
    // REGISTRATION RESPONSES
    // ============================================================


    /**
     * Short response used by the host registration list.
     * Important:
     * - Does not fetch registration answers.
     * - Team registrations are represented once, by the team leader.
     * - Individual registrations are represented directly.
     */
    public ApiResponse<List<RegistrationShortResponse>> getEventRegistrations(
            Integer eventId) {

        Event event = eventRepository.findById(eventId).orElse(null);

        if (event == null) {
            return ApiResponse.failure("Event not found.");
        }

        if (!isOrganizer(event)) {
            return ApiResponse.failure(
                    "Only the event organizer can view registrations."
            );
        }

        // Load all teams once, then resolve every leader registration in one
        // batched query instead of issuing one query per team.
        List<EventTeam> teams = teamRepository.findAllByEvent_Id(eventId);

        List<Integer> leaderIds = teams.stream()
                .map(EventTeam::getLeader)
                .filter(Objects::nonNull)
                .map(User::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        Map<Integer, EventRegistration> registrationsByLeaderId =
                leaderIds.isEmpty()
                        ? Map.of()
                        : registrationRepository
                                .findByEventIdAndUserIdIn(eventId, leaderIds)
                                .stream()
                                .filter(registration -> registration.getUser() != null
                                        && registration.getUser().getId() != null)
                                .collect(Collectors.toMap(
                                        registration -> registration.getUser().getId(),
                                        registration -> registration,
                                        (first, ignored) -> first
                                ));

        for (EventTeam team : teams) {
            User leader = team.getLeader();
            EventRegistration leaderRegistration = leader == null
                    || leader.getId() == null
                    ? null
                    : registrationsByLeaderId.get(leader.getId());

            if (leaderRegistration == null
                    || leaderRegistration.getTeam() == null
                    || !Objects.equals(leaderRegistration.getTeam().getId(), team.getId())) {
                return ApiResponse.failure(
                        "A team has an invalid leader registration association. Team ID: "
                                + team.getId());
            }
        }

        // Fetch all team member counts with one grouped query. Empty IN clauses
        // are avoided when the event has no teams.
        List<Integer> teamIds = teams.stream()
                .map(EventTeam::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        Map<Integer, Long> teamCounts = teamIds.isEmpty()
                ? Map.of()
                : registrationRepository.countRegistrationsByTeamIds(
                        eventId,
                        teamIds,
                        RegistrationStatus.HOST_VISIBLE
                )
                        .stream()
                        .filter(row -> row != null && row.length >= 2 && row[0] != null)
                        .collect(Collectors.toMap(
                                row -> ((Number) row[0]).intValue(),
                                row -> ((Number) row[1]).longValue(),
                                (first, ignored) -> first
                        ));

        List<EventRegistration> registrations =
                registrationRepository.findShortRegistrations(
                        eventId,
                        RegistrationStatus.HOST_VISIBLE
                );

        List<RegistrationShortResponse> response = registrations.stream()
                .map(registration -> toShortResponse(registration, teamCounts))
                .toList();

        return ApiResponse.success(
                response,
                "Event registrations fetched successfully."
        );
    }

    /**
     * Detailed response for one clicked registration.
     *
     * Team registration:
     *   team answers
     *   members[]
     *       quickFields[]
     *       individualAnswers[]
     *
     * Individual registration:
     *   team = null
     *   members[0]
     *       quickFields[]
     *       individualAnswers[]
     */
    public ApiResponse<RegistrationDetailResponse> getEventRegistration(
            Integer eventId,
            Integer registrationId) {

        Event event = eventRepository.findById(eventId).orElse(null);

        if (event == null) {
            return ApiResponse.failure("Event not found.");
        }

        if (!isOrganizer(event)) {
            return ApiResponse.failure(
                    "Only the event organizer can view registrations."
            );
        }

        EventRegistration registration =
                registrationRepository
                        .findDetailByIdAndEventId(registrationId, eventId)
                        .orElse(null);

        if (registration == null) {
            return ApiResponse.failure("Registration not found.");
        }
        if (registration.getStatus() == RegistrationStatus.PENDING) {
            return ApiResponse.failure("Draft registrations are not submitted responses.");
        }

        EventTeam team = registration.getTeam();
        List<EventRegistration> members;
        EventRegistration answerOwner = registration;

        if (team == null) {
            members = List.of(registration);
        } else {
            if (team.getLeader() == null || team.getLeader().getId() == null) {
                return ApiResponse.failure(
                        "The team's leader association is invalid."
                );
            }

            if (team.getEvent() == null
                    || !Objects.equals(team.getEvent().getId(), eventId)) {
                return ApiResponse.failure(
                        "The team is not associated with this event."
                );
            }

            members = new ArrayList<>(
                    registrationRepository.findTeamMembersWithDetails(
                            eventId, team.getId())
            );

            Integer leaderId = team.getLeader().getId();
            answerOwner = members.stream()
                    .filter(member -> member.getUser() != null
                            && Objects.equals(member.getUser().getId(), leaderId)
                            && member.getTeam() != null
                            && Objects.equals(member.getTeam().getId(), team.getId()))
                    .findFirst()
                    .orElse(null);

            if (answerOwner == null) {
                return ApiResponse.failure(
                        "The team's leader registration is missing or inconsistent."
                );
            }

            // Keep the leader first because the Android team-detail UI treats
            // the first member as the team leader. List.sort is stable, so the
            // relative order of the remaining members is preserved.
            members.sort(Comparator.comparing(
                    member -> !Objects.equals(
                            member.getUser() == null ? null : member.getUser().getId(),
                            leaderId)
            ));
        }

        return ApiResponse.success(
                toDetailResponse(registration, members, answerOwner),
                "Registration fetched successfully."
        );
    }




    /**
     * Participant-only read access to their own submitted individual response.
     * This deliberately excludes team registrations and never exposes another
     * participant's registration by caller-supplied registration ID.
     */
    @Transactional
    public ApiResponse<RegistrationDetailResponse> getOwnSoloRegistrationDetail(Integer eventId) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) return ApiResponse.failure("User is not authenticated.");

        Event event = eventRepository.findById(eventId).orElse(null);
        if (event == null) return ApiResponse.failure("Event not found.");

        EventRegistration owned = registrationRepository
                .findByEventIdAndUserId(eventId, currentUser.getId()).orElse(null);
        if (owned == null) return ApiResponse.failure("Your registration was not found.");
        if (owned.getTeam() != null)
            return ApiResponse.failure("Team registrations must be opened through the team portal.");
        EventRegistration registration = registrationRepository
                .findDetailByIdAndEventId(owned.getId(), eventId).orElse(null);
        if (registration == null) return ApiResponse.failure("Your registration responses were not found.");
        if (registration.getStatus() == RegistrationStatus.PENDING)
            return ApiResponse.failure("Your registration has not been submitted.");

        return ApiResponse.success(
                toDetailResponse(registration, List.of(registration), registration),
                "Your registration responses fetched successfully."
        );
    }
   private RegistrationShortResponse toShortResponse(
            EventRegistration registration,
            Map<Integer, Long> teamCounts) {

        EventTeam team = registration.getTeam();

        if (team != null) {
            long memberCount = teamCounts.getOrDefault(team.getId(), 0L);

            return RegistrationShortResponse.builder()
                    .registrationId(registration.getId())
                    .type("TEAM")
                    .name(team.getTeamName())
                    .userId(null)
                    .avatarUrl(null)
                    .teamCount((int) memberCount)
                    .email(
                            team.getLeader() != null
                                    ? team.getLeader().getEmail()
                                    : null
                    )
                    .status(registration.getStatus().name())
                    .submittedAt(registration.getSubmittedAt())
                    .build();
        }

        User user = registration.getUser();
        UserProfile profile =
                user != null ? user.getProfile() : null;

        return RegistrationShortResponse.builder()
                .registrationId(registration.getId())
                .type("INDIVIDUAL")
                .name(
                        profile != null && profile.getFullName() != null
                                ? profile.getFullName()
                                : user != null
                                ? user.getUsername()
                                : null
                )
                .userId(user != null ? user.getId() : null)
                .avatarUrl(profile != null ? profile.getAvatarUrl() : null)
                .teamCount(null)
                .email(user != null ? user.getEmail() : null)
                .status(registration.getStatus().name())
                .submittedAt(registration.getSubmittedAt())
                .build();
    }



    /** Participant read access to the submitted response for their own team only. */
    @Transactional
    public ApiResponse<RegistrationDetailResponse> getOwnTeamRegistrationDetail(Integer eventId) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) return ApiResponse.failure("User is not authenticated.");

        Event event = eventRepository.findById(eventId).orElse(null);
        if (event == null) return ApiResponse.failure("Event not found.");

        EventRegistration membership = registrationRepository
                .findByEventIdAndUserId(eventId, currentUser.getId()).orElse(null);
        if (membership == null || membership.getTeam() == null)
            return ApiResponse.failure("You are not a member of a team for this event.");

        EventTeam team = membership.getTeam();
        if (team.getEvent() == null || !Objects.equals(team.getEvent().getId(), eventId))
            return ApiResponse.failure("Your team is not associated with this event.");
        if (team.getLeader() == null || team.getLeader().getId() == null)
            return ApiResponse.failure("The team's leader association is invalid.");

        EventRegistration leaderRegistration = registrationRepository
                .findByEventIdAndUserId(eventId, team.getLeader().getId()).orElse(null);
        if (leaderRegistration == null || leaderRegistration.getTeam() == null
                || !Objects.equals(leaderRegistration.getTeam().getId(), team.getId()))
            return ApiResponse.failure("The team's leader registration is inconsistent.");
        if (leaderRegistration.getStatus() == RegistrationStatus.PENDING)
            return ApiResponse.failure("The team response has not been submitted yet.");

        EventRegistration detailedLeader = registrationRepository
                .findDetailByIdAndEventId(leaderRegistration.getId(), eventId).orElse(null);
        if (detailedLeader == null) return ApiResponse.failure("The team's submitted response was not found.");

        List<EventRegistration> members = new ArrayList<>(
                registrationRepository.findTeamMembersWithDetails(eventId, team.getId()));
        EventRegistration answerOwner = members.stream()
                .filter(member -> member.getUser() != null
                        && Objects.equals(member.getUser().getId(), team.getLeader().getId())
                        && member.getTeam() != null
                        && Objects.equals(member.getTeam().getId(), team.getId()))
                .findFirst().orElse(null);
        if (answerOwner == null)
            return ApiResponse.failure("The team's leader response is missing or inconsistent.");

        return ApiResponse.success(
                toDetailResponse(detailedLeader, members, answerOwner),
                "Your team's submitted response fetched successfully.");
    }

    private RegistrationDetailResponse toDetailResponse(
            EventRegistration registration,
            List<EventRegistration> members,
            EventRegistration answerOwner) {

        Integer eventId = registration.getEvent().getId();

        List<Integer> registrationIds = members.stream()
                .map(EventRegistration::getId)
                .distinct()
                .toList();

        // One batch query for answers belonging to all members.
        Map<Integer, List<RegistrationAnswer>> answersByRegistration =
                registrationIds.isEmpty()
                        ? Map.of()
                        : answerRepository
                        .findByRegistrationIdsWithFields(registrationIds)
                        .stream()
                        .collect(Collectors.groupingBy(
                                answer -> answer.getId()
                                        .getRegistrationId()));

        List<RegistrationDetailResponse.Answer> teamAnswers =
                answersByRegistration
                        .getOrDefault(answerOwner.getId(), List.of())
                        .stream()
                        .filter(answer -> Boolean.FALSE.equals(
                                answer.getField().getIndividual()))
                        .map(this::toAnswerResponse)
                        .toList();

        RegistrationConfig config =
                configRepository.findByEventId(eventId).orElse(null);

        long quickFieldMask = config == null
                || config.getQuickFieldMask() == null
                ? 0L
                : config.getQuickFieldMask();

        List<RegistrationDetailResponse.Member> memberResponses =
                members.stream()
                        .map(member -> toMemberResponse(
                                member,
                                answersByRegistration.getOrDefault(
                                        member.getId(), List.of()),
                                quickFieldMask))
                        .toList();

        return RegistrationDetailResponse.builder()
                .teamAnswers(teamAnswers)
                .members(memberResponses)
                .build();
    }

    private RegistrationDetailResponse.Member toMemberResponse(
            EventRegistration registration,
            List<RegistrationAnswer> answers,
            long quickFieldMask) {

        User user = registration.getUser();

        if (user == null) {
            return null;
        }

        List<RegistrationDetailResponse.Answer> individualAnswers =
                answers.stream()
                        .filter(answer -> Boolean.TRUE.equals(
                                answer.getField().getIndividual()))
                        .map(this::toAnswerResponse)
                        .toList();

        return RegistrationDetailResponse.Member.builder()
                .registrationId(registration.getId())
                .userId(user.getId())
                .displayName(user.getProfile() != null ? user.getProfile().getFullName() : null)
                .avatarUrl(user.getProfile() != null ? user.getProfile().getAvatarUrl() : null)
                .quickFields(getQuickFields(user, quickFieldMask))
                .individualAnswers(individualAnswers)
                .build();
    }

    private RegistrationDetailResponse.Answer toAnswerResponse(
            RegistrationAnswer answer) {

        return RegistrationDetailResponse.Answer.builder()
                .fieldId(answer.getField().getId())
                .fieldLabel(answer.getField().getFieldLabel())
                .fieldType(answer.getField().getFieldType())
                .fieldOrder(answer.getField().getFieldOrder())
                .answer(answer.getAnswer())
                .build();
    }


    private List<RegistrationDetailResponse.QuickField> getQuickFields(
            User user,
            long mask) {

        if (user == null) {
            return List.of();
        }

        UserProfile profile = user.getProfile();

        if (profile == null) {
            return List.of();
        }

        List<RegistrationDetailResponse.QuickField> result =
                new ArrayList<>();

        addQuickField(result, mask, QuickFieldMask.FULL_NAME,
                "FULL_NAME", profile.getFullName());

        addQuickField(result, mask, QuickFieldMask.EMAIL,
                "EMAIL", user.getEmail());

        addQuickField(result, mask, QuickFieldMask.PHONE,
                "PHONE", profile.getPhone());

        addQuickField(result, mask, QuickFieldMask.COURSE,
                "COURSE", profile.getCourseId() != null
                        ? String.valueOf(profile.getCourseId()) : null);

        addQuickField(result, mask, QuickFieldMask.YEAR_BATCH,
                "YEAR_BATCH", profile.getAdmissionYear() != null
                        ? String.valueOf(profile.getAdmissionYear()) : null);

        addQuickField(result, mask, QuickFieldMask.ROLL_NUMBER,
                "ROLL_NUMBER", profile.getRollNumber());

        addQuickField(result, mask, QuickFieldMask.HOSTEL,
                "HOSTEL", profile.getHostelMetadata() != null
                        ? profile.getHostelMetadata().getName() : null);

        addQuickField(result, mask, QuickFieldMask.HOMETOWN,
                "HOMETOWN", profile.getHometown());

        addQuickField(result, mask, QuickFieldMask.GENDER,
                "GENDER", profile.getGender());

        addQuickField(result, mask, QuickFieldMask.DATE_OF_BIRTH,
                "DATE_OF_BIRTH", profile.getDob() != null
                        ? profile.getDob().toString() : null);

        addQuickField(result, mask, QuickFieldMask.GITHUB,
                "GITHUB", profile.getGithub());

        addQuickField(result, mask, QuickFieldMask.LINKEDIN,
                "LINKEDIN", profile.getLinkedin());

        return result;
    }

    private void addQuickField(
            List<RegistrationDetailResponse.QuickField> result,
            long mask,
            long bit,
            String field,
            String value) {

        if ((mask & bit) != 0 && value != null) {
            result.add(
                    RegistrationDetailResponse.QuickField.builder()
                            .field(field)
                            .value(value)
                            .build()
            );
        }
    }

    // ============================================================
    // STATUS APPROVAL / REJECTION
    // ============================================================

    @Transactional
    public ApiResponse<RegistrationResponse> approveRegistration(Integer eventId, Integer registrationId) {
        return updateStatus(eventId, registrationId, RegistrationStatus.CONFIRMED);
    }

    @Transactional
    public ApiResponse<RegistrationResponse> rejectRegistration(Integer eventId, Integer registrationId) {
        return updateStatus(eventId, registrationId, RegistrationStatus.REJECTED);
    }

    private ApiResponse<RegistrationResponse> updateStatus(Integer eventId, Integer registrationId, RegistrationStatus targetStatus) {
        Event event = eventRepository.findById(eventId).orElse(null);
        if (event == null) return ApiResponse.failure("Event not found.");
        if (!isOrganizer(event)) return ApiResponse.failure("Only the event organizer can manage registrations.");

        EventRegistration observed = registrationRepository.findById(registrationId).orElse(null);
        if (observed != null && !observed.getEvent().getId().equals(eventId)) observed = null;
        EventTeam team = observed == null ? null : observed.getTeam();
        if (team != null) team = teamRepository.findByIdForUpdate(team.getId()).orElse(null);
        EventRegistration registration = registrationRepository.findByIdForUpdate(registrationId).orElse(null);
        if (registration != null && !registration.getEvent().getId().equals(eventId)) registration = null;
        if (registration == null) return ApiResponse.failure("Registration not found.");

        List<EventRegistration> affected = List.of(registration);
        if (registration.getTeam() != null) {
            if (team == null || team.getLeader() == null
                    || !team.getLeader().getId().equals(registration.getUser().getId()))
                return ApiResponse.failure("Team status must be managed through its leader registration.");
            EventRegistration leaderRegistration = registrationRepository.findByEventIdAndUserId(
                    eventId, team.getLeader().getId()).orElse(null);
            if (leaderRegistration == null || leaderRegistration.getTeam() == null
                    || !leaderRegistration.getTeam().getId().equals(team.getId()))
                return ApiResponse.failure("The team's leader registration is inconsistent.");
            affected = registrationRepository.findByEventIdAndTeamId(eventId, team.getId());
        }

        for (EventRegistration item : affected) {
            if (item.getStatus() != RegistrationStatus.WAITLISTED)
                return ApiResponse.failure("Only submitted registrations awaiting host approval can be reviewed.");
        }

        if (registration.getStatus() == targetStatus) {
            return ApiResponse.failure("Registration is already " + targetStatus.name());
        }

        for (EventRegistration item : affected) item.setStatus(targetStatus);
        registrationRepository.saveAll(affected);
        if (targetStatus == RegistrationStatus.CONFIRMED) {
            affected.stream().map(item -> item.getUser().getId()).distinct()
                    .forEach(id -> badgeEvaluatorService.evaluateCurrentStatistic(id, StatisticType.EVENTS_REGISTERED));
        }
        return ApiResponse.success(
                RegistrationResponse.builder()
                        .registrationId(registration.getId())
                        .status(targetStatus.name())
                        .build(),
                "Registration status updated to " + targetStatus.name() + " successfully.");
    }

    // ============================================================
    // PRIVATE HELPERS
    // ============================================================

    private boolean isOrganizer(Event event) {
        User currentUser = SecurityUtils.getCurrentUser();
        return currentUser != null && event.getCreator() != null && currentUser.getId().equals(event.getCreator().getId());
    }

    private void saveOptions(RegistrationField field, List<RegistrationFieldRequest.Option> options) {
        if (options == null) return;
        for (int index = 0; index < options.size(); index++) {
            RegistrationFieldRequest.Option req = options.get(index);
            optionRepository.save(RegistrationFieldOption.builder()
                    .field(field)
                    .optionValue(req.getOptionValue())
                    .optionOrder(index)
                    .build());
        }
    }

    private RegistrationConfigResponse toConfigResponse(RegistrationConfig config) {
        return RegistrationConfigResponse.builder()
                .eventId(config.getEventId())
                .minTeamMembers(config.getMinTeamMembers())
                .maxTeamMembers(config.getMaxTeamMembers())
                .quickFieldMask(config.getQuickFieldMask())
                .autoConfirm(config.getAutoConfirm() == null || config.getAutoConfirm())
                .registrationCreatedAt(config.getRegistrationCreatedAt())
                .registrationEndAt(config.getRegistrationEndAt())
                .build();
    }

    private RegistrationFieldResponse toFieldResponse(RegistrationField field) {
        List<RegistrationFieldResponse.Option> options = optionRepository.findByFieldIdOrderByOptionOrderAsc(field.getId())
                .stream().map(opt -> RegistrationFieldResponse.Option.builder()
                        .id(opt.getId())
                        .optionValue(opt.getOptionValue())
                        .optionOrder(opt.getOptionOrder())
                        .build()).toList();

        return RegistrationFieldResponse.builder()
                .id(field.getId())
                .fieldLabel(field.getFieldLabel())
                .fieldType(field.getFieldType())
                .required(field.getRequired())
                .placeholder(field.getPlaceholder())
                .fieldOrder(field.getFieldOrder())
                .individual(field.getIndividual())
                .options(options)
                .build();
    }

}

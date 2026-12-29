package com.campus.Campus_Connect.features.registration.service;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.common.security.SecurityUtils;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.entity.EventTeam;
import com.campus.Campus_Connect.features.event.entity.enums.ApprovalStatus;
import com.campus.Campus_Connect.features.event.entity.enums.EventState;
import com.campus.Campus_Connect.features.event.entity.enums.RegistrationType;
import com.campus.Campus_Connect.features.event.repository.EventRepository;
import com.campus.Campus_Connect.features.event.repository.EventTeamRepository;
import com.campus.Campus_Connect.features.event.security.EventVisibilityAccessService;
import com.campus.Campus_Connect.features.registration.dto.request.RegistrationRequest;
import com.campus.Campus_Connect.features.registration.dto.request.AnswerType;
import com.campus.Campus_Connect.features.registration.dto.request.SaveRegistrationAnswersRequest;
import com.campus.Campus_Connect.features.registration.dto.request.CreateTeamJoinRequest;
import com.campus.Campus_Connect.features.registration.dto.request.CreateTeamInvitationRequest;
import com.campus.Campus_Connect.features.registration.dto.response.RegistrationFieldResponse;
import com.campus.Campus_Connect.features.registration.dto.response.AvailableTeamResponse;
import com.campus.Campus_Connect.features.registration.dto.response.RegistrationResponse;
import com.campus.Campus_Connect.features.registration.dto.response.SavedRegistrationAnswerResponse;
import com.campus.Campus_Connect.features.registration.dto.response.TeamRequestResponse;
import com.campus.Campus_Connect.features.registration.dto.response.ParticipantRegistrationConfigResponse;
import com.campus.Campus_Connect.features.registration.dto.response.TeamPortalResponse;
import com.campus.Campus_Connect.features.registration.dto.response.TeamCandidateResponse;
import com.campus.Campus_Connect.features.event.dto.response.TeamMemberResponse;
import com.campus.Campus_Connect.features.metadata.courses.CourseRepository;
import com.campus.Campus_Connect.common.academic.AcademicStatusCalculator;
import com.campus.Campus_Connect.features.registration.entity.*;
import com.campus.Campus_Connect.features.registration.entity.enums.RegistrationStatus;
import com.campus.Campus_Connect.features.registration.entity.enums.TeamRequestInitiator;
import com.campus.Campus_Connect.features.registration.entity.enums.TeamRequestStatus;
import com.campus.Campus_Connect.features.registration.repository.*;
import com.campus.Campus_Connect.features.honor.enums.StatisticType;
import com.campus.Campus_Connect.features.honor.service.BadgeEvaluatorService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserRegistrationService {
    private final EventRepository eventRepository;
    private final RegistrationConfigRepository configRepository;
    private final EventRegistrationRepository registrationRepository;
    private final RegistrationFieldRepository fieldRepository;
    private final RegistrationAnswerRepository answerRepository;
    private final RegistrationFieldOptionRepository optionRepository;
    private final EventTeamRepository teamRepository;
    private final TeamRequestRepository teamRequestRepository;
    private final EventVisibilityAccessService eventVisibilityAccessService;
    private final BadgeEvaluatorService badgeEvaluatorService;
    private final CourseRepository courseRepository;

    /** Initializes only the participant's draft. Team choice and answers are separate resumable steps. */
    @Transactional
    public ApiResponse<RegistrationResponse> registerForEvent(Integer eventId, RegistrationRequest ignored) {
        User user = currentParticipant();
        if (user == null) return ApiResponse.failure("User is not authenticated.");
        Event event = eventVisibilityAccessService.findVisibleEventForCurrentViewer(eventId).orElse(null);
        if (event == null) return ApiResponse.failure("Event not found.");
        if (event.getApprovalStatus() != ApprovalStatus.VERIFIED
                || event.getEventState() == EventState.CANCELLED
                || event.getRegistrationType() != RegistrationType.THROUGH_APP)
            return ApiResponse.failure("This event is not accepting in-app registrations.");
        RegistrationConfig config = configRepository.findByEventId(eventId).orElse(null);
        if (config == null) return ApiResponse.failure("Registration is not configured for this event.");
        Instant now = Instant.now();
        if (config.getRegistrationCreatedAt() != null && now.isBefore(config.getRegistrationCreatedAt()))
            return ApiResponse.failure("Registration has not opened yet.");
        if (config.getRegistrationEndAt() != null && now.isAfter(config.getRegistrationEndAt()))
            return ApiResponse.failure("Registration has closed.");

        registrationRepository.insertDraftIfAbsent(eventId, user.getId());
        EventRegistration registration = registrationRepository.findByEventIdAndUserId(eventId, user.getId()).orElse(null);
        if (registration == null) return ApiResponse.failure("Could not initialize registration.");
        if (registration.getStatus() != RegistrationStatus.PENDING)
            return ApiResponse.failure("This registration has already been submitted and cannot be resumed as a draft.");
        return ApiResponse.success(toResponse(registration), "Registration draft created.");
    }

    public ApiResponse<ParticipantRegistrationConfigResponse> getParticipantConfig(Integer eventId) {
        Event event = eventVisibilityAccessService.findVisibleEventForCurrentViewer(eventId).orElse(null);
        if (event == null) return ApiResponse.failure("Event not found.");
        if (event.getApprovalStatus() != ApprovalStatus.VERIFIED)
            return ApiResponse.failure("Event is not published.");
        RegistrationConfig config = configRepository.findByEventId(eventId).orElse(null);
        if (config == null) return ApiResponse.failure("Registration is not configured for this event.");
        return ApiResponse.success(ParticipantRegistrationConfigResponse.builder()
                .eventId(eventId).minTeamMembers(config.getMinTeamMembers())
                .maxTeamMembers(config.getMaxTeamMembers())
                .registrationCreatedAt(config.getRegistrationCreatedAt())
                .registrationEndAt(config.getRegistrationEndAt()).build(), "Participant registration rules fetched.");
    }

    /** Read-only check. The unique database index remains the final authority during creation. */
    public ApiResponse<Boolean> isTeamNameAvailable(Integer eventId, String teamName) {
        User user = currentParticipant();
        if (user == null) return ApiResponse.failure("User is not authenticated.");
        if (teamName == null || teamName.trim().length() < 3 || teamName.trim().length() > 100)
            return ApiResponse.failure("Team name must be between 3 and 100 characters.");
        EventRegistration registration = registrationRepository.findByEventIdAndUserId(eventId, user.getId()).orElse(null);
        if (registration == null) return ApiResponse.failure("Start registration before checking a team name.");
        String eligibilityError = validateRegistrationEligibility(registration);
        if (eligibilityError != null) return ApiResponse.failure(eligibilityError);
        RegistrationConfig config = configRepository.findByEventId(eventId).orElse(null);
        if (config == null || config.getMaxTeamMembers() <= 1)
            return ApiResponse.failure("Teams are not available for this event.");
        if (registration.getTeam() != null) return ApiResponse.failure("Registration is already assigned to a team.");
        return ApiResponse.success(!teamRepository.existsByEvent_IdAndTeamNameIgnoreCase(eventId, teamName.trim()),
                "Team name availability checked.");
    }

    @Transactional
    public ApiResponse<TeamPortalResponse> getMyTeam(Integer eventId) {
        User user = currentParticipant();
        if (user == null) return ApiResponse.failure("User is not authenticated.");
        EventRegistration registration = registrationRepository.findByEventIdAndUserId(eventId, user.getId()).orElse(null);
        if (registration == null || registration.getTeam() == null)
            return ApiResponse.failure("You are not assigned to a team for this event.");
        EventTeam team = registration.getTeam();
        if (!team.getEvent().getId().equals(eventId))
            return ApiResponse.failure("Team and registration do not belong to the same event.");
        EventRegistration leaderRegistration = team.getLeader() == null ? null
                : registrationRepository.findByEventIdAndUserId(eventId, team.getLeader().getId()).orElse(null);
        if (leaderRegistration == null || leaderRegistration.getTeam() == null
                || !leaderRegistration.getTeam().getId().equals(team.getId()))
            return ApiResponse.failure("The team's leader registration is inconsistent.");
        RegistrationConfig config = configRepository.findByEventId(eventId).orElse(null);
        int memberCount = (int) registrationRepository.countByEventIdAndTeamIdAndStatusIn(eventId, team.getId(),
                List.of(RegistrationStatus.PENDING, RegistrationStatus.WAITLISTED, RegistrationStatus.CONFIRMED));
        boolean isLeader = team.getLeader().getId().equals(user.getId());
        List<TeamRequestResponse> requests = isLeader
                ? teamRequestRepository.findByTeam_IdOrderByCreatedAtDesc(team.getId()).stream()
                    .filter(req -> req.getInitiatedBy() == TeamRequestInitiator.PARTICIPANT
                            && req.getStatus() == TeamRequestStatus.PENDING)
                    .map(this::toTeamRequestResponse).toList()
                : List.of();
        TeamPortalResponse data = TeamPortalResponse.builder()
                .teamId(team.getId()).leaderUserId(team.getLeader().getId()).teamName(team.getTeamName())
                .leaderName(team.getLeader().getUsername()).memberCount(memberCount)
                .minMembers(config == null ? 1 : config.getMinTeamMembers())
                .maxMembers(config == null ? 1 : config.getMaxTeamMembers())
                .status(leaderRegistration.getStatus().name()).currentUserIsLeader(isLeader)
                .registrationOpen(!isRegistrationDeadlinePassed(eventId))
                .pendingJoinRequests(requests)
                .memberNames(registrationRepository.findTeamMembersWithDetails(eventId, team.getId()).stream()
                        .filter(member -> List.of(RegistrationStatus.PENDING, RegistrationStatus.WAITLISTED, RegistrationStatus.CONFIRMED)
                                .contains(member.getStatus()))
                        .map(member -> member.getUser().getProfile() != null
                                && member.getUser().getProfile().getFullName() != null
                                && !member.getUser().getProfile().getFullName().isBlank()
                                ? member.getUser().getProfile().getFullName()
                                : member.getUser().getUsername())
                        .distinct().toList())
                .members(toTeamMemberResponses(eventId, team.getId(), team.getLeader().getId()))
                .build();
        return ApiResponse.success(data, "Team portal loaded.");
    }

    private List<TeamMemberResponse> toTeamMemberResponses(Integer eventId, Integer teamId, Integer leaderUserId) {
        return registrationRepository.findTeamMembersWithDetails(eventId, teamId).stream()
                .filter(member -> List.of(RegistrationStatus.PENDING, RegistrationStatus.WAITLISTED,
                        RegistrationStatus.CONFIRMED).contains(member.getStatus()))
                .map(member -> {
                    var user = member.getUser();
                    var profile = user.getProfile();
                    Integer courseId = profile == null ? null : profile.getCourseId();
                    Integer admissionYear = profile == null ? null : profile.getAdmissionYear();
                    String academicStatus = courseId == null || admissionYear == null ? null
                            : courseRepository.findById(courseId)
                                .map(course -> AcademicStatusCalculator.currentStatus(admissionYear,
                                        course.getDurationYears(), java.time.Clock.systemDefaultZone()))
                                .map(com.campus.Campus_Connect.common.academic.AcademicStatus::apiValue)
                                .orElse(null);
                    String name = profile != null && profile.getFullName() != null
                            && !profile.getFullName().isBlank() ? profile.getFullName() : user.getUsername();
                    return TeamMemberResponse.builder()
                            .registrationId(member.getId())
                            .userId(user.getId())
                            .name(name)
                            .courseId(courseId)
                            .courseName(courseId == null ? null : courseRepository.findById(courseId).map(com.campus.Campus_Connect.features.metadata.courses.entity.Course::getProgram).orElse(null))
                            .admissionYear(admissionYear)
                            .academicStatus(academicStatus)
                            .avatarUrl(profile == null ? null : profile.getAvatarUrl())
                            .leader(leaderUserId != null && leaderUserId.equals(user.getId()))
                            .build();
                }).toList();
    }

    @Transactional
    public ApiResponse<List<TeamCandidateResponse>> getTeamCandidates(Integer eventId, String query) {
        User user = currentParticipant();
        if (user == null) return ApiResponse.failure("User is not authenticated.");
        EventRegistration leaderRegistration = registrationRepository.findByEventIdAndUserId(eventId, user.getId()).orElse(null);
        EventTeam team = leaderRegistration == null ? null : leaderRegistration.getTeam();
        if (team == null || team.getLeader() == null || !team.getLeader().getId().equals(user.getId()))
            return ApiResponse.failure("Only a team leader can search for invite candidates.");
        if (isRegistrationDeadlinePassed(eventId))
            return ApiResponse.failure("The registration deadline has passed. Team invitations are closed.");
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase();
        List<TeamCandidateResponse> candidates = registrationRepository.findByEventId(eventId).stream()
                .filter(candidate -> candidate.getStatus() == RegistrationStatus.PENDING
                        && candidate.getTeam() == null
                        && !candidate.getUser().getId().equals(user.getId()))
                .filter(candidate -> teamRequestRepository.findByRegistration_IdAndTeam_IdAndStatus(
                        candidate.getId(), team.getId(), TeamRequestStatus.PENDING).isEmpty())
                .map(candidate -> {
                    String name = candidate.getUser().getProfile() != null
                            && candidate.getUser().getProfile().getFullName() != null
                            ? candidate.getUser().getProfile().getFullName() : candidate.getUser().getUsername();
                    var profile = candidate.getUser().getProfile();
                    Integer courseId = profile == null ? null : profile.getCourseId();
                    Integer admissionYear = profile == null ? null : profile.getAdmissionYear();
                    String courseName = courseId == null ? null : courseRepository.findById(courseId)
                            .map(com.campus.Campus_Connect.features.metadata.courses.entity.Course::getProgram)
                            .orElse(null);
                    String academicStatus = courseId == null || admissionYear == null ? null
                            : courseRepository.findById(courseId)
                                .map(course -> AcademicStatusCalculator.currentStatus(admissionYear,
                                        course.getDurationYears(), java.time.Clock.systemDefaultZone()))
                                .map(com.campus.Campus_Connect.common.academic.AcademicStatus::apiValue)
                                .orElse(null);
                    return TeamCandidateResponse.builder().registrationId(candidate.getId())
                            .userId(candidate.getUser().getId()).displayName(name)
                            .avatarUrl(profile == null ? null : profile.getAvatarUrl())
                            .courseId(courseId).courseName(courseName).admissionYear(admissionYear)
                            .academicStatus(academicStatus).build();
                })
                .filter(candidate -> normalizedQuery.isBlank()
                        || candidate.getDisplayName().toLowerCase().contains(normalizedQuery))
                .toList();
        return ApiResponse.success(candidates, "Team invitation candidates fetched.");
    }

    public ApiResponse<List<RegistrationFieldResponse>> getPublishedFields(Integer eventId, Boolean individual) {
        Event event = eventVisibilityAccessService.findVisibleEventForCurrentViewer(eventId).orElse(null);
        if (event == null) return ApiResponse.failure("Event not found.");
        if (event.getApprovalStatus() != ApprovalStatus.VERIFIED) return ApiResponse.failure("Event is not published.");
        List<RegistrationFieldResponse> fields = fieldRepository
                .findByEventIdAndDeletedAtIsNullOrderByFieldOrderAsc(eventId).stream()
                .filter(f -> individual == null || Boolean.valueOf(individual).equals(f.getIndividual()))
                .map(f -> RegistrationFieldResponse.builder().id(f.getId()).fieldLabel(f.getFieldLabel())
                        .fieldType(f.getFieldType()).required(f.getRequired()).placeholder(f.getPlaceholder())
                        .fieldOrder(f.getFieldOrder()).individual(f.getIndividual())
                        .options(optionRepository.findByFieldIdOrderByOptionOrderAsc(f.getId()).stream()
                                .map(o -> RegistrationFieldResponse.Option.builder().id(o.getId())
                                        .optionValue(o.getOptionValue()).optionOrder(o.getOptionOrder()).build()).toList())
                        .build()).toList();
        return ApiResponse.success(fields, "Registration fields fetched.");
    }

    @Transactional
    public ApiResponse<List<AvailableTeamResponse>> getAvailableTeams(Integer eventId, String search) {
        User user = currentParticipant();
        if (user == null) return ApiResponse.failure("User is not authenticated.");
        Event event = eventRepository.findById(eventId).orElse(null);
        if (event == null) return ApiResponse.failure("Event not found.");
        EventRegistration registration = registrationRepository.findByEventIdAndUserId(eventId, user.getId()).orElse(null);
        if (registration == null) return ApiResponse.failure("Start registration before browsing teams.");
        if (!List.of(RegistrationStatus.PENDING, RegistrationStatus.WAITLISTED, RegistrationStatus.CONFIRMED)
                .contains(registration.getStatus()))
            return ApiResponse.failure("This registration cannot browse teams.");
        RegistrationConfig config = configRepository.findByEventId(eventId).orElse(null);
        if (config == null || config.getMaxTeamMembers() <= 1)
            return ApiResponse.failure("Teams are not available for this event.");
        String query = search == null ? "" : search.trim().toLowerCase();
        List<AvailableTeamResponse> teams = teamRepository.findAllByEvent_Id(eventId).stream()
                .filter(team -> team.getTeamName().toLowerCase().contains(query))
                .map(team -> {
                    int count = (int) registrationRepository.countByEventIdAndTeamIdAndStatusIn(eventId, team.getId(),
                            List.of(RegistrationStatus.PENDING, RegistrationStatus.WAITLISTED, RegistrationStatus.CONFIRMED));
                    List<String> memberNames = registrationRepository.findTeamMembersWithDetails(eventId, team.getId()).stream()
                            .filter(member -> List.of(RegistrationStatus.PENDING, RegistrationStatus.WAITLISTED, RegistrationStatus.CONFIRMED)
                                    .contains(member.getStatus()))
                            .map(member -> member.getUser().getProfile() != null
                                    && member.getUser().getProfile().getFullName() != null
                                    && !member.getUser().getProfile().getFullName().isBlank()
                                    ? member.getUser().getProfile().getFullName()
                                    : member.getUser().getUsername())
                            .distinct().toList();
                    return AvailableTeamResponse.builder().teamId(team.getId()).teamName(team.getTeamName())
                            .memberCount(count).capacity(config.getMaxTeamMembers())
                            .leaderName(team.getLeader() == null ? null : team.getLeader().getUsername())
                            .memberNames(memberNames)
                            .members(toTeamMemberResponses(eventId, team.getId(),
                                    team.getLeader() == null ? null : team.getLeader().getId()))
                            .build();
                }).toList();
        return ApiResponse.success(teams, "Available teams fetched.");
    }

    @Transactional
    public ApiResponse<RegistrationResponse> saveAnswers(Integer registrationId, SaveRegistrationAnswersRequest request) {
        if (request == null || request.getType() == null)
            return ApiResponse.failure("Answer type is required.");

        User user = currentParticipant();
        if (user == null || registrationId == null)
            return ApiResponse.failure("Editable registration not found.");
        EventRegistration registration = registrationRepository.findById(registrationId).orElse(null);
        if (registration == null || registration.getStatus() != RegistrationStatus.PENDING)
            return ApiResponse.failure("Editable registration not found.");

        boolean individual = request.getType() == AnswerType.INDIVIDUAL;
        EventRegistration answerRegistration = registration;
        if (individual) {
            if (!registration.getUser().getId().equals(user.getId()))
                return ApiResponse.failure("Editable registration not found.");
        } else {
            EventTeam assignedTeam = registration.getTeam();
            if (assignedTeam == null) {
                RegistrationConfig config = configRepository.findByEventId(registration.getEvent().getId()).orElse(null);
                if (!registration.getUser().getId().equals(user.getId()) || config == null || config.getMinTeamMembers() > 1)
                    return ApiResponse.failure("Only an eligible solo participant can save shared answers without a team.");
            } else {
                if (assignedTeam.getLeader() == null
                        || !assignedTeam.getLeader().getId().equals(user.getId())
                        || !assignedTeam.getEvent().getId().equals(registration.getEvent().getId()))
                    return ApiResponse.failure("Only the assigned team's leader can save team answers.");
                answerRegistration = registrationRepository.findByEventIdAndUserId(
                        registration.getEvent().getId(), user.getId()).orElse(null);
                if (answerRegistration == null || answerRegistration.getTeam() == null
                        || !answerRegistration.getTeam().getId().equals(assignedTeam.getId()))
                    return ApiResponse.failure("The team leader's registration is not assigned to this team.");
            }
        }
        final EventRegistration answerTarget = answerRegistration;

        List<SaveRegistrationAnswersRequest.Answer> submitted = request.getAnswers() == null
                ? List.of() : request.getAnswers();
        List<RegistrationField> fields = fieldRepository
                .findByEventIdAndDeletedAtIsNullOrderByFieldOrderAsc(registration.getEvent().getId());
        // Validate the whole batch before writing anything so an invalid later field cannot
        // leave a partially applied answer update.
        for (SaveRegistrationAnswersRequest.Answer answer : submitted) {
            if (answer == null || answer.getFieldId() == null) return ApiResponse.failure("Every answer requires a fieldId.");
            RegistrationField field = fields.stream().filter(f -> f.getId().equals(answer.getFieldId())).findFirst().orElse(null);
            if (field == null || Boolean.TRUE.equals(field.getIndividual()) != individual)
                return ApiResponse.failure("Invalid registration field ID: " + answer.getFieldId());
            String value = answer.getAnswer();
            if (value == null || value.isBlank()) {
                if (Boolean.TRUE.equals(field.getRequired())) return ApiResponse.failure("Required field missing: " + field.getFieldLabel());
                continue;
            }
            if (value.length() > 10000) return ApiResponse.failure("Answer is too long for " + field.getFieldLabel());
            if (value.startsWith("registration-file:")) {
                String type = field.getFieldType() == null ? "" : field.getFieldType().toUpperCase();
                return ApiResponse.failure(type.equals("FILE")
                        ? "Upload the file using the registration file upload control."
                        : "File references can only be saved through the file upload endpoint.");
            }
            String type = field.getFieldType() == null ? "" : field.getFieldType().toUpperCase();
            try {
                if (type.equals("NUMBER")) new java.math.BigDecimal(value);
                if (type.equals("DATE")) LocalDate.parse(value);
            } catch (NumberFormatException | DateTimeParseException invalid) {
                return ApiResponse.failure("Answer has an invalid format for " + field.getFieldLabel());
            }
            if (type.equals("SELECT") || type.equals("MULTISELECT") || type.contains("DROPDOWN") || type.contains("CHOICE")) {
                List<String> allowed = optionRepository.findByFieldIdOrderByOptionOrderAsc(field.getId()).stream()
                        .map(RegistrationFieldOption::getOptionValue).toList();
                List<String> chosen = type.equals("MULTISELECT") ? List.of(value.split(",")) : List.of(value);
                if (chosen.stream().map(String::trim).anyMatch(v -> !allowed.contains(v)))
                    return ApiResponse.failure("Answer is not an allowed option for " + field.getFieldLabel());
            }
        }
        for (SaveRegistrationAnswersRequest.Answer answer : submitted) {
            if (answer == null || answer.getFieldId() == null) return ApiResponse.failure("Every answer requires a fieldId.");
            RegistrationField field = fields.stream().filter(f -> f.getId().equals(answer.getFieldId())).findFirst().orElse(null);
            if (field == null || Boolean.TRUE.equals(field.getIndividual()) != individual)
                return ApiResponse.failure("Invalid registration field ID: " + answer.getFieldId());
            String value = answer.getAnswer();
            if (value == null || value.isBlank()) {
                if (Boolean.TRUE.equals(field.getRequired())) return ApiResponse.failure("Required field missing: " + field.getFieldLabel());
                answerRepository.findById(new RegistrationAnswerId(answerTarget.getId(), field.getId()))
                        .ifPresent(answerRepository::delete);
                continue;
            }
            if (value.length() > 10000) return ApiResponse.failure("Answer is too long for " + field.getFieldLabel());
            RegistrationAnswerId answerId = new RegistrationAnswerId(answerTarget.getId(), field.getId());
            RegistrationAnswer persisted = answerRepository.findById(answerId).orElseGet(() -> RegistrationAnswer.builder()
                    .id(answerId).registration(answerTarget).field(field).build());
            persisted.setAnswer(value);
            answerRepository.save(persisted);
        }
        return ApiResponse.success(toResponse(answerTarget), "Answers saved.");
    }

    @Transactional
    public ApiResponse<RegistrationResponse> createTeam(Integer registrationId, String teamName) {
        EventRegistration r = ownedEditable(registrationId);
        if (r == null) return ApiResponse.failure("Editable registration not found.");
        RegistrationConfig config = configRepository.findByEventId(r.getEvent().getId()).orElse(null);
        if (config == null || config.getMaxTeamMembers() <= 1) return ApiResponse.failure("Teams are not allowed for this event.");
        String eligibilityError = validateRegistrationEligibility(r);
        if (eligibilityError != null) return ApiResponse.failure(eligibilityError);
        if (r.getTeam() != null) return ApiResponse.failure("Registration is already assigned to a team.");
        if (teamName == null || teamName.trim().length() < 3 || teamName.trim().length() > 100)
            return ApiResponse.failure("Team name must be between 3 and 100 characters.");
        if (teamRepository.existsByEvent_IdAndTeamNameIgnoreCase(r.getEvent().getId(), teamName.trim()))
            return ApiResponse.failure("Team name is already taken for this event.");
        if (teamRepository.existsByEvent_IdAndLeader_Id(r.getEvent().getId(), r.getUser().getId()))
            return ApiResponse.failure("You already lead a team for this event.");
        EventTeam team = teamRepository.save(EventTeam.builder().event(r.getEvent()).teamName(teamName.trim()).leader(r.getUser()).build());
        r.setTeam(team);
        return ApiResponse.success(toResponse(r), "Team created and leader membership established.");
    }

    @Transactional
    public ApiResponse<TeamRequestResponse> createTeamJoinRequest(Integer registrationId, CreateTeamJoinRequest request) {
        User user = currentParticipant();
        if (user == null) return ApiResponse.failure("User is not authenticated.");
        if (request == null || request.getTeamId() == null) return ApiResponse.failure("teamId is required.");
        EventRegistration registration = registrationRepository.findByIdForUpdate(registrationId).orElse(null);
        if (registration == null || !registration.getUser().getId().equals(user.getId()))
            return ApiResponse.failure("Registration not found.");
        String eligibilityError = validateRegistrationEligibility(registration);
        if (eligibilityError != null) return ApiResponse.failure(eligibilityError);
        if (registration.getTeam() != null) return ApiResponse.failure("Registration is already assigned to a team.");

        EventTeam team = teamRepository.findById(request.getTeamId()).orElse(null);
        if (team == null) return ApiResponse.failure("Team not found.");
        if (!team.getEvent().getId().equals(registration.getEvent().getId()))
            return ApiResponse.failure("Team and registration must belong to the same event.");
        if (team.getLeader().getId().equals(user.getId())) return ApiResponse.failure("You already lead this team.");
        EventRegistration leaderRegistration = registrationRepository.findByEventIdAndUserId(
                registration.getEvent().getId(), team.getLeader().getId()).orElse(null);
        if (leaderRegistration == null || leaderRegistration.getTeam() == null
                || !leaderRegistration.getTeam().getId().equals(team.getId())
                || leaderRegistration.getStatus() == RegistrationStatus.REJECTED)
            return ApiResponse.failure("This team is not accepting new members.");
        if (isRegistrationDeadlinePassed(registration.getEvent().getId()))
            return ApiResponse.failure("The registration deadline has passed. Team requests are closed.");
        RegistrationConfig config = configRepository.findByEventId(registration.getEvent().getId()).orElse(null);
        if (config == null || config.getMaxTeamMembers() <= 1) return ApiResponse.failure("Teams are not available for this event.");

        // A participant may have pending requests with multiple teams. Only prevent
        // duplicate/conflicting requests for this same team.
        TeamRequest pending = teamRequestRepository.findByRegistration_IdAndTeam_IdAndStatus(
                registrationId, team.getId(), TeamRequestStatus.PENDING).orElse(null);
        if (pending != null) {
            if (pending.getInitiatedBy() == TeamRequestInitiator.PARTICIPANT)
                return ApiResponse.success(toTeamRequestResponse(pending), "Join request is already pending.");
            return ApiResponse.failure("This team has already invited you.");
        }
        long currentMembers = registrationRepository.countByEventIdAndTeamIdAndStatusIn(
                registration.getEvent().getId(), team.getId(),
                List.of(RegistrationStatus.PENDING, RegistrationStatus.WAITLISTED, RegistrationStatus.CONFIRMED));
        if (currentMembers >= config.getMaxTeamMembers()) return ApiResponse.failure("Team is full.");
        TeamRequest saved = teamRequestRepository.save(TeamRequest.builder().team(team).registration(registration)
                .initiatedBy(TeamRequestInitiator.PARTICIPANT).status(TeamRequestStatus.PENDING).build());
        return ApiResponse.success(toTeamRequestResponse(saved), "Team join request created.");
    }

    @Transactional
    public ApiResponse<TeamRequestResponse> createTeamInvitation(Integer teamId, CreateTeamInvitationRequest request) {
        User leader = currentParticipant();
        if (leader == null) return ApiResponse.failure("User is not authenticated.");
        if (request == null || request.getRegistrationId() == null) return ApiResponse.failure("registrationId is required.");
        EventTeam team = teamRepository.findById(teamId).orElse(null);
        if (team == null) return ApiResponse.failure("Team not found.");
        if (team.getLeader() == null || !team.getLeader().getId().equals(leader.getId()))
            return ApiResponse.failure("Only the team leader can send invitations.");

        EventRegistration leaderRegistration = registrationRepository.findByEventIdAndUserId(
                team.getEvent().getId(), leader.getId()).orElse(null);
        if (leaderRegistration == null || leaderRegistration.getTeam() == null
                || !leaderRegistration.getTeam().getId().equals(team.getId())
                || leaderRegistration.getStatus() == RegistrationStatus.REJECTED)
            return ApiResponse.failure("This team is not accepting invitations.");
        if (isRegistrationDeadlinePassed(team.getEvent().getId()))
            return ApiResponse.failure("The registration deadline has passed. Team invitations are closed.");

        EventRegistration registration = registrationRepository.findByIdForUpdate(request.getRegistrationId()).orElse(null);
        if (registration == null) return ApiResponse.failure("Participant registration not found.");
        String eligibilityError = validateRegistrationEligibility(registration);
        if (eligibilityError != null) return ApiResponse.failure(eligibilityError);
        if (!team.getEvent().getId().equals(registration.getEvent().getId()))
            return ApiResponse.failure("Team and registration must belong to the same event.");
        long currentMembers = registrationRepository.countByEventIdAndTeamIdAndStatusIn(
                registration.getEvent().getId(), team.getId(),
                List.of(RegistrationStatus.PENDING, RegistrationStatus.WAITLISTED, RegistrationStatus.CONFIRMED));
        if (currentMembers >= configRepository.findByEventId(registration.getEvent().getId())
                .map(RegistrationConfig::getMaxTeamMembers).orElse(1))
            return ApiResponse.failure("Team is full.");
        if (registration.getUser().getId().equals(leader.getId())) return ApiResponse.failure("You cannot invite yourself.");
        if (registration.getTeam() != null) return ApiResponse.failure("Participant is already assigned to a team.");

        // Keep invitations idempotent for this team without blocking requests to
        // other teams.
        TeamRequest pending = teamRequestRepository.findByRegistration_IdAndTeam_IdAndStatus(
                registration.getId(), team.getId(), TeamRequestStatus.PENDING).orElse(null);
        if (pending != null) {
            if (pending.getInitiatedBy() == TeamRequestInitiator.LEADER)
                return ApiResponse.success(toTeamRequestResponse(pending), "Invitation is already pending.");
            return ApiResponse.failure("This participant has already requested to join your team.");
        }
        TeamRequest saved = teamRequestRepository.save(TeamRequest.builder().team(team).registration(registration)
                .initiatedBy(TeamRequestInitiator.LEADER).status(TeamRequestStatus.PENDING).build());
        return ApiResponse.success(toTeamRequestResponse(saved), "Team invitation created.");
    }

    @Transactional
    public ApiResponse<List<TeamRequestResponse>> getMyTeamRequests() {
        User user = currentParticipant();
        if (user == null) return ApiResponse.failure("User is not authenticated.");
        return ApiResponse.success(teamRequestRepository.findByRegistration_User_IdOrderByCreatedAtDesc(user.getId())
                .stream().map(this::toTeamRequestResponse).toList(), "Team requests fetched.");
    }





    @Transactional
    public ApiResponse<TeamRequestResponse> acceptTeamRequest(Integer requestId) {
        User responder = currentParticipant();
        if (responder == null) return ApiResponse.failure("User is not authenticated.");

        // Discover IDs without locking. Keep the team lock first so team deletion
        // and acceptance retain the same lock order.
        TeamRequest observedRequest = teamRequestRepository.findById(requestId).orElse(null);
        if (observedRequest == null) return ApiResponse.failure("Team request not found.");
        if (!isRequestRecipient(observedRequest, responder))
            return ApiResponse.failure("You are not allowed to respond to this request.");

        EventTeam team = teamRepository.findByIdForUpdate(observedRequest.getTeam().getId()).orElse(null);
        if (team == null) return ApiResponse.failure("Team request is no longer valid.");

        // The registration row is the serialization point across requests to
        // different teams. Lock it BEFORE locking the request row: after one
        // acceptance, deleting the other requests must not wait on another
        // acceptance that is itself waiting for this registration lock.
        Integer registrationId = observedRequest.getRegistration().getId();
        EventRegistration registration = registrationRepository.findByIdForUpdate(registrationId).orElse(null);
        if (registration == null) return ApiResponse.failure("Team request is no longer valid.");

        TeamRequest request = teamRequestRepository.findByIdForUpdate(requestId).orElse(null);
        if (request == null || !request.getTeam().getId().equals(team.getId())
                || !request.getRegistration().getId().equals(registrationId))
            return ApiResponse.failure("Team request is no longer valid.");

        if (!isRequestRecipient(request, responder))
            return ApiResponse.failure("You are not allowed to respond to this request.");

        if (request.getStatus() == TeamRequestStatus.ACCEPTED
                && registration.getTeam() != null
                && registration.getTeam().getId().equals(team.getId())) {
            return ApiResponse.success(toTeamRequestResponse(request), "Team request was already accepted.");
        }

        if (request.getStatus() != TeamRequestStatus.PENDING)
            return ApiResponse.failure("Team request is no longer pending.");

        if (isRegistrationDeadlinePassed(team.getEvent().getId()))
            return cancelStaleTeamRequest(request, "The registration deadline has passed. Team changes are closed.");

        String eligibilityError = validateRegistrationEligibility(registration);
        if (eligibilityError != null) return cancelStaleTeamRequest(request, eligibilityError);

        if (!team.getEvent().getId().equals(registration.getEvent().getId()))
            return cancelStaleTeamRequest(request, "Team and registration no longer belong to the same event.");

        EventRegistration leaderRegistration = registrationRepository.findByEventIdAndUserId(
                team.getEvent().getId(), team.getLeader().getId()).orElse(null);
        if (leaderRegistration == null || leaderRegistration.getTeam() == null
                || !leaderRegistration.getTeam().getId().equals(team.getId())
                || leaderRegistration.getStatus() == RegistrationStatus.REJECTED)
            return cancelStaleTeamRequest(request, "Team leader registration is no longer active.");

        if (registration.getTeam() != null) {
            if (registration.getTeam().getId().equals(team.getId())) {
                synchronizeAcceptedMemberRegistration(registration, leaderRegistration);
                request.setStatus(TeamRequestStatus.ACCEPTED);
                TeamRequest accepted = teamRequestRepository.save(request);
                teamRequestRepository.deleteOtherRequestsForRegistration(registrationId, accepted.getId());
                return ApiResponse.success(toTeamRequestResponse(accepted),
                        "Participant is already assigned to this team. Registration status synchronized with the team leader.");
            }
            return cancelStaleTeamRequest(request, "Participant is already assigned to another team.");
        }

        RegistrationConfig config = configRepository.findByEventId(registration.getEvent().getId()).orElse(null);
        if (config == null || config.getMaxTeamMembers() <= 1)
            return cancelStaleTeamRequest(request, "Teams are not available for this event.");

        long members = registrationRepository.countByEventIdAndTeamIdAndStatusIn(
                registration.getEvent().getId(), team.getId(),
                List.of(RegistrationStatus.PENDING, RegistrationStatus.WAITLISTED, RegistrationStatus.CONFIRMED));
        if (members >= config.getMaxTeamMembers())
            return cancelStaleTeamRequest(request, "Team is full.");

        registration.setTeam(team);
        synchronizeAcceptedMemberRegistration(registration, leaderRegistration);

        request.setStatus(TeamRequestStatus.ACCEPTED);
        TeamRequest accepted = teamRequestRepository.save(request);

        // Keep the accepted row as history; physically remove every other request
        // and invitation for this registration, regardless of its current status.
        teamRequestRepository.deleteOtherRequestsForRegistration(registrationId, accepted.getId());

        return ApiResponse.success(toTeamRequestResponse(accepted),
                "Participant added to team. Other team requests were removed.");
    }

    /**
     * An accepted team member inherits the team's current registration outcome.
     * Until minimum-team-size validation is introduced, joining an existing team
     * completes the member's registration under the same outcome as its leader.
     */
    private void synchronizeAcceptedMemberRegistration(
            EventRegistration memberRegistration,
            EventRegistration leaderRegistration
    ) {
        RegistrationStatus previousStatus = memberRegistration.getStatus();
        RegistrationStatus leaderStatus = leaderRegistration.getStatus();

        memberRegistration.setStatus(leaderStatus);
        memberRegistration.setSubmittedAt(leaderRegistration.getSubmittedAt());
        registrationRepository.save(memberRegistration);

        if (leaderStatus == RegistrationStatus.CONFIRMED
                && previousStatus != RegistrationStatus.CONFIRMED) {
            badgeEvaluatorService.evaluateCurrentStatistic(
                    memberRegistration.getUser().getId(),
                    StatisticType.EVENTS_REGISTERED
            );
        }
    }

    @Transactional
    public ApiResponse<TeamRequestResponse> rejectTeamRequest(Integer requestId) {
        User responder = currentParticipant();
        if (responder == null) return ApiResponse.failure("User is not authenticated.");
        TeamRequest request = teamRequestRepository.findByIdForUpdate(requestId).orElse(null);
        if (request == null) return ApiResponse.failure("Team request not found.");
        if (!isRequestRecipient(request, responder)) return ApiResponse.failure("You are not allowed to respond to this request.");
        if (request.getStatus() == TeamRequestStatus.REJECTED)
            return ApiResponse.success(toTeamRequestResponse(request), "Team request was already rejected.");
        if (request.getStatus() != TeamRequestStatus.PENDING) return ApiResponse.failure("Team request is no longer pending.");
        request.setStatus(TeamRequestStatus.REJECTED);
        return ApiResponse.success(toTeamRequestResponse(teamRequestRepository.save(request)), "Team request rejected.");
    }

    @Transactional
    public ApiResponse<TeamRequestResponse> cancelTeamRequest(Integer requestId) {
        User initiator = currentParticipant();
        if (initiator == null) return ApiResponse.failure("User is not authenticated.");
        TeamRequest request = teamRequestRepository.findByIdForUpdate(requestId).orElse(null);
        if (request == null) return ApiResponse.failure("Team request not found.");
        boolean isInitiator = request.getInitiatedBy() == TeamRequestInitiator.PARTICIPANT
                ? request.getRegistration().getUser().getId().equals(initiator.getId())
                : request.getTeam().getLeader() != null && request.getTeam().getLeader().getId().equals(initiator.getId());
        if (!isInitiator) return ApiResponse.failure("Only the request initiator can cancel it.");
        if (request.getStatus() == TeamRequestStatus.CANCELLED)
            return ApiResponse.success(toTeamRequestResponse(request), "Team request was already cancelled.");
        if (request.getStatus() != TeamRequestStatus.PENDING) return ApiResponse.failure("Only pending requests can be cancelled.");
        request.setStatus(TeamRequestStatus.CANCELLED);
        return ApiResponse.success(toTeamRequestResponse(teamRequestRepository.save(request)), "Team request cancelled.");
    }

    @Transactional
    public ApiResponse<RegistrationResponse> finalizeRegistration(Integer registrationId) {
        User user = currentParticipant();
        if (user == null || registrationId == null) return ApiResponse.failure("Editable registration not found.");
        EventRegistration observed = registrationRepository.findById(registrationId).orElse(null);
        if (observed == null || !observed.getUser().getId().equals(user.getId()))
            return ApiResponse.failure("Editable registration not found.");
        EventTeam team = observed.getTeam();
        if (team != null) team = teamRepository.findByIdForUpdate(team.getId()).orElse(null);
        EventRegistration r = registrationRepository.findByIdForUpdate(registrationId).orElse(null);
        if (r == null || !r.getUser().getId().equals(user.getId()))
            return ApiResponse.failure("Editable registration not found.");
        if (r.getStatus() == RegistrationStatus.CONFIRMED || r.getStatus() == RegistrationStatus.WAITLISTED)
            return ApiResponse.success(toResponse(r), "Registration has already been submitted.");
        if (r.getStatus() != RegistrationStatus.PENDING)
            return ApiResponse.failure("Editable registration not found.");
        String eligibilityError = validateRegistrationEligibility(r);
        if (eligibilityError != null) return ApiResponse.failure(eligibilityError);
        RegistrationConfig config = configRepository.findByEventId(r.getEvent().getId()).orElse(null);
        if (config == null) return ApiResponse.failure("Registration is not configured for this event.");
        Instant now = Instant.now();
        if (config.getRegistrationEndAt() != null && now.isAfter(config.getRegistrationEndAt())) return ApiResponse.failure("Registration has closed.");
        boolean solo = r.getTeam() == null;
        if (solo && config.getMinTeamMembers() > 1) return ApiResponse.failure("Solo registrations are not allowed for this event.");
        List<EventRegistration> members = List.of(r);
        if (!solo) {
            if (team == null || !team.getEvent().getId().equals(r.getEvent().getId()))
                return ApiResponse.failure("Assigned team does not belong to this event.");
            if (team.getLeader() == null || !team.getLeader().getId().equals(user.getId())) {
                // Accepted members submit their own answers, but the leader owns the shared submission.
                return saveTeamMemberSubmission(r);
            }
            EventRegistration leaderRegistration = registrationRepository.findByEventIdAndUserId(
                    r.getEvent().getId(), team.getLeader().getId()).orElse(null);
            if (leaderRegistration == null || !team.getId().equals(
                    leaderRegistration.getTeam() == null ? null : leaderRegistration.getTeam().getId()))
                return ApiResponse.failure("The team's leader registration does not reference this team.");
            members = registrationRepository.findByEventIdAndTeamId(r.getEvent().getId(), team.getId()).stream()
                    .filter(member -> member.getStatus() != RegistrationStatus.REJECTED)
                    .toList();
            if (members.size() < config.getMinTeamMembers() || members.size() > config.getMaxTeamMembers())
                return ApiResponse.failure("Team size does not meet event requirements.");
            if (members.stream().anyMatch(member -> member.getStatus() != RegistrationStatus.PENDING))
                return ApiResponse.failure("Team members must be in draft state before the leader submits.");
            if (members.stream().anyMatch(member -> !member.getId().equals(r.getId()) && member.getSubmittedAt() == null))
                return ApiResponse.failure("Every team member must submit their individual details first.");
        }

        Map<Integer, List<RegistrationAnswer>> answersByRegistration = answerRepository
                .findByIdRegistrationIdIn(members.stream().map(EventRegistration::getId).toList()).stream()
                .collect(java.util.stream.Collectors.groupingBy(a -> a.getId().getRegistrationId()));
        Integer leaderRegistrationId = r.getId();
        List<RegistrationField> fields = fieldRepository
                .findByEventIdAndDeletedAtIsNullOrderByFieldOrderAsc(r.getEvent().getId());
        for (EventRegistration member : members) {
            List<RegistrationAnswer> individualAnswers = answersByRegistration.getOrDefault(member.getId(), List.of());
            for (RegistrationField field : fields) {
                if (!Boolean.TRUE.equals(field.getRequired())) continue;
                List<RegistrationAnswer> source = Boolean.TRUE.equals(field.getIndividual())
                        ? individualAnswers
                        : answersByRegistration.getOrDefault(leaderRegistrationId, List.of());
                if (source.stream().noneMatch(a -> a.getField().getId().equals(field.getId())
                        && a.getAnswer() != null && !a.getAnswer().isBlank()))
                    return ApiResponse.failure("Required field missing: " + field.getFieldLabel());
            }
        }
        boolean autoConfirm = Boolean.TRUE.equals(config.getAutoConfirm());
        RegistrationStatus target = autoConfirm ? RegistrationStatus.CONFIRMED : RegistrationStatus.WAITLISTED;
        Instant submittedAt = Instant.now();
        for (EventRegistration member : members) {
            member.setStatus(target);
            member.setSubmittedAt(submittedAt);
        }
        registrationRepository.saveAll(members);
        if (target == RegistrationStatus.CONFIRMED) {
            members.stream().map(member -> member.getUser().getId()).distinct()
                    .forEach(id -> badgeEvaluatorService.evaluateCurrentStatistic(id, StatisticType.EVENTS_REGISTERED));
        }
        return ApiResponse.success(toResponse(r), autoConfirm
                ? "Registration automatically confirmed."
                : "Registration submitted for host approval.");
    }

    private ApiResponse<RegistrationResponse> saveTeamMemberSubmission(EventRegistration registration) {
        EventTeam team = registration.getTeam();
        EventRegistration leaderRegistration = registrationRepository.findByEventIdAndUserId(
                registration.getEvent().getId(), team.getLeader().getId()).orElse(null);
        if (leaderRegistration == null || leaderRegistration.getTeam() == null
                || !leaderRegistration.getTeam().getId().equals(team.getId()))
            return ApiResponse.failure("The team's leader registration does not reference this team.");
        List<RegistrationField> fields = fieldRepository
                .findByEventIdAndDeletedAtIsNullOrderByFieldOrderAsc(registration.getEvent().getId());
        List<RegistrationAnswer> answers = answerRepository.findByIdRegistrationId(registration.getId());
        for (RegistrationField field : fields) {
            if (!Boolean.TRUE.equals(field.getIndividual()) || !Boolean.TRUE.equals(field.getRequired())) continue;
            if (answers.stream().noneMatch(a -> a.getField().getId().equals(field.getId())
                    && a.getAnswer() != null && !a.getAnswer().isBlank()))
                return ApiResponse.failure("Required field missing: " + field.getFieldLabel());
        }
        registration.setSubmittedAt(Instant.now());
        registrationRepository.save(registration);
        return ApiResponse.success(toResponse(registration), "Individual details saved. The team leader will submit the team.");
    }

    @Transactional
    public ApiResponse<RegistrationResponse> getRegistration(Integer eventId) {
        User user = currentParticipant();
        if (user == null) return ApiResponse.failure("User is not authenticated.");
        if (!eventRepository.existsById(eventId)) return ApiResponse.failure("Event not found.");
        return registrationRepository.findByEventIdAndUserId(eventId, user.getId())
                .map(r -> ApiResponse.success(toParticipantResponse(r, user), "Registration found."))
                .orElseGet(() -> ApiResponse.success(RegistrationResponse.builder().eventId(eventId)
                        .canResume(false).answers(List.of()).build(), "No registration found."));
    }

    public ApiResponse<List<RegistrationResponse>> getMyRegistrations() {
        User user = currentParticipant();
        if (user == null) return ApiResponse.failure("User is not authenticated.");
        return ApiResponse.success(registrationRepository.findByUserId(user.getId()).stream().map(this::toResponse).toList(), "Registrations fetched.");
    }

    /**
     * Removes a pending team leader's team assignment while preserving the
     * participant's registration draft, individual answers and uploaded files.
     * This is intentionally separate from cancelRegistration(), which deletes
     * the participant's registration as well.
     */
    @Transactional
    public ApiResponse<Void> deleteTeamKeepRegistration(Integer eventId) {
        User user = currentParticipant();
        if (user == null) return ApiResponse.failure("User is not authenticated.");

        EventRegistration observed = registrationRepository
                .findByEventIdAndUserId(eventId, user.getId()).orElse(null);
        if (observed == null || observed.getTeam() == null)
            return ApiResponse.failure("You do not have a team to delete.");

        // Serialize with team-request acceptance and other team mutations.
        EventTeam team = teamRepository.findByIdForUpdate(observed.getTeam().getId()).orElse(null);
        if (team == null) return ApiResponse.failure("This team no longer exists.");

        // Keep the same lock order as acceptTeamRequest(): team, then registration.
        EventRegistration registration = registrationRepository
                .findByIdForUpdate(observed.getId()).orElse(null);
        if (registration == null || !registration.getUser().getId().equals(user.getId())
                || !registration.getEvent().getId().equals(eventId))
            return ApiResponse.failure("Registration not found.");

        if (registration.getTeam() == null || !registration.getTeam().getId().equals(team.getId()))
            return ApiResponse.failure("Your team assignment has changed. Refresh and try again.");

        if (team.getLeader() == null || !team.getLeader().getId().equals(user.getId()))
            return ApiResponse.failure("Only the team leader can delete this team.");

        String eligibilityError = validateRegistrationEligibility(registration);
        if (eligibilityError != null) return ApiResponse.failure(eligibilityError);

        long activeMembers = registrationRepository.countByEventIdAndTeamIdAndStatusIn(
                eventId, team.getId(),
                List.of(RegistrationStatus.PENDING, RegistrationStatus.WAITLISTED, RegistrationStatus.CONFIRMED)
        );
        if (activeMembers > 1)
            return ApiResponse.failure("You cannot delete this team while other participants are assigned.");

        // Detach every registration row first (including rejected historical rows),
        // so deleting the team cannot cascade into or invalidate participant drafts.
        List<EventRegistration> teamRegistrations =
                registrationRepository.findByEventIdAndTeamId(eventId, team.getId());
        for (EventRegistration member : teamRegistrations) {
            member.setTeam(null);
        }
        registrationRepository.saveAll(teamRegistrations);
        registrationRepository.flush();

        // Team requests are removed by the event_team_requests FK's ON DELETE CASCADE.
        // The leader's event_registrations row and answer rows are deliberately retained.
        teamRepository.delete(team);
        teamRepository.flush();

        return ApiResponse.success(null,
                "Team deleted. Your registration and saved individual answers have been kept.");
    }

    @Transactional
    public ApiResponse<Void> cancelRegistration(Integer eventId) {
        User user = currentParticipant();
        if (user == null) return ApiResponse.failure("User is not authenticated.");
        EventRegistration observed = registrationRepository.findByEventIdAndUserId(eventId, user.getId()).orElse(null);
        if (observed == null) return ApiResponse.failure("You are not registered for this event.");
        EventTeam team = observed.getTeam();
        boolean hasTeam = team != null;
        boolean leader = hasTeam && team.getLeader() != null && team.getLeader().getId().equals(user.getId());
        // Match acceptance lock order: team first, then the participant's registration.
        if (hasTeam) team = teamRepository.findByIdForUpdate(team.getId()).orElse(null);
        EventRegistration r = registrationRepository.findByIdForUpdate(observed.getId()).orElse(null);
        if (r == null || !r.getUser().getId().equals(user.getId()))
            return ApiResponse.failure("You are not registered for this event.");
        if (!hasTeam && r.getStatus() != RegistrationStatus.PENDING)
            return ApiResponse.failure("Only pending individual registrations can be cancelled.");
        if (hasTeam) {
            if (team == null || r.getTeam() == null || !r.getTeam().getId().equals(team.getId()))
                return ApiResponse.failure("Team membership changed; retry cancellation.");
            boolean removedWasConfirmed = r.getStatus() == RegistrationStatus.CONFIRMED;
            long memberCount = registrationRepository.countByEventIdAndTeamIdAndStatusIn(
                    eventId, team.getId(), List.of(RegistrationStatus.PENDING, RegistrationStatus.WAITLISTED, RegistrationStatus.CONFIRMED));
            if (leader && memberCount > 1)
                return ApiResponse.failure("Team leader cannot cancel while other participants remain assigned.");
            if (leader) {
                List<Integer> confirmedUserIds = registrationRepository
                        .findByEventIdAndTeamId(eventId, team.getId()).stream()
                        .filter(member -> member.getStatus() == RegistrationStatus.CONFIRMED)
                        .map(member -> member.getUser().getId()).toList();
                teamRepository.delete(team);
                confirmedUserIds.forEach(id -> badgeEvaluatorService.evaluateCurrentStatistic(id, StatisticType.EVENTS_REGISTERED));
            } else {
                List<Integer> resetConfirmedUserIds = List.of();
                registrationRepository.delete(r);
                RegistrationConfig config = configRepository.findByEventId(eventId).orElse(null);
                List<EventRegistration> remaining = registrationRepository.findByEventIdAndTeamId(eventId, team.getId());
                if (config != null && !remaining.isEmpty() && remaining.size() < config.getMinTeamMembers()) {
                    resetConfirmedUserIds = remaining.stream()
                            .filter(member -> member.getStatus() == RegistrationStatus.CONFIRMED)
                            .map(member -> member.getUser().getId()).toList();
                    for (EventRegistration member : remaining) {
                        member.setStatus(RegistrationStatus.PENDING);
                        member.setSubmittedAt(null);
                    }
                    registrationRepository.saveAll(remaining);
                }
                if (removedWasConfirmed) badgeEvaluatorService.evaluateCurrentStatistic(user.getId(), StatisticType.EVENTS_REGISTERED);
                resetConfirmedUserIds.forEach(id -> badgeEvaluatorService.evaluateCurrentStatistic(id, StatisticType.EVENTS_REGISTERED));
                return ApiResponse.success(null, "You left the team. The leader must resubmit if the team is below its minimum size.");
            }
        }
        registrationRepository.delete(r);
        if (r.getStatus() == RegistrationStatus.CONFIRMED) {
            badgeEvaluatorService.evaluateCurrentStatistic(user.getId(), StatisticType.EVENTS_REGISTERED);
        }
        return ApiResponse.success(null, "Registration cancelled.");
    }

    private EventRegistration ownedEditable(Integer id) {
        User user = currentParticipant();
        if (user == null || id == null) return null;
        EventRegistration r = registrationRepository.findByIdForUpdate(id).orElse(null);
        return r != null && r.getUser().getId().equals(user.getId())
                && r.getStatus() == RegistrationStatus.PENDING ? r : null;
    }

    private User currentParticipant() {
        try {
            return SecurityUtils.getCurrentUser();
        } catch (IllegalStateException unauthenticated) {
            return null;
        }
    }

    private RegistrationResponse toResponse(EventRegistration r) {
        return RegistrationResponse.builder().registrationId(r.getId()).eventId(r.getEvent().getId())
                .status(r.getStatus().name()).teamId(r.getTeam() == null ? null : r.getTeam().getId())
                .teamName(r.getTeam() == null ? null : r.getTeam().getTeamName())
                .canResume(r.getStatus() == RegistrationStatus.PENDING).build();
    }

    private RegistrationResponse toParticipantResponse(EventRegistration registration, User participant) {
        List<SavedRegistrationAnswerResponse> answers = answerRepository
                .findByIdRegistrationId(registration.getId()).stream()
                .filter(saved -> Boolean.TRUE.equals(saved.getField().getIndividual())
                        || registration.getTeam() == null
                        || isAssignedTeamLeader(registration, participant))
                .map(saved -> SavedRegistrationAnswerResponse.builder()
                        .fieldId(saved.getField().getId())
                        .answer(saved.getAnswer())
                        .type(Boolean.TRUE.equals(saved.getField().getIndividual()) ? "INDIVIDUAL" : "TEAM")
                        .build())
                .toList();
        return RegistrationResponse.builder().registrationId(registration.getId())
                .eventId(registration.getEvent().getId()).status(registration.getStatus().name())
                .teamId(registration.getTeam() == null ? null : registration.getTeam().getId())
                .teamName(registration.getTeam() == null ? null : registration.getTeam().getTeamName())
                .canResume(registration.getStatus() == RegistrationStatus.PENDING)
                .answers(answers).build();
    }

    private boolean isAssignedTeamLeader(EventRegistration registration, User participant) {
        EventTeam team = registration.getTeam();
        return team != null && team.getLeader() != null
                && team.getLeader().getId().equals(participant.getId());
    }

    private boolean isRegistrationDeadlinePassed(Integer eventId) {
        RegistrationConfig config = configRepository.findByEventId(eventId).orElse(null);
        return config != null && config.getRegistrationEndAt() != null
                && Instant.now().isAfter(config.getRegistrationEndAt());
    }

    private String validateRegistrationEligibility(EventRegistration registration) {
        if (registration.getStatus() != RegistrationStatus.PENDING)
            return "Registration is not pending.";
        Event event = registration.getEvent();
        if (event.getApprovalStatus() != ApprovalStatus.VERIFIED
                || event.getEventState() == EventState.CANCELLED
                || event.getRegistrationType() != RegistrationType.THROUGH_APP)
            return "This event is not accepting in-app registrations.";
        RegistrationConfig config = configRepository.findByEventId(event.getId()).orElse(null);
        if (config == null) return "Registration is not configured for this event.";
        Instant now = Instant.now();
        if (config.getRegistrationCreatedAt() != null && now.isBefore(config.getRegistrationCreatedAt()))
            return "Registration has not opened yet.";
        if (config.getRegistrationEndAt() != null && now.isAfter(config.getRegistrationEndAt()))
            return "Registration has closed.";
        return null;
    }

    private boolean isRequestRecipient(TeamRequest request, User user) {
        if (request.getInitiatedBy() == TeamRequestInitiator.PARTICIPANT)
            return request.getTeam().getLeader() != null
                    && request.getTeam().getLeader().getId().equals(user.getId());
        return request.getRegistration().getUser().getId().equals(user.getId());
    }

    private ApiResponse<TeamRequestResponse> cancelStaleTeamRequest(TeamRequest request, String reason) {
        request.setStatus(TeamRequestStatus.CANCELLED);
        teamRequestRepository.save(request);
        return ApiResponse.failure(reason);
    }

    private TeamRequestResponse toTeamRequestResponse(TeamRequest request) {
        User participant = request.getRegistration().getUser();
        var profile = participant == null ? null : participant.getProfile();
        String participantName = profile != null && profile.getFullName() != null
                && !profile.getFullName().isBlank() ? profile.getFullName()
                : participant == null ? null : participant.getUsername();
        Integer courseId = profile == null ? null : profile.getCourseId();
        Integer admissionYear = profile == null ? null : profile.getAdmissionYear();
        String courseName = courseId == null ? null : courseRepository.findById(courseId)
                .map(com.campus.Campus_Connect.features.metadata.courses.entity.Course::getProgram)
                .orElse(null);
        String academicStatus = courseId == null || admissionYear == null ? null
                : courseRepository.findById(courseId)
                    .map(course -> AcademicStatusCalculator.currentStatus(admissionYear,
                            course.getDurationYears(), java.time.Clock.systemDefaultZone()))
                    .map(com.campus.Campus_Connect.common.academic.AcademicStatus::apiValue)
                    .orElse(null);
        EventTeam team = request.getTeam();
        RegistrationConfig config = configRepository.findByEventId(team.getEvent().getId()).orElse(null);
        int memberCount = (int) registrationRepository.countByEventIdAndTeamIdAndStatusIn(
                team.getEvent().getId(), team.getId(),
                List.of(RegistrationStatus.PENDING, RegistrationStatus.WAITLISTED, RegistrationStatus.CONFIRMED));
        User inviter = team.getLeader();
        String inviterName = inviter == null ? null
                : inviter.getProfile() != null && inviter.getProfile().getFullName() != null
                    && !inviter.getProfile().getFullName().isBlank()
                    ? inviter.getProfile().getFullName() : inviter.getUsername();

        return TeamRequestResponse.builder().requestId(request.getId())
                .teamId(team.getId()).teamName(team.getTeamName())
                .registrationId(request.getRegistration().getId())
                .participantId(participant == null ? null : participant.getId())
                .participantName(participantName)
                .participantAvatarUrl(profile == null ? null : profile.getAvatarUrl())
                .courseId(courseId).courseName(courseName).admissionYear(admissionYear)
                .academicStatus(academicStatus).inviterName(inviterName)
                .memberCount(memberCount).maxMembers(config == null ? 0 : config.getMaxTeamMembers())
                .members(toTeamMemberResponses(team.getEvent().getId(), team.getId(),
                        inviter == null ? null : inviter.getId()))
                .initiatedBy(request.getInitiatedBy().name()).status(request.getStatus().name())
                .createdAt(request.getCreatedAt()).build();
    }
}

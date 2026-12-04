package com.campus.Campus_Connect.features.registration.controller;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.features.registration.dto.request.RegistrationRequest;
import com.campus.Campus_Connect.features.registration.dto.request.SaveRegistrationAnswersRequest;
import com.campus.Campus_Connect.features.registration.dto.request.CreateTeamJoinRequest;
import com.campus.Campus_Connect.features.registration.dto.request.CreateTeamInvitationRequest;
import com.campus.Campus_Connect.features.registration.dto.response.RegistrationFieldResponse;
import com.campus.Campus_Connect.features.registration.dto.response.RegistrationResponse;
import com.campus.Campus_Connect.features.registration.dto.response.AvailableTeamResponse;
import com.campus.Campus_Connect.features.registration.dto.response.TeamRequestResponse;
import com.campus.Campus_Connect.features.registration.dto.response.ParticipantRegistrationConfigResponse;
import com.campus.Campus_Connect.features.registration.dto.response.TeamPortalResponse;
import com.campus.Campus_Connect.features.registration.dto.response.TeamCandidateResponse;
import com.campus.Campus_Connect.features.registration.service.UserRegistrationService;
import com.campus.Campus_Connect.features.registration.service.RegistrationAttachmentService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/events")
@RequiredArgsConstructor
public class UserRegistrationController {
    private final UserRegistrationService service;
    private final RegistrationAttachmentService attachmentService;

    /** Starts or resumes a draft. The body is ignored for compatibility with the previous contract. */
    @PostMapping("/{eventId}/registration")
    public ApiResponse<RegistrationResponse> initialize(@PathVariable Integer eventId,
                                                         @RequestBody(required = false) RegistrationRequest request) {
        return service.registerForEvent(eventId, request);
    }

    @GetMapping("/{eventId}/registration")
    public ApiResponse<RegistrationResponse> get(@PathVariable Integer eventId) { return service.getRegistration(eventId); }

    @DeleteMapping("/{eventId}/registration")
    public ApiResponse<Void> cancel(@PathVariable Integer eventId) { return service.cancelRegistration(eventId); }

    /** Deletes only the participant's team, preserving their registration draft. */
    @DeleteMapping("/{eventId}/registration/team")
    public ApiResponse<Void> deleteTeam(@PathVariable Integer eventId) {
        return service.deleteTeamKeepRegistration(eventId);
    }

    @GetMapping("/registrations")
    public ApiResponse<List<RegistrationResponse>> mine() { return service.getMyRegistrations(); }

    @GetMapping("/{eventId}/registration/questions")
    public ApiResponse<List<RegistrationFieldResponse>> questions(@PathVariable Integer eventId,
                                                                   @RequestParam(defaultValue = "true") boolean individual) {
        return service.getPublishedFields(eventId, individual);
    }

    @GetMapping("/{eventId}/registration/participant-config")
    public ApiResponse<ParticipantRegistrationConfigResponse> participantConfig(@PathVariable Integer eventId) {
        return service.getParticipantConfig(eventId);
    }

    @GetMapping("/{eventId}/registration/team-name-availability")
    public ApiResponse<Boolean> teamNameAvailability(@PathVariable Integer eventId,
                                                      @RequestParam String teamName) {
        return service.isTeamNameAvailable(eventId, teamName);
    }

    @GetMapping("/{eventId}/registration/my-team")
    public ApiResponse<TeamPortalResponse> myTeam(@PathVariable Integer eventId) {
        return service.getMyTeam(eventId);
    }

    @GetMapping("/{eventId}/registration/team-candidates")
    public ApiResponse<List<TeamCandidateResponse>> teamCandidates(@PathVariable Integer eventId,
                                                                    @RequestParam(defaultValue = "") String query) {
        return service.getTeamCandidates(eventId, query);
    }

    @GetMapping("/{eventId}/registration/teams")
    public ApiResponse<List<AvailableTeamResponse>> teams(@PathVariable Integer eventId,
                                                           @RequestParam(required = false) String search) {
        return service.getAvailableTeams(eventId, search);
    }


    @PutMapping("/registrations/{registrationId}/answers")
    public ApiResponse<RegistrationResponse> saveAnswers(@PathVariable Integer registrationId,
            @RequestBody SaveRegistrationAnswersRequest request) {
        return service.saveAnswers(registrationId, request);
    }

    @PostMapping(value = "/registrations/{registrationId}/files/{fieldId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<String> uploadRegistrationFile(@PathVariable Integer registrationId,
            @PathVariable Integer fieldId, @RequestPart("file") MultipartFile file) {
        return ApiResponse.success(attachmentService.upload(registrationId, fieldId, file), "File uploaded.");
    }

    @GetMapping("/registrations/{registrationId}/files/{fieldId}")
    public ResponseEntity<Resource> downloadRegistrationFile(@PathVariable Integer registrationId,
            @PathVariable Integer fieldId) {
        Resource resource = attachmentService.download(registrationId, fieldId);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"registration-file\"")
                .body(resource);
    }

    @PostMapping("/registrations/{registrationId}/team")
    public ApiResponse<RegistrationResponse> createTeam(@PathVariable Integer registrationId,
                                                         @RequestBody Map<String, String> body) {
        return service.createTeam(registrationId, body == null ? null : body.get("teamName"));
    }

    @PostMapping("/registrations/{registrationId}/finalize")
    public ApiResponse<RegistrationResponse> finalizeRegistration(@PathVariable Integer registrationId) {
        return service.finalizeRegistration(registrationId);
    }

    @PostMapping("/registrations/{registrationId}/team-requests")
    public ApiResponse<TeamRequestResponse> createTeamJoinRequest(@PathVariable Integer registrationId,
                                                                  @RequestBody CreateTeamJoinRequest request) {
        return service.createTeamJoinRequest(registrationId, request);
    }

    @PostMapping("/teams/{teamId}/invitations")
    public ApiResponse<TeamRequestResponse> createTeamInvitation(@PathVariable Integer teamId,
                                                                 @RequestBody CreateTeamInvitationRequest request) {
        return service.createTeamInvitation(teamId, request);
    }

    @GetMapping("/registrations/team-requests")
    public ApiResponse<List<TeamRequestResponse>> myTeamRequests() {
        return service.getMyTeamRequests();
    }




    @PostMapping("/team-requests/{requestId}/accept")
    public ApiResponse<TeamRequestResponse> acceptTeamRequest(@PathVariable Integer requestId) {
        return service.acceptTeamRequest(requestId);
    }

    @PostMapping("/team-requests/{requestId}/reject")
    public ApiResponse<TeamRequestResponse> rejectTeamRequest(@PathVariable Integer requestId) {
        return service.rejectTeamRequest(requestId);
    }

    @PostMapping("/team-requests/{requestId}/cancel")
    public ApiResponse<TeamRequestResponse> cancelTeamRequest(@PathVariable Integer requestId) {
        return service.cancelTeamRequest(requestId);
    }
}

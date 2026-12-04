package com.campus.Campus_Connect.features.registration.controller;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.features.registration.dto.request.RegistrationConfigRequest;
import com.campus.Campus_Connect.features.registration.dto.request.QuickFieldsConfigRequest;
import com.campus.Campus_Connect.features.registration.dto.request.RegistrationFieldRequest;
import com.campus.Campus_Connect.features.registration.dto.response.*;
import com.campus.Campus_Connect.features.registration.service.HostRegistrationService;
import com.campus.Campus_Connect.features.registration.service.RegistrationAttachmentService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/events")
@RequiredArgsConstructor
public class HostRegistrationController {

    private final HostRegistrationService hostRegistrationService;
    private final RegistrationAttachmentService attachmentService;

    // ============================================================
    // CONFIGURATION
    // ============================================================

    @GetMapping("/{eventId}/registration/config")
    public ApiResponse<RegistrationConfigResponse> getRegistrationConfig(
            @PathVariable Integer eventId) {
        return hostRegistrationService.getRegistrationConfig(eventId);
    }

    @PostMapping("/{eventId}/registration/config")
    public ApiResponse<RegistrationConfigResponse> createRegistrationConfig(
            @PathVariable Integer eventId,
            @RequestBody RegistrationConfigRequest request) {
        return hostRegistrationService.createRegistrationConfig(eventId, request);
    }

    @PutMapping("/{eventId}/registration/config")
    public ApiResponse<RegistrationConfigResponse> updateRegistrationConfig(
            @PathVariable Integer eventId,
            @RequestBody RegistrationConfigRequest request) {
        return hostRegistrationService.updateRegistrationConfig(eventId, request);
    }

    @PatchMapping("/{eventId}/registration/config/quick-fields")
    public ApiResponse<RegistrationConfigResponse> updateQuickFieldsConfig(
            @PathVariable Integer eventId,
            @RequestBody QuickFieldsConfigRequest request) {
        return hostRegistrationService.updateQuickFieldsConfig(eventId, request);
    }

    // ============================================================
    // REGISTRATION FIELDS
    // ============================================================

    @GetMapping("/{eventId}/registration/fields")
    public ApiResponse<List<RegistrationFieldResponse>> getRegistrationFields(
            @PathVariable Integer eventId) {
        return hostRegistrationService.getRegistrationFields(eventId);
    }

    @PostMapping("/{eventId}/registration/fields")
    public ApiResponse<List<RegistrationFieldResponse>> createRegistrationFields(
            @PathVariable Integer eventId,
            @RequestBody List<RegistrationFieldRequest> requests) {
        return hostRegistrationService.createRegistrationFields(eventId, requests);
    }

    @PutMapping("/{eventId}/registration/fields")
    public ApiResponse<List<RegistrationFieldResponse>> updateRegistrationFields(
            @PathVariable Integer eventId,
            @RequestBody List<RegistrationFieldRequest> requests) {
        return hostRegistrationService.updateRegistrationFields(eventId, requests);
    }

    // ============================================================
    // REGISTRATION RESPONSES
    // ============================================================


    @GetMapping("/{eventId}/registrations")
    public ApiResponse<List<RegistrationShortResponse>> getEventRegistrations(
            @PathVariable Integer eventId) {
        return hostRegistrationService.getEventRegistrations(eventId);
    }

    @GetMapping("/{eventId}/registrations/{registrationId}")
    public ApiResponse<RegistrationDetailResponse> getEventRegistration(
            @PathVariable Integer eventId,
            @PathVariable Integer registrationId) {
        return hostRegistrationService.getEventRegistration(eventId, registrationId);
    }

    @GetMapping("/{eventId}/registrations/{registrationId}/files/{fieldId}")
    public ResponseEntity<Resource> downloadRegistrationAttachment(
            @PathVariable Integer eventId,
            @PathVariable Integer registrationId,
            @PathVariable Integer fieldId) {
        Resource resource = attachmentService.downloadForOrganizer(eventId, registrationId, fieldId);
        String filename = attachmentService.getOriginalFilename(registrationId, fieldId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        org.springframework.http.ContentDisposition.attachment()
                                .filename(filename == null ? "attachment" : filename,
                                        java.nio.charset.StandardCharsets.UTF_8).build().toString())
                .body(resource);
    }

    // ============================================================
    // REGISTRATION STATUS
    // ============================================================

    @PatchMapping("/{eventId}/registrations/{registrationId}/approve")
    public ApiResponse<RegistrationResponse> approveRegistration(
            @PathVariable Integer eventId,
            @PathVariable Integer registrationId) {
        return hostRegistrationService.approveRegistration(eventId, registrationId);
    }

    @PatchMapping("/{eventId}/registrations/{registrationId}/reject")
    public ApiResponse<RegistrationResponse> rejectRegistration(
            @PathVariable Integer eventId,
            @PathVariable Integer registrationId) {
        return hostRegistrationService.rejectRegistration(eventId, registrationId);
    }
}

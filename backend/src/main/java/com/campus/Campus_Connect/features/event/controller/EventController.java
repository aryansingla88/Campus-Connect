package com.campus.Campus_Connect.features.event.controller;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.features.event.dto.request.CreateEventRequest;
import com.campus.Campus_Connect.features.event.dto.request.UpdateEventRequest;
import com.campus.Campus_Connect.features.event.dto.response.EventResponse;
import com.campus.Campus_Connect.features.map.dto.response.EventPreviewResponse;
import com.campus.Campus_Connect.features.map.service.MapEventService;
import com.campus.Campus_Connect.features.event.service.EventService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;
    private final MapEventService mapEventService;

    @GetMapping("/{eventId}/poster-preview")
    public ApiResponse<EventPreviewResponse> getPosterPreview(
            @PathVariable Integer eventId
    ) {
        return mapEventService.getHostEventPreview(eventId);
    }

    @PostMapping(consumes = "multipart/form-data")
    public ApiResponse<EventResponse> createEvent(
            @Valid
            @RequestPart("event") CreateEventRequest request,
            @RequestPart(value = "poster", required = false) MultipartFile poster
    ) {
        return eventService.createEvent(request, poster);
    }

    @PatchMapping(
            value = "/{eventId}",
            consumes = "multipart/form-data"
    )
    public ApiResponse<EventResponse> updateEvent(
            @PathVariable Integer eventId,
            @Valid
            @RequestPart("event") UpdateEventRequest request,
            @RequestPart(value = "poster", required = false) MultipartFile poster
    ) {
        return eventService.updateEvent(
                eventId,
                request,
                poster
        );
    }

    @DeleteMapping("/{eventId}")
    public ApiResponse<Void> deleteEvent(
            @PathVariable Integer eventId
    ) {
        return eventService.deleteEvent(eventId);
    }

    @GetMapping("/mine")
    public ApiResponse<List<EventResponse>> getMyEvents() {
        return eventService.getMyEvents();
    }

    @GetMapping("/mine/available-for-post")
    public ApiResponse<List<EventResponse>> getMyEventsAvailableForPost() {
        return eventService.getMyEventsAvailableForPost();
    }

    // GET /events/shared
    // Events where current user is ADMIN
    @GetMapping("/shared")
    public ApiResponse<List<EventResponse>> getSharedEvents() {
        return eventService.getSharedEvents();
    }

}

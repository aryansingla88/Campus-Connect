package com.campus.Campus_Connect.features.event.service;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.features.event.dto.request.CreateEventRequest;
import com.campus.Campus_Connect.features.event.dto.request.UpdateEventRequest;
import com.campus.Campus_Connect.features.event.dto.response.EventResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface EventService {
    ApiResponse<EventResponse> createEvent(
            CreateEventRequest request,
            MultipartFile poster
    );

    ApiResponse<EventResponse> updateEvent(
            Integer eventId,
            UpdateEventRequest request,
            MultipartFile poster
    );

    ApiResponse<Void> deleteEvent(
            Integer eventId
    );

    ApiResponse<List<EventResponse>> getMyEvents();

    ApiResponse<List<EventResponse>> getMyEventsAvailableForPost();

    ApiResponse<List<EventResponse>> getSharedEvents();

}

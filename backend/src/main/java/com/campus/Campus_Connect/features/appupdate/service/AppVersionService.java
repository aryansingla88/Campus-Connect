package com.campus.Campus_Connect.features.appupdate.service;

import com.campus.Campus_Connect.features.appupdate.dto.AppVersionResponse;
import com.campus.Campus_Connect.features.appupdate.repository.AppVersionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AppVersionService {

    private final AppVersionRepository appVersionRepository;

    public AppVersionResponse getVersion(String requestedChannel) {
        String channel = requestedChannel == null || requestedChannel.isBlank()
                ? "BETA"
                : requestedChannel.trim().toUpperCase(Locale.ROOT);

        if (!channel.matches("[A-Z0-9_-]{1,20}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid app update channel");
        }

        return appVersionRepository.findByChannelAndActiveTrue(channel)
                .map(AppVersionResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No active release is configured for channel " + channel));
    }
}

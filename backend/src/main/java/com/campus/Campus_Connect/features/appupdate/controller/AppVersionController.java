package com.campus.Campus_Connect.features.appupdate.controller;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.features.appupdate.dto.AppVersionResponse;
import com.campus.Campus_Connect.features.appupdate.service.AppVersionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/app")
@RequiredArgsConstructor
public class AppVersionController {

    private final AppVersionService appVersionService;

    /** Public endpoint used by the app before a user signs in. */
    @GetMapping("/version")
    public ApiResponse<AppVersionResponse> getVersion(
            @RequestParam(defaultValue = "BETA") String channel
    ) {
        return ApiResponse.success(
                appVersionService.getVersion(channel),
                "App version information retrieved"
        );
    }
}

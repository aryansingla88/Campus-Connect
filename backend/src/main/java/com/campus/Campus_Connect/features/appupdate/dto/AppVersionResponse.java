package com.campus.Campus_Connect.features.appupdate.dto;

import com.campus.Campus_Connect.features.appupdate.entity.AppVersion;

import java.time.Instant;

public record AppVersionResponse(
        String channel,
        Integer latestVersionCode,
        String latestVersionName,
        Integer minimumSupportedVersionCode,
        String downloadUrl,
        String releaseNotes,
        Instant updatedAt
) {
    public static AppVersionResponse from(AppVersion version) {
        return new AppVersionResponse(
                version.getChannel(),
                version.getLatestVersionCode(),
                version.getLatestVersionName(),
                version.getMinimumSupportedVersionCode(),
                version.getDownloadUrl(),
                version.getReleaseNotes(),
                version.getUpdatedAt()
        );
    }
}

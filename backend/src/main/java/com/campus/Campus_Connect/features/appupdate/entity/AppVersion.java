package com.campus.Campus_Connect.features.appupdate.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "app_versions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AppVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String channel;

    @Column(name = "latest_version_code", nullable = false)
    private Integer latestVersionCode;

    @Column(name = "latest_version_name", nullable = false, length = 40)
    private String latestVersionName;

    @Column(name = "minimum_supported_version_code", nullable = false)
    private Integer minimumSupportedVersionCode;

    @Column(name = "download_url", columnDefinition = "TEXT")
    private String downloadUrl;

    @Column(name = "release_notes", columnDefinition = "TEXT")
    private String releaseNotes;

    @Column(nullable = false)
    private Boolean active;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}

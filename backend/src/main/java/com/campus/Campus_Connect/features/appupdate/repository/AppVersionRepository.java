package com.campus.Campus_Connect.features.appupdate.repository;

import com.campus.Campus_Connect.features.appupdate.entity.AppVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppVersionRepository extends JpaRepository<AppVersion, Long> {
    Optional<AppVersion> findByChannelAndActiveTrue(String channel);
}

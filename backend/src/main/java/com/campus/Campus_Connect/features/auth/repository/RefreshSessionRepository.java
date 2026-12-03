package com.campus.Campus_Connect.features.auth.repository;

import com.campus.Campus_Connect.features.auth.entity.RefreshSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface RefreshSessionRepository extends JpaRepository<RefreshSession, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM RefreshSession s JOIN FETCH s.user WHERE s.tokenHash = :tokenHash")
    Optional<RefreshSession> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    @Modifying
    @Query("""
            UPDATE RefreshSession s
               SET s.revokedAt = :revokedAt
             WHERE s.familyId = :familyId
               AND s.revokedAt IS NULL
            """)
    int revokeActiveFamily(
            @Param("familyId") UUID familyId,
            @Param("revokedAt") LocalDateTime revokedAt
    );

    @Modifying
    @Query("""
            UPDATE RefreshSession s
               SET s.revokedAt = :revokedAt
             WHERE s.user.id = :userId
               AND s.revokedAt IS NULL
            """)
    int revokeAllForUser(
            @Param("userId") Integer userId,
            @Param("revokedAt") LocalDateTime revokedAt
    );
}

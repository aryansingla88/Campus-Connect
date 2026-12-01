package com.campus.Campus_Connect.features.registration.repository;

import com.campus.Campus_Connect.features.registration.entity.EventRegistration;
import com.campus.Campus_Connect.features.registration.entity.enums.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EventRegistrationRepository
        extends JpaRepository<EventRegistration, Integer> {

    boolean existsByEventIdAndUserId(
            Integer eventId,
            Integer userId
    );

    List<EventRegistration> findByEventId(
            Integer eventId
    );

    List<EventRegistration> findByEventIdAndStatus(
            Integer eventId,
            RegistrationStatus status
    );

    long countByEventId(Integer eventId);

    List<EventRegistration> findByUserId(
            Integer userId
    );

    long countByUser_IdAndStatus(
            Integer userId,
            RegistrationStatus status
    );

    Optional<EventRegistration> findByEventIdAndUserId(
            Integer eventId,
            Integer userId
    );

    @Modifying
    @Query(value = """
        INSERT INTO event_registrations(event_id, user_id, status, submitted_at)
        VALUES (:eventId, :userId, 'PENDING', NULL)
        ON CONFLICT (event_id, user_id) DO NOTHING
        """, nativeQuery = true)
    int insertDraftIfAbsent(@Param("eventId") Integer eventId, @Param("userId") Integer userId);

    Optional<EventRegistration> findByIdAndEventId(
            Integer registrationId,
            Integer eventId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from EventRegistration r where r.id = :registrationId")
    Optional<EventRegistration> findByIdForUpdate(@Param("registrationId") Integer registrationId);

    List<EventRegistration> findByEventIdAndTeamId(
            Integer eventId,
            Integer teamId
    );

    long countByEventIdAndTeamId(
            Integer eventId,
            Integer teamId
    );

    long countByEventIdAndTeamIdAndStatusIn(Integer eventId, Integer teamId,
                                            java.util.Collection<RegistrationStatus> statuses);

    @Query("""
    SELECT r
    FROM EventRegistration r
    LEFT JOIN r.team t
    WHERE r.event.id = :eventId
      AND r.status <> com.campus.Campus_Connect.features.registration.entity.enums.RegistrationStatus.PENDING
      AND (
          r.team IS NULL
          OR (
              t.event.id = :eventId
              AND r.user.id = t.leader.id
          )
      )
""")
    List<EventRegistration> findShortRegistrations(
            @Param("eventId") Integer eventId
    );
}

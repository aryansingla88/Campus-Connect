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

import java.util.Collection;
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

    /** Fetches all team-leader registrations for an event in one query. */
    List<EventRegistration> findByEventIdAndUserIdIn(
            Integer eventId,
            Collection<Integer> userIds
    );

    /** Returns one [teamId, registrationCount] row per host-visible team. */
    @Query("""
        SELECT r.team.id, COUNT(r.id)
        FROM EventRegistration r
        WHERE r.event.id = :eventId
          AND r.team.id IN :teamIds
          AND r.status IN :statuses
        GROUP BY r.team.id
        """)
    List<Object[]> countRegistrationsByTeamIds(
            @Param("eventId") Integer eventId,
            @Param("teamIds") Collection<Integer> teamIds,
            @Param("statuses") Collection<RegistrationStatus> statuses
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


    /**
     * Loads the selected registration and every to-one association needed by
     * the host detail response in one query.
     */
    @Query("""
        SELECT r
        FROM EventRegistration r
        JOIN FETCH r.event e
        JOIN FETCH r.user u
        LEFT JOIN FETCH u.profile p
        LEFT JOIN FETCH p.hostelMetadata
        LEFT JOIN FETCH r.team t
        LEFT JOIN FETCH t.event
        LEFT JOIN FETCH t.leader
        WHERE r.id = :registrationId
          AND e.id = :eventId
        """)
    Optional<EventRegistration> findDetailByIdAndEventId(
            @Param("registrationId") Integer registrationId,
            @Param("eventId") Integer eventId
    );

    /**
     * Loads all members for one team with the user/profile data required by
     * the response, avoiding per-member lazy-loading queries.
     */
    @Query("""
        SELECT r
        FROM EventRegistration r
        JOIN FETCH r.user u
        LEFT JOIN FETCH u.profile p
        LEFT JOIN FETCH p.hostelMetadata
        JOIN FETCH r.team t
        LEFT JOIN FETCH t.leader
        WHERE r.event.id = :eventId
          AND t.id = :teamId
        """)
    List<EventRegistration> findTeamMembersWithDetails(
            @Param("eventId") Integer eventId,
            @Param("teamId") Integer teamId
    );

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
    LEFT JOIN FETCH r.team t
    LEFT JOIN FETCH t.leader
    LEFT JOIN FETCH r.user u
    LEFT JOIN FETCH u.profile
    WHERE r.event.id = :eventId
      AND r.status IN :statuses
      AND (
          r.team IS NULL
          OR (
              t.event.id = :eventId
              AND r.user.id = t.leader.id
          )
      )
    """)
    List<EventRegistration> findShortRegistrations(
            @Param("eventId") Integer eventId,
            @Param("statuses") Collection<RegistrationStatus> statuses
    );

    /** Full host-visible roster, including confirmed and awaiting-review registrations. */
    @Query("""
        SELECT r
        FROM EventRegistration r
        LEFT JOIN FETCH r.team t
        LEFT JOIN FETCH t.leader
        JOIN FETCH r.user u
        LEFT JOIN FETCH u.profile
        WHERE r.event.id = :eventId
          AND r.status IN :statuses
        ORDER BY r.status ASC, r.id ASC
        """)
    List<EventRegistration> findParticipantsByEventIdAndStatusIn(
            @Param("eventId") Integer eventId,
            @Param("statuses") Collection<RegistrationStatus> statuses
    );
}

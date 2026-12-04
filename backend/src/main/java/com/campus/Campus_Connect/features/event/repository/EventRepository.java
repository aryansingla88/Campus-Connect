package com.campus.Campus_Connect.features.event.repository;

import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.entity.enums.ApprovalStatus;
import com.campus.Campus_Connect.features.event.entity.enums.EventState;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Collection;


public interface EventRepository extends JpaRepository<Event, Integer>, JpaSpecificationExecutor<Event> {

    @Override
    @EntityGraph(attributePaths = {"posters"})
    List<Event> findAll();

    List<Event> findByCreator_Id(
            Integer creatorId
    );

    long countByCreator_IdAndApprovalStatusIn(
            Integer creatorId,
            Collection<ApprovalStatus> approvalStatuses
    );

    @Query("""
    SELECT DISTINCT e
    FROM Event e
    JOIN e.categories c
    WHERE c.id = :categoryId
    """)
    List<Event> findEventsByCategoryId(
            @org.springframework.data.repository.query.Param("categoryId")
            Integer categoryId
    );
    List<Event> findByEventStateIn(Collection<EventState> states);

    // Include all non-cancelled states so date edits can move completed events back.
    List<Event> findAllByEventStateNot(EventState eventState);
}

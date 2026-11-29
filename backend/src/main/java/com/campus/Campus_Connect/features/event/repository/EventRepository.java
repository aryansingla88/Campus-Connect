package com.campus.Campus_Connect.features.event.repository;

import com.campus.Campus_Connect.features.event.entity.Event;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import java.util.List;


public interface EventRepository extends JpaRepository<Event, Integer>, JpaSpecificationExecutor<Event> {

    @Override
    @EntityGraph(attributePaths = {"posters"})
    List<Event> findAll();

    List<Event> findByCreator_Id(
            Integer creatorId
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

    // 2. Scheduler ke liye: Sirf un events ko uthao jinki calculation karni hai
    @Query("SELECT e FROM Event e WHERE e.eventState IN ('ACTIVE', 'UPCOMING')")
    List<Event> findEventsForPriorityCalculation();
}

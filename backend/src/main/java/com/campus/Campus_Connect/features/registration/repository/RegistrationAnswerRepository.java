package com.campus.Campus_Connect.features.registration.repository;

import com.campus.Campus_Connect.features.registration.entity.RegistrationAnswer;
import com.campus.Campus_Connect.features.registration.entity.RegistrationAnswerId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface RegistrationAnswerRepository
        extends JpaRepository<RegistrationAnswer, RegistrationAnswerId> {

    List<RegistrationAnswer> findByIdRegistrationId(
            Integer registrationId
    );

    void deleteByIdRegistrationId(
            Integer registrationId
    );


    /**
     * Fetches answer fields together with answers so mapping field metadata
     * does not trigger one lazy query per answer.
     */
    @Query("""
        SELECT a
        FROM RegistrationAnswer a
        JOIN FETCH a.field f
        WHERE a.id.registrationId IN :registrationIds
        """)
    List<RegistrationAnswer> findByRegistrationIdsWithFields(
            @Param("registrationIds") Collection<Integer> registrationIds
    );

    List<RegistrationAnswer> findByIdRegistrationIdIn(
            Collection<Integer> registrationIds
    );
}
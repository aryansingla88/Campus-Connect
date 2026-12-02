package com.campus.Campus_Connect.features.honor.repository;

import com.campus.Campus_Connect.features.honor.entity.HonorItem;
import com.campus.Campus_Connect.features.honor.entity.UserHonor;
import com.campus.Campus_Connect.features.honor.entity.UserHonorId;
import com.campus.Campus_Connect.features.honor.enums.HonorType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

public interface UserHonorRepository
        extends JpaRepository<UserHonor, UserHonorId> {

    List<UserHonor> findAllByHonor_Id(
            Integer honorId
    );

    @Query("select uh.user.id from UserHonor uh where uh.honor.id = :honorId")
    List<Integer> findUserIdsByHonorId(@Param("honorId") Integer honorId);

    List<UserHonor> findAllByHonorIn(
            List<HonorItem> honors
    );

    boolean existsByUser_IdAndHonor_Event_Id(
            Integer userId,
            Integer eventId
    );

    boolean existsByUser_IdAndHonor_Id(
            Integer userId,
            Integer honorId
    );

    void deleteByHonor_Id(
            Integer honorId
    );

    long countByUser_Id(
            Integer userId
    );

    long countByUser_IdAndHonor_Type(
            Integer userId,
            HonorType type
    );

    long countByUser_IdAndHonor_TypeIn(
            Integer userId,
            Collection<HonorType> types
    );

    @Modifying
    @Query(value = "INSERT INTO user_honor (user_id, honor_id) VALUES (:userId, :honorId) " +
            "ON CONFLICT (user_id, honor_id) DO NOTHING", nativeQuery = true)
    int awardBadgeIfAbsent(@Param("userId") Integer userId, @Param("honorId") Integer honorId);

    @Query("""
            select coalesce(max(uh.priority), 0)
            from UserHonor uh
            where uh.user.id = :userId
              and uh.honor.type in :types
            """)
    Integer findMaxPriorityByUserAndHonorTypes(
            @Param("userId") Integer userId,
            @Param("types") Collection<HonorType> types
    );

    List<UserHonor> findByUser_IdAndHonor_TypeOrderByPriorityAsc(
            Integer userId,
            HonorType type
    );

    List<UserHonor> findTop3ByUser_IdAndHonor_TypeOrderByPriorityAsc(
            Integer userId,
            HonorType type
    );

    List<UserHonor> findByUser_IdAndHonor_TypeInOrderByPriorityAsc(
            Integer userId,
            Collection<HonorType> types
    );

    List<UserHonor> findTop3ByUser_IdAndHonor_TypeInOrderByPriorityAsc(
            Integer userId,
            Collection<HonorType> types
    );

    Optional<UserHonor> findByUser_IdAndHonor_Id(
            Integer userId,
            Integer honorId
    );


}

package com.campus.Campus_Connect.features.honor.repository;

import com.campus.Campus_Connect.features.honor.entity.HonorItem;
import com.campus.Campus_Connect.features.honor.enums.HonorType;
import com.campus.Campus_Connect.features.honor.enums.StatisticType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

public interface HonorItemRepository
        extends JpaRepository<HonorItem,Integer> {


    Optional<HonorItem> findByEvent_IdAndType(
            Integer eventId,
            HonorType type
    );

    List<HonorItem> findAllByEventIdAndTypeIn(
            Integer eventId,
            Collection<HonorType> types
    );

    boolean existsByEventIdAndType(
            Integer eventId,
            HonorType type
    );

    Optional<HonorItem> findByIdAndEvent_Id(
            Integer honorId,
            Integer eventId
    );

    Optional<HonorItem> findByIdAndEvent_IdAndTypeIn(
            Integer honorId,
            Integer eventId,
            Collection<HonorType> types
    );

    // ---------- Badges ----------

    List<HonorItem> findByType(HonorType type);

    List<HonorItem> findByTypeAndStatisticTypeOrderByThresholdAsc(
            HonorType type,
            StatisticType statisticType
    );
}

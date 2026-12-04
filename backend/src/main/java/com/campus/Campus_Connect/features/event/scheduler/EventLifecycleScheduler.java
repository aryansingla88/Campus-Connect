package com.campus.Campus_Connect.features.event.scheduler;

import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.entity.enums.EventState;
import com.campus.Campus_Connect.features.event.mapper.EventMapper;
import com.campus.Campus_Connect.features.event.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class EventLifecycleScheduler {

    private final EventRepository eventRepository;
    private final EventMapper eventMapper;

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void synchronizeEventStates() {
        Instant now = Instant.now();
        List<Event> candidates =
                eventRepository.findAllByEventStateNot(EventState.CANCELLED);

        List<Event> changed = new ArrayList<>();

        for (Event event : candidates) {
            EventState resolved = eventMapper.resolveEventState(event, now);
            boolean modified = false;

            if (event.getEventState() != resolved) {
                event.setEventState(resolved);
                modified = true;
            }

            // Preserve the existing Asia/Kolkata end-of-day fallback.
            if (event.getEndTime() == null) {
                event.setEndTime(eventMapper.effectiveEndTime(event));
                modified = true;
            }

            if (modified) {
                changed.add(event);
            }
        }

        if (!changed.isEmpty()) {
            eventRepository.saveAll(changed);
        }

        log.info("Event lifecycle sync complete: {} checked, {} updated",
                candidates.size(), changed.size());
    }
}

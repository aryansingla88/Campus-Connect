package com.campus.Campus_Connect.features.event.security;

import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.repository.EventRepository;
import com.campus.Campus_Connect.features.visibility.service.VisibilityContextResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class EventVisibilityAccessService {

    private final EventRepository eventRepository;
    private final VisibilityContextResolver visibilityContextResolver;

    public Optional<Event> findVisibleEventForCurrentViewer(Integer eventId) {
        Specification<Event> visibleEvent = EventVisibilityQuerySpecifications
                .visibleTo(visibilityContextResolver.resolveCurrentViewer())
                .and((root, query, builder) -> builder.equal(root.get("id"), eventId));
        return eventRepository.findOne(visibleEvent);
    }
}

package com.example.campusconnect.feature.events.model

/** Selects lists already scoped by the backend's Mine and Shared endpoints. */
object EventListPresentation {
    fun display(
        myEvents: List<Event>,
        sharedEvents: List<Event>,
        filter: EventFilter,
    ): List<Event> = when (filter) {
        EventFilter.ALL -> (myEvents + sharedEvents).distinctBy(Event::id)
        EventFilter.SELF -> myEvents
        EventFilter.SHARED -> sharedEvents
    }
}

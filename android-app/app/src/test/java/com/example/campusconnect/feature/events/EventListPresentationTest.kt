package com.example.campusconnect.feature.events

import com.example.campusconnect.feature.events.model.Event
import com.example.campusconnect.feature.events.model.EventFilter
import com.example.campusconnect.feature.events.model.EventListPresentation
import org.junit.Assert.assertEquals
import org.junit.Test

class EventListPresentationTest {
    private val mine = listOf(event(1), event(2))
    private val shared = listOf(event(2), event(3))

    @Test
    fun mineUsesBackendMineResults() {
        assertEquals(mine, EventListPresentation.display(mine, shared, EventFilter.SELF))
    }

    @Test
    fun sharedUsesBackendSharedResults() {
        assertEquals(shared, EventListPresentation.display(mine, shared, EventFilter.SHARED))
    }

    @Test
    fun allCombinesMineBeforeSharedAndKeepsOneCopyPerEvent() {
        assertEquals(listOf(event(1), event(2), event(3)), EventListPresentation.display(mine, shared, EventFilter.ALL))
    }

    private fun event(id: Int) = Event(
        id = id,
        title = "Event $id",
        latitude = 0.0,
        longitude = 0.0,
    )
}

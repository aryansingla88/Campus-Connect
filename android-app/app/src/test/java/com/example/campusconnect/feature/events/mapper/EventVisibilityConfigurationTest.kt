package com.example.campusconnect.feature.events.mapper

import com.example.campusconnect.core.visibility.VisibilityApiConfiguration
import com.example.campusconnect.core.visibility.VisibilityScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EventVisibilityConfigurationTest {

    @Test
    fun nullStoredVisibilityIsPublic() {
        assertEquals(
            VisibilityApiConfiguration(VisibilityScope.PUBLIC, null),
            eventVisibilityConfiguration(null, null)
        )
    }

    @Test
    fun storedRestrictedVisibilityIsReconstructedAndValueTrimmed() {
        assertEquals(
            VisibilityApiConfiguration(VisibilityScope.CLUB, "12"),
            eventVisibilityConfiguration(" club ", " 12 ")
        )
        assertEquals(
            VisibilityApiConfiguration(VisibilityScope.ACADEMIC_YEAR, "ALUMNI"),
            eventVisibilityConfiguration("academic_year", "ALUMNI")
        )
    }

    @Test
    fun unknownStorageTypeDoesNotBecomePublic() {
        assertNull(eventVisibilityConfiguration("UNKNOWN", "value").scope)
    }
}

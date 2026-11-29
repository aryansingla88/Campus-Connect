package com.example.campusconnect.feature.events.data.remote.request

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventVisibilityRequestTest {

    @Test
    fun createRequestSerializesPublicAndValueFreeScopesWithoutValue() {
        val publicJson = Gson().toJson(createRequest("PUBLIC", null))
        assertTrue(publicJson.contains("\"visibilityType\":\"PUBLIC\""))
        assertFalse(publicJson.contains("visibilityValue"))

        val connectionsJson = Gson().toJson(createRequest("CONNECTIONS", null))
        assertTrue(connectionsJson.contains("\"visibilityType\":\"CONNECTIONS\""))
        assertFalse(connectionsJson.contains("visibilityValue"))
    }

    @Test
    fun updateRequestCarriesExplicitVisibilityPresenceForPublicClear() {
        val json = Gson().toJson(UpdateEventRequest(
            visibilityType = "PUBLIC",
            visibilityValue = null,
            visibilitySpecified = true
        ))
        assertTrue(json.contains("\"visibilitySpecified\":true"))
        assertTrue(json.contains("\"visibilityType\":\"PUBLIC\""))
        assertFalse(json.contains("visibilityValue"))
    }

    @Test
    fun requestPreservesCanonicalScopeValues() {
        val request = createRequest("ACADEMIC_YEAR", "ALUMNI")
        val json = Gson().toJson(request)
        assertTrue(json.contains("\"visibilityType\":\"ACADEMIC_YEAR\""))
        assertTrue(json.contains("\"visibilityValue\":\"ALUMNI\""))
        assertEquals("12", createRequest("CLUB", "12").visibilityValue)
    }

    private fun createRequest(type: String, value: String?) = CreateEventRequest(
        title = "Event",
        description = "Description",
        latitude = 0.0,
        longitude = 0.0,
        startTime = "2027-01-01T10:00:00Z",
        visibilityType = type,
        visibilityValue = value,
        registrationType = "NONE",
        priority = 1,
        categoryId = 1
    )
}

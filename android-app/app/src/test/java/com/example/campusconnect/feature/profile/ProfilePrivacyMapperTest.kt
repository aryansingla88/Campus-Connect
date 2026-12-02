package com.example.campusconnect.feature.profile

import com.example.campusconnect.feature.profile.data.mapper.ProfileMapper
import com.example.campusconnect.feature.profile.data.mapper.withHostelSelection
import com.example.campusconnect.feature.profile.data.remote.response.HonorResponse
import com.example.campusconnect.feature.profile.data.remote.response.ProfileResponse
import com.example.campusconnect.feature.metadata.hostels.Hostel
import com.example.campusconnect.feature.profile.model.HonorType
import com.example.campusconnect.feature.profile.ui.components.headerMedalEmoji
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfilePrivacyMapperTest {
    @Test
    fun hostelSelectorUsesMetadataIdsAndExplicitClearState() {
        val original = com.example.campusconnect.feature.profile.model.PublicUserProfile(hostelId = 1)
        val metadata = Hostel(6, "DS", "Day Scholar", true)

        assertEquals("DS (Day Scholar)", metadata.displayLabel())

        val selected = original.withHostelSelection(metadata)
        val cleared = selected.withHostelSelection(null)

        assertEquals(6, selected.hostelId)
        assertTrue(!selected.clearHostel)
        assertEquals(null, cleared.hostelId)
        assertTrue(cleared.clearHostel)
    }

    @Test
    fun mapsBackendFilteredFieldsAndHeaderHonorsWithoutPrivacyFlags() = runTest {
        val response = ProfileResponse(
            userId = 8,
            username = "viewer",
            email = "viewer@campus.edu",
            fullName = "Viewer",
            bio = null,
            avatarUrl = null,
            courseId = null,
            admissionYear = null,
            hostelId = 1,
            hometown = null,
            gender = null,
            dob = null,
            age = 21,
            phone = null,
            github = null,
            linkedin = null,
            instagram = null,
            memberSince = null,
            headerBadges = listOf(
                HonorResponse(1, "BADGE", "Builder", null, "https://example.com/badge.png", null, null, 1, "2026-01-01T00:00:00Z")
            ),
            headerMedals = listOf(
                HonorResponse(2, "GOLD", "Gold", null, null, null, null, 1, "2026-01-01T00:00:00Z"),
                HonorResponse(3, "SILVER", "Silver", null, null, null, null, 2, "2026-01-01T00:00:00Z"),
                HonorResponse(4, "BRONZE", "Bronze", null, null, null, null, 3, "2026-01-01T00:00:00Z")
            ),
            relationshipStatus = "NOT_CONNECTED"
        )

        val model = ProfileMapper.toPublicUserProfile(response)

        assertEquals("viewer@campus.edu", model.email)
        assertEquals(1, model.hostelId)
        assertEquals("", model.dob)
        assertEquals(21, model.age)
        assertTrue(model.phone.isBlank())
        assertTrue(model.hometown.isBlank())
        assertEquals(com.example.campusconnect.feature.profile.model.ConnectionStatus.NOT_CONNECTED,
            model.relationshipStatus)
        assertEquals("Builder", model.headerBadges.single().title)
        assertEquals("https://example.com/badge.png", model.headerBadges.single().iconUrl)
        assertEquals(listOf(HonorType.GOLD, HonorType.SILVER, HonorType.BRONZE),
            model.headerMedals.map { it.type })
        assertTrue(model.headerMedals.all { it.iconUrl == null })
    }

    @Test
    fun headerMedalIconsAreSelectedByMedalType() {
        assertEquals("🥇", headerMedalEmoji(HonorType.GOLD))
        assertEquals("🥈", headerMedalEmoji(HonorType.SILVER))
        assertEquals("🥉", headerMedalEmoji(HonorType.BRONZE))
    }

    @Test
    fun nullHeaderHonorsMapToEmptyMarkersAndOwnerShowHonorIsPreserved() = runTest {
        val response = ProfileResponse(
            userId = 8,
            username = "viewer",
            email = "viewer@campus.edu",
            fullName = "Viewer",
            bio = null,
            avatarUrl = null,
            courseId = null,
            admissionYear = null,
            hometown = null,
            gender = null,
            dob = null,
            age = null,
            phone = null,
            github = null,
            linkedin = null,
            instagram = null,
            memberSince = null,
            headerBadges = null,
            headerMedals = null,
            relationshipStatus = null
        )

        val model = ProfileMapper.toPublicUserProfile(response)

        assertTrue(model.headerBadges.isEmpty())
        assertTrue(model.headerMedals.isEmpty())
        assertEquals(false, model.showHonor)

        val ownerModel = ProfileMapper.toPublicUserProfile(response.copy(showHonor = false))
        assertEquals(false, ownerModel.showHonor)
        val enabledOwnerModel = ProfileMapper.toPublicUserProfile(response.copy(showHonor = true))
        assertTrue(enabledOwnerModel.showHonor)
    }
}

package com.example.campusconnect.core.visibility

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class VisibilityDefinitionsTest {
    @Test
    fun catalogContainsEveryScopeAndValueRequirement() {
        assertEquals(VisibilityScope.entries.toSet(), VisibilityDefinitions.all.map { it.scope }.toSet())
        assertFalse(VisibilityDefinitions.definition(VisibilityScope.PUBLIC)!!.requiresValue)
        assertFalse(VisibilityDefinitions.definition(VisibilityScope.CONNECTIONS)!!.requiresValue)
        assertTrue(VisibilityDefinitions.definition(VisibilityScope.CLUB)!!.requiresValue)
        assertTrue(VisibilityDefinitions.definition(VisibilityScope.BATCH)!!.requiresValue)
    }

    @Test
    fun academicYearsKeepAlumniDistinctFromNumericYears() {
        assertEquals(listOf("Year 1", "Year 2", "Year 3", "Year 4", "Alumni"),
            VisibilityDefinitions.academicYearChoices.map { it.label })
        assertEquals("ALUMNI", AcademicYearChoice.Alumni.apiValue)
        assertEquals("3", AcademicYearChoice.Year(3).apiValue)
    }

    @Test
    fun selectionsRequireScopeAppropriateValues() {
        assertEquals(VisibilityApiConfiguration(VisibilityScope.PUBLIC, null),
            VisibilitySelection(VisibilityScope.PUBLIC).toApiConfiguration())
        assertEquals(VisibilityApiConfiguration(VisibilityScope.CLUB, "14"),
            VisibilitySelection(VisibilityScope.CLUB, VisibilitySelectionValue.ClubId(14)).toApiConfiguration())
        assertThrows(IllegalArgumentException::class.java) {
            VisibilitySelection(VisibilityScope.HOSTEL).toApiConfiguration()
        }
        assertThrows(IllegalStateException::class.java) {
            VisibilitySelection(VisibilityScope.BATCH).toApiConfiguration()
        }
    }

    @Test
    fun apiConfigurationsReconstructSupportedSelectionsAndCanonicalValues() {
        assertEquals(null, VisibilityApiConfiguration(null, null).toSelection())
        assertEquals(VisibilitySelection(VisibilityScope.PUBLIC),
            VisibilityApiConfiguration(VisibilityScope.PUBLIC, null).toSelection())
        assertEquals(VisibilitySelection(VisibilityScope.CONNECTIONS),
            VisibilityApiConfiguration(VisibilityScope.CONNECTIONS, null).toSelection())
        assertEquals(VisibilitySelection(VisibilityScope.CLUB, VisibilitySelectionValue.ClubId(14)),
            VisibilityApiConfiguration(VisibilityScope.CLUB, "0014").toSelection())
        assertEquals(VisibilitySelection(VisibilityScope.HOSTEL, VisibilitySelectionValue.HostelId(3)),
            VisibilityApiConfiguration(VisibilityScope.HOSTEL, "3").toSelection())
        assertEquals(VisibilitySelection(VisibilityScope.COURSE, VisibilitySelectionValue.CourseId(41)),
            VisibilityApiConfiguration(VisibilityScope.COURSE, "41").toSelection())
        assertEquals(VisibilitySelection(VisibilityScope.ACADEMIC_YEAR,
            VisibilitySelectionValue.AcademicYear(AcademicYearChoice.Alumni)),
            VisibilityApiConfiguration(VisibilityScope.ACADEMIC_YEAR, "alumni").toSelection())
        assertEquals(null, VisibilityApiConfiguration(VisibilityScope.BATCH, "1").toSelection())
        assertEquals(null, VisibilityApiConfiguration(VisibilityScope.CLUB, "invalid").toSelection())
    }
}

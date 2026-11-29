package com.campus.Campus_Connect.features.event.service.impl;

import com.campus.Campus_Connect.common.exception.BadRequestException;
import com.campus.Campus_Connect.features.event.entity.enums.VisibilityType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EventVisibilityNormalizerTest {

    @Test
    void publicAndMissingTypeNormalizeToNoStoredPolicy() {
        assertStored(null, null, null, null);
        assertStored("  public ", null, null, null);
    }

    @Test
    void connectionsHasNoValue() {
        assertStored(" connections ", "  ", VisibilityType.CONNECTIONS, null);
        assertThrows(BadRequestException.class,
                () -> EventVisibilityNormalizer.normalize("CONNECTIONS", "unexpected"));
    }

    @Test
    void idScopesTrimAndCanonicalizePositiveIds() {
        assertStored(" club ", " 0014 ", VisibilityType.CLUB, "14");
        assertStored("HOSTEL", "03", VisibilityType.HOSTEL, "3");
        assertStored("Course", " 0041", VisibilityType.COURSE, "41");
    }

    @Test
    void academicYearUsesCanonicalSupportedValues() {
        assertStored(" academic_year ", " 3 ", VisibilityType.ACADEMIC_YEAR, "3");
        assertStored("ACADEMIC_YEAR", "alumni", VisibilityType.ACADEMIC_YEAR, "ALUMNI");
        assertThrows(BadRequestException.class,
                () -> EventVisibilityNormalizer.normalize("ACADEMIC_YEAR", "5"));
    }

    @Test
    void rejectsUnsupportedTypesAndValues() {
        assertThrows(BadRequestException.class,
                () -> EventVisibilityNormalizer.normalize("BATCH", "1"));
        assertThrows(BadRequestException.class,
                () -> EventVisibilityNormalizer.normalize("PUBLIC", "value"));
        assertThrows(BadRequestException.class,
                () -> EventVisibilityNormalizer.normalize(null, "value"));
        assertThrows(BadRequestException.class,
                () -> EventVisibilityNormalizer.normalize("CLUB", "0"));
        assertThrows(BadRequestException.class,
                () -> EventVisibilityNormalizer.normalize("HOSTEL", "abc"));
    }

    private static void assertStored(
            String requestedType,
            String requestedValue,
            VisibilityType expectedType,
            String expectedValue
    ) {
        EventVisibilityNormalizer.NormalizedVisibility result =
                EventVisibilityNormalizer.normalize(requestedType, requestedValue);
        if (expectedType == null) assertNull(result.type());
        else assertEquals(expectedType, result.type());
        assertEquals(expectedValue, result.value());
    }
}

package com.campus.Campus_Connect.features.registration.entity.enums;

import java.util.List;

public enum RegistrationStatus {
    PENDING,
    CONFIRMED,
    REJECTED,
    WAITLISTED;

    /** Registrations visible to hosts in response management and participant utilities. */
    public static final List<RegistrationStatus> HOST_VISIBLE =
            List.of(CONFIRMED, WAITLISTED);
}

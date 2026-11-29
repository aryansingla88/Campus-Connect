package com.campus.Campus_Connect.features.event.service.impl;

import com.campus.Campus_Connect.common.exception.BadRequestException;
import com.campus.Campus_Connect.features.event.entity.enums.VisibilityType;
import com.campus.Campus_Connect.features.visibility.domain.VisibilityPolicy;
import com.campus.Campus_Connect.features.visibility.domain.VisibilityScope;
import com.campus.Campus_Connect.features.visibility.validation.VisibilityPolicyValidator;

import java.util.Locale;

/** Normalizes Event visibility request values to the shared visibility storage contract. */
public final class EventVisibilityNormalizer {

    private EventVisibilityNormalizer() {
    }

    public static NormalizedVisibility normalize(String requestedType, String requestedValue) {
        String type = requestedType == null || requestedType.isBlank()
                ? null
                : requestedType.trim().toUpperCase(Locale.ROOT);
        String value = requestedValue == null || requestedValue.isBlank()
                ? null
                : requestedValue.trim();

        if (type == null || "PUBLIC".equals(type)) {
            if (value != null) {
                throw new BadRequestException("PUBLIC visibility does not accept a value.");
            }
            return new NormalizedVisibility(null, null);
        }

        VisibilityScope scope;
        try {
            scope = VisibilityScope.valueOf(type);
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Unsupported event visibility type.");
        }

        VisibilityPolicy policy = VisibilityPolicyValidator.normalize(new VisibilityPolicy(scope, value));
        VisibilityType eventType = VisibilityType.valueOf(policy.scope().name());
        return new NormalizedVisibility(eventType, policy.scopeValue());
    }

    public record NormalizedVisibility(VisibilityType type, String value) {
    }
}

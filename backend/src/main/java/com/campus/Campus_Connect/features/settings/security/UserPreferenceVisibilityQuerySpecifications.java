package com.campus.Campus_Connect.features.settings.security;

import com.campus.Campus_Connect.features.settings.entity.UserPreference;
import com.campus.Campus_Connect.features.visibility.domain.VisibilityContext;
import com.campus.Campus_Connect.features.visibility.domain.VisibilityScope;
import com.campus.Campus_Connect.features.visibility.query.VisibilityQueryMapping;
import com.campus.Campus_Connect.features.visibility.query.VisibilitySpecifications;
import org.springframework.data.jpa.domain.Specification;

/** User preference storage adapter for the shared visibility query semantics. */
public final class UserPreferenceVisibilityQuerySpecifications {

    private static final VisibilityQueryMapping<UserPreference> MAPPING = new VisibilityQueryMapping<>(
            root -> root.get("userId"),
            root -> root.get("visibilityType"),
            root -> root.get("visibilityValue"),
            scope -> scope,
            null
    );

    private UserPreferenceVisibilityQuerySpecifications() {
    }

    public static Specification<UserPreference> visibleTo(VisibilityContext context) {
        return VisibilitySpecifications.visibleTo(context, MAPPING);
    }
}

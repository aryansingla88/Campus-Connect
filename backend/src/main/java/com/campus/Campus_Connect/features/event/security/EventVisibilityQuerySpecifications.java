package com.campus.Campus_Connect.features.event.security;

import com.campus.Campus_Connect.features.event.entity.Event;
import com.campus.Campus_Connect.features.event.entity.enums.VisibilityType;
import com.campus.Campus_Connect.features.event.entity.enums.ApprovalStatus;
import com.campus.Campus_Connect.features.visibility.domain.VisibilityContext;
import com.campus.Campus_Connect.features.visibility.domain.VisibilityScope;
import com.campus.Campus_Connect.features.visibility.query.VisibilityQueryMapping;
import com.campus.Campus_Connect.features.visibility.query.VisibilitySpecifications;
import org.springframework.data.jpa.domain.Specification;

/** Event storage adapter for the shared visibility query semantics. */
public final class EventVisibilityQuerySpecifications {

    private static final VisibilityQueryMapping<Event> MAPPING = new VisibilityQueryMapping<>(
            root -> root.get("creator").get("id"),
            root -> root.get("visibilityType"),
            root -> root.get("visibilityValue"),
            scope -> VisibilityType.valueOf(scope.name()),
            null
    );

    private EventVisibilityQuerySpecifications() {
    }

    public static Specification<Event> visibleTo(VisibilityContext context) {
        return VisibilitySpecifications.visibleTo(context, MAPPING);
    }

    public static Specification<Event> discoverableTo(VisibilityContext context) {
        return visibleTo(context).and((root, query, builder) -> builder.equal(
                root.get("approvalStatus"), ApprovalStatus.VERIFIED));
    }
}

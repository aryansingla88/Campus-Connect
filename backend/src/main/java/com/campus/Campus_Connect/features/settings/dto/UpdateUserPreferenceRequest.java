package com.campus.Campus_Connect.features.settings.dto;

import lombok.*;
import com.campus.Campus_Connect.features.visibility.domain.VisibilityScope;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateUserPreferenceRequest {

    private Boolean showPhone;

    private Boolean showSocials;

    private Boolean showHometown;

    private Boolean showGender;

    private Boolean showAge;

    private Boolean showHonor;

    private Boolean showPresence;

    private VisibilityScope visibilityType;

    private String visibilityValue;

    private Boolean resetVisibilityToPublic;

    private Boolean notifyConnections;

    private Boolean notifyEvents;

    private Boolean notifyPosts;

    private String theme;
}

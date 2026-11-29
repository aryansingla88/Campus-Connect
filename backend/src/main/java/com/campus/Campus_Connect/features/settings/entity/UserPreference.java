package com.campus.Campus_Connect.features.settings.entity;

import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.visibility.domain.VisibilityScope;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "user_preferences")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserPreference {

    @Id
    @Column(name = "user_id")
    private Integer userId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "show_phone", nullable = false)
    @Builder.Default
    private Boolean showPhone = false;

    @Column(name = "show_socials", nullable = false)
    @Builder.Default
    private Boolean showSocials = true;

    @Column(name = "show_hometown", nullable = false)
    @Builder.Default
    private Boolean showHometown = false;

    @Column(name = "show_gender", nullable = false)
    @Builder.Default
    private Boolean showGender = false;

    @Column(name = "show_age", nullable = false)
    @Builder.Default
    private Boolean showAge = false;

    @Column(name = "show_honor", nullable = false)
    @Builder.Default
    private Boolean showHonor = false;

    @Column(name = "show_presence", nullable = false)
    @Builder.Default
    private Boolean showPresence = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility_type")
    @Builder.Default
    private VisibilityScope visibilityType = VisibilityScope.CONNECTIONS;

    @Column(name = "visibility_value", length = 255)
    private String visibilityValue;

    @Column(name = "notify_connections", nullable = false)
    @Builder.Default
    private Boolean notifyConnections = true;

    @Column(name = "notify_events", nullable = false)
    @Builder.Default
    private Boolean notifyEvents = true;

    @Column(name = "notify_posts", nullable = false)
    @Builder.Default
    private Boolean notifyPosts = true;

    @Column(nullable = false)
    @Builder.Default
    private String theme = "system";

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}

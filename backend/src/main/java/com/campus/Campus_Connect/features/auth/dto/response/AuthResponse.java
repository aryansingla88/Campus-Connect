package com.campus.Campus_Connect.features.auth.dto.response;

import com.campus.Campus_Connect.features.auth.entity.User;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    /** Short-lived access JWT. Kept as "token" for existing client compatibility. */
    private String token;

    /** Opaque, single-use refresh token. Null for legacy registration response flow. */
    private String refreshToken;

    /** Access token lifetime in seconds. */
    private Long expiresInSeconds;

    private User.Role role;

    @Builder.Default
    private String tokenType = "Bearer";
}

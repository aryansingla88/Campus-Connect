package com.campus.Campus_Connect.features.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RefreshTokenRequest {

    @NotBlank(message = "Refresh token is required.")
    @Size(max = 256, message = "Invalid refresh token.")
    private String refreshToken;
}

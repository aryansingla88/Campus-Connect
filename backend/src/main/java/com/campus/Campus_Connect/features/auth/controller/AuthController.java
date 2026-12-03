package com.campus.Campus_Connect.features.auth.controller;

import com.campus.Campus_Connect.common.response.ApiResponse;
import com.campus.Campus_Connect.features.auth.dto.request.*;
import com.campus.Campus_Connect.features.auth.dto.response.AuthResponse;
import com.campus.Campus_Connect.features.auth.dto.response.UserResponse;
import com.campus.Campus_Connect.features.auth.dto.response.VerifyPasswordResetOtpResponse;
import com.campus.Campus_Connect.features.auth.service.AuthService;
import com.campus.Campus_Connect.features.security.RegistrationRateLimiter;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final RegistrationRateLimiter registrationRateLimiter;

    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest servletRequest
    ) {
        registrationRateLimiter.check(
                servletRequest.getRemoteAddr(),
                request.getEmail()
        );
        return authService.register(request);
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(
            @RequestBody LoginRequest request
    ) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refresh(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        return authService.refreshSession(request.getRefreshToken());
    }

    /**
     * Refresh-token logout is intentionally public: possession of the opaque
     * refresh token is the credential needed to revoke this device session.
     */
    @PostMapping("/logout")
    public ApiResponse<Void> logout(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        return authService.logout(request.getRefreshToken());
    }

    @PostMapping("/logout-all")
    public ApiResponse<Void> logoutAll() {
        return authService.logoutAll();
    }

    @PostMapping("/password-reset/request")
    public ApiResponse<Void> requestPasswordReset(
            @RequestBody RequestPasswordResetRequest request
    ) {
        return authService.requestPasswordReset(request);
    }

    @PostMapping("/password-reset/verify")
    public ApiResponse<VerifyPasswordResetOtpResponse> verifyPasswordResetOtp(
            @RequestBody VerifyPasswordResetOtpRequest request
    ) {
        return authService.verifyPasswordResetOtp(request);
    }

    @PostMapping("/password-reset/reset")
    public ApiResponse<Void> resetPassword(
            @RequestBody ResetPasswordRequest request
    ) {
        return authService.resetPassword(request);
    }

    @PostMapping("/change-password")
    public ApiResponse<Void> changePassword(
            @RequestBody ChangePasswordRequest request
    ) {
        return authService.changePassword(request);
    }

    @GetMapping("/me")
    public ApiResponse<UserResponse> me() {
        return authService.getCurrentUser();
    }
}

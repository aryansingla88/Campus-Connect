package com.campus.Campus_Connect.features.auth.service;

import com.campus.Campus_Connect.common.exception.UnauthorizedException;
import com.campus.Campus_Connect.config.JwtProperties;
import com.campus.Campus_Connect.features.auth.dto.response.AuthResponse;
import com.campus.Campus_Connect.features.auth.entity.RefreshSession;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.auth.repository.RefreshSessionRepository;
import com.campus.Campus_Connect.features.auth.repository.UserRepository;
import com.campus.Campus_Connect.features.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshSessionRepository refreshSessionRepository;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;

    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public AuthResponse issueFor(User user) {
        User managedUser = userRepository.findById(user.getId())
                .orElseThrow(() -> new UnauthorizedException("Account is no longer available."));
        if (Boolean.TRUE.equals(managedUser.getIsBanned()) || managedUser.getRole() == null) {
            throw new UnauthorizedException("This account cannot start a session.");
        }

        String rawRefreshToken = generateRawToken();
        LocalDateTime now = LocalDateTime.now();

        RefreshSession session = RefreshSession.builder()
                .user(managedUser)
                .tokenHash(hashToken(rawRefreshToken))
                .familyId(UUID.randomUUID())
                .roleAtIssue(managedUser.getRole())
                .createdAt(now)
                .expiresAt(now.plusSeconds(jwtProperties.getRefreshExpiration() / 1000))
                .build();

        refreshSessionRepository.save(session);
        return buildResponse(managedUser, rawRefreshToken);
    }

    /**
     * Rotates a refresh token exactly once. A previously rotated token indicates
     * possible theft/reuse, so every still-active token in that family is revoked.
     * The noRollbackFor rule is intentional: reuse revocation must commit before
     * the 401 is returned to the client.
     */
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResponse rotate(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("Refresh session is invalid. Please log in again.");
        }

        String oldHash = hashToken(rawRefreshToken);
        RefreshSession current = refreshSessionRepository.findByTokenHashForUpdate(oldHash)
                .orElseThrow(() -> new UnauthorizedException(
                        "Refresh session is invalid. Please log in again."
                ));

        LocalDateTime now = LocalDateTime.now();

        if (current.getRevokedAt() != null) {
            refreshSessionRepository.revokeActiveFamily(current.getFamilyId(), now);
            throw new UnauthorizedException(
                    "Refresh token reuse detected. Please log in again."
            );
        }

        User user = current.getUser();
        if (!current.getExpiresAt().isAfter(now)
                || user == null
                || Boolean.TRUE.equals(user.getIsBanned())
                || user.getRole() == null
                || user.getRole() != current.getRoleAtIssue()) {
            refreshSessionRepository.revokeActiveFamily(current.getFamilyId(), now);
            throw new UnauthorizedException("Refresh session is no longer valid. Please log in again.");
        }

        String replacementRawToken = generateRawToken();
        String replacementHash = hashToken(replacementRawToken);

        current.setRevokedAt(now);
        current.setReplacedByHash(replacementHash);
        refreshSessionRepository.save(current);

        RefreshSession replacement = RefreshSession.builder()
                .user(user)
                .tokenHash(replacementHash)
                .familyId(current.getFamilyId())
                .roleAtIssue(user.getRole())
                .createdAt(now)
                .expiresAt(now.plusSeconds(jwtProperties.getRefreshExpiration() / 1000))
                .build();

        refreshSessionRepository.save(replacement);
        return buildResponse(user, replacementRawToken);
    }

    @Transactional
    public void revoke(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) return;

        refreshSessionRepository.findByTokenHashForUpdate(hashToken(rawRefreshToken))
                .ifPresent(session -> {
                    if (session.getRevokedAt() == null) {
                        session.setRevokedAt(LocalDateTime.now());
                        refreshSessionRepository.save(session);
                    }
                });
    }

    @Transactional
    public void revokeAllForUser(Integer userId) {
        if (userId != null) {
            refreshSessionRepository.revokeAllForUser(userId, LocalDateTime.now());
        }
    }

    private AuthResponse buildResponse(User user, String rawRefreshToken) {
        return AuthResponse.builder()
                .token(jwtService.generateToken(user.getId(), user.getRole()))
                .refreshToken(rawRefreshToken)
                .expiresInSeconds(jwtProperties.getExpiration() / 1000)
                .role(user.getRole())
                .build();
    }

    private String generateRawToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to hash refresh token.", exception);
        }
    }
}

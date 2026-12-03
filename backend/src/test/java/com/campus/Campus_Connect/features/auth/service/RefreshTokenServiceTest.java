package com.campus.Campus_Connect.features.auth.service;

import com.campus.Campus_Connect.common.exception.UnauthorizedException;
import com.campus.Campus_Connect.config.JwtProperties;
import com.campus.Campus_Connect.features.auth.entity.RefreshSession;
import com.campus.Campus_Connect.features.auth.entity.User;
import com.campus.Campus_Connect.features.auth.repository.RefreshSessionRepository;
import com.campus.Campus_Connect.features.auth.repository.UserRepository;
import com.campus.Campus_Connect.features.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshSessionRepository repository;

    @Mock
    private UserRepository userRepository;

    private RefreshTokenService service;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("test-secret-key-that-is-at-least-32-bytes-long");
        properties.setExpiration(900_000);
        properties.setRefreshExpiration(2_592_000_000L);
        service = new RefreshTokenService(repository, userRepository, new JwtService(properties), properties);
    }

    @Test
    void rotationRevokesOldTokenAndIssuesReplacement() throws Exception {
        String rawToken = "test-refresh-token-value";
        UUID familyId = UUID.randomUUID();
        User user = User.builder()
                .id(42)
                .role(User.Role.STUDENT)
                .isBanned(false)
                .build();
        RefreshSession existing = RefreshSession.builder()
                .user(user)
                .tokenHash(hash(rawToken))
                .familyId(familyId)
                .roleAtIssue(User.Role.STUDENT)
                .createdAt(LocalDateTime.now().minusDays(1))
                .expiresAt(LocalDateTime.now().plusDays(10))
                .build();

        when(repository.findByTokenHashForUpdate(hash(rawToken)))
                .thenReturn(Optional.of(existing));
        when(repository.save(any(RefreshSession.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.rotate(rawToken);

        assertNotNull(response.getToken());
        assertNotNull(response.getRefreshToken());
        assertNotEquals(rawToken, response.getRefreshToken());
        assertEquals(User.Role.STUDENT, response.getRole());
        assertNotNull(existing.getRevokedAt());
        assertNotNull(existing.getReplacedByHash());
        verify(repository, times(2)).save(any(RefreshSession.class));
    }

    @Test
    void reuseOfRotatedTokenRevokesTheWholeFamily() throws Exception {
        String rawToken = "already-used-refresh-token";
        UUID familyId = UUID.randomUUID();
        RefreshSession used = RefreshSession.builder()
                .user(User.builder().id(42).role(User.Role.STUDENT).isBanned(false).build())
                .tokenHash(hash(rawToken))
                .familyId(familyId)
                .roleAtIssue(User.Role.STUDENT)
                .createdAt(LocalDateTime.now().minusDays(1))
                .expiresAt(LocalDateTime.now().plusDays(10))
                .revokedAt(LocalDateTime.now().minusMinutes(1))
                .build();

        when(repository.findByTokenHashForUpdate(hash(rawToken)))
                .thenReturn(Optional.of(used));

        assertThrows(UnauthorizedException.class, () -> service.rotate(rawToken));
        verify(repository).revokeActiveFamily(eq(familyId), any(LocalDateTime.class));
    }

    @Test
    void bannedAccountCannotRefresh() throws Exception {
        String rawToken = "banned-user-refresh-token";
        UUID familyId = UUID.randomUUID();
        RefreshSession session = RefreshSession.builder()
                .user(User.builder().id(42).role(User.Role.STUDENT).isBanned(true).build())
                .tokenHash(hash(rawToken))
                .familyId(familyId)
                .roleAtIssue(User.Role.STUDENT)
                .createdAt(LocalDateTime.now().minusDays(1))
                .expiresAt(LocalDateTime.now().plusDays(10))
                .build();

        when(repository.findByTokenHashForUpdate(hash(rawToken)))
                .thenReturn(Optional.of(session));

        assertThrows(UnauthorizedException.class, () -> service.rotate(rawToken));
        verify(repository).revokeActiveFamily(eq(familyId), any(LocalDateTime.class));
    }


    @Test
    void roleChangeInvalidatesExistingRefreshSession() throws Exception {
        String rawToken = "role-changed-refresh-token";
        UUID familyId = UUID.randomUUID();
        RefreshSession session = RefreshSession.builder()
                .user(User.builder().id(42).role(User.Role.DEV).isBanned(false).build())
                .tokenHash(hash(rawToken))
                .familyId(familyId)
                .roleAtIssue(User.Role.STUDENT)
                .createdAt(LocalDateTime.now().minusDays(1))
                .expiresAt(LocalDateTime.now().plusDays(10))
                .build();

        when(repository.findByTokenHashForUpdate(hash(rawToken)))
                .thenReturn(Optional.of(session));

        assertThrows(UnauthorizedException.class, () -> service.rotate(rawToken));
        verify(repository).revokeActiveFamily(eq(familyId), any(LocalDateTime.class));
    }

    private static String hash(String token) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }
}

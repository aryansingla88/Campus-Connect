package com.campus.Campus_Connect.features.security;

import com.campus.Campus_Connect.features.auth.entity.User;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;

/**
 * Central HTTP-scope policy for account roles. Resource ownership and feature-specific
 * authorization remain enforced by their respective services.
 */
public final class AccountRolePolicy {
    private AccountRolePolicy() {}

    public static User.Role roleFromAuthorities(Collection<? extends GrantedAuthority> authorities) {
        if (authorities == null) return null;

        return authorities.stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority != null && authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length()))
                .map(value -> {
                    try {
                        return User.Role.valueOf(value);
                    } catch (IllegalArgumentException ignored) {
                        return null;
                    }
                })
                .filter(role -> role != null)
                .findFirst()
                .orElse(null);
    }

    public static boolean isPublic(String method, String path) {
        if (method == null || path == null) return false;

        if ("GET".equals(method)) {
            // Keep this list explicit. New metadata routes must not become public
            // merely because they share a URL prefix with an existing endpoint.
            return path.equals("/app/version")
                    || isPublicCourseMetadataPath(path)
                    || path.equals("/metadata/hostels")
                    || isProfileUpload(path);
        }

        if (!"POST".equals(method)) return false;
        return path.equals("/auth/login") || path.equals("/auth/register") ||
                path.equals("/auth/refresh") || path.equals("/auth/logout") ||
                path.equals("/auth/password-reset/request") ||
                path.equals("/auth/password-reset/verify") ||
                path.equals("/auth/password-reset/reset");
    }

    private static boolean isPublicCourseMetadataPath(String path) {
        return path.equals("/metadata/courses")
                || path.equals("/metadata/courses/details")
                || path.matches("/metadata/courses/\\d+");
    }

    private static boolean isProfileUpload(String path) {
        String prefix = "/uploads/profiles/";
        if (path == null || !path.startsWith(prefix)) return false;

        String relativePath = path.substring(prefix.length());
        if (relativePath.isBlank()) return false;

        for (String segment : relativePath.split("/")) {
            if (segment.isBlank() || ".".equals(segment) || "..".equals(segment)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Returns whether an authenticated account role may invoke the given HTTP endpoint.
     * Public endpoints are handled before authentication by SecurityConfig.
     */
    public static boolean canAccess(User.Role role, String method, String path) {
        if (method == null || path == null) return false;

        // POI write endpoints are reserved for a future feature. Disable them for
        // every account role, including DEV, until the feature is explicitly enabled.
        if (isDisabledPoiWriteEndpoint(method, path)) return false;

        if (isPublic(method, path)) return true;

        // Any currently authenticated account may revoke all of its own sessions.
        if ("POST".equals(method) && path.equals("/auth/logout-all")) {
            return role != null;
        }

        if (role == null) return false;

        // DEV is manually provisioned in the database and has the same broad
        // authenticated API access as STUDENT, except for explicit global denies.
        if (role == User.Role.STUDENT || role == User.Role.DEV) return true;

        if (role == User.Role.TEACHER) {
            return canTeacherAccess(method, path);
        }

        // AUTHORITY, TESTER and CAMPUS_CONNECT remain deny-by-default until defined.
        // Legacy ADMIN/MODERATOR values are also deliberately denied.
        return false;
    }

    private static boolean isDisabledPoiWriteEndpoint(String method, String path) {
        if ("POST".equals(method) && path.equals("/map/poi")) return true;
        return ("PATCH".equals(method) || "DELETE".equals(method))
                && path.matches("/map/poi/\\d+");
    }

    private static boolean canTeacherAccess(String method, String path) {
        // Session identity is needed by the client to restore the authenticated session.
        if ("GET".equals(method) && path.equals("/auth/me")) return true;

        // Existing Settings functionality: password and user preference controls.
        if ("POST".equals(method) && path.equals("/auth/change-password")) return true;
        if (("GET".equals(method) || "PATCH".equals(method)) &&
                path.equals("/settings/preferences")) return true;

        // Location Visibility loads only the current user's club memberships.
        if ("GET".equals(method) && path.equals("/clubs/users/me")) return true;

        // Home map: teachers can load POIs and open a POI's details only.
        // POI write operations are globally denied above for every role.
        if ("GET".equals(method) &&
                (path.equals("/map/poi") || path.matches("/map/poi/\\d+"))) return true;

        // No /users/** access: profile reads/edits and social/user APIs are excluded.
        // No /map/presence/** access: teachers never publish or read user markers.
        // No event, post, club, registration, navigation or test endpoints.
        return false;
    }
}

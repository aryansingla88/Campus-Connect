package com.campus.Campus_Connect.features.security;

import com.campus.Campus_Connect.features.auth.entity.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AccountRolePolicyTest {
    @Test
    void authAndMetadataEndpointsArePublic() {
        assertTrue(AccountRolePolicy.isPublic("POST", "/auth/login"));
        assertTrue(AccountRolePolicy.isPublic("POST", "/auth/register"));
        assertTrue(AccountRolePolicy.isPublic("POST", "/auth/password-reset/request"));
        assertTrue(AccountRolePolicy.isPublic("GET", "/metadata/courses"));
        assertTrue(AccountRolePolicy.isPublic("GET", "/metadata/courses/details"));
        assertTrue(AccountRolePolicy.isPublic("GET", "/metadata/hostels"));
        assertFalse(AccountRolePolicy.isPublic("POST", "/metadata/hostels"));
        assertTrue(AccountRolePolicy.isPublic(
                "GET", "/uploads/profiles/997012b1-61a0-4b8c-a1af-5cc15697c799.jpg"
        ));
        assertFalse(AccountRolePolicy.isPublic("GET", "/auth/me"));
        assertFalse(AccountRolePolicy.isPublic("GET", "/users/me"));
        assertFalse(AccountRolePolicy.isPublic("GET", "/uploads/posts/private.jpg"));
        assertFalse(AccountRolePolicy.isPublic("POST", "/uploads/profiles/avatar.jpg"));
        assertFalse(AccountRolePolicy.isPublic("GET", "/uploads/profiles/../posts/private.jpg"));
        assertFalse(AccountRolePolicy.isPublic("POST", "/metadata/courses"));
    }

    @Test
    void teacherCanUseOnlyHomePoiAndExistingSettingsApis() {
        assertTrue(AccountRolePolicy.canAccess(User.Role.TEACHER, "GET", "/auth/me"));
        assertTrue(AccountRolePolicy.canAccess(User.Role.TEACHER, "POST", "/auth/change-password"));
        assertTrue(AccountRolePolicy.canAccess(User.Role.TEACHER, "GET", "/map/poi"));
        assertTrue(AccountRolePolicy.canAccess(User.Role.TEACHER, "GET", "/map/poi/12"));
        assertTrue(AccountRolePolicy.canAccess(
                User.Role.TEACHER, "GET", "/settings/preferences"
        ));
        assertTrue(AccountRolePolicy.canAccess(
                User.Role.TEACHER, "PATCH", "/settings/preferences"
        ));
        assertTrue(AccountRolePolicy.canAccess(
                User.Role.TEACHER, "GET", "/clubs/users/me"
        ));

        // Profile access/editing, user presence, and all other feature APIs are denied.
        assertFalse(AccountRolePolicy.canAccess(User.Role.TEACHER, "GET", "/users/me"));
        assertFalse(AccountRolePolicy.canAccess(User.Role.TEACHER, "PATCH", "/users/me"));
        assertFalse(AccountRolePolicy.canAccess(User.Role.TEACHER, "PATCH", "/map/presence/me"));
        assertFalse(AccountRolePolicy.canAccess(User.Role.TEACHER, "GET", "/map/presence"));
        assertFalse(AccountRolePolicy.canAccess(User.Role.TEACHER, "GET", "/map/events"));
        assertFalse(AccountRolePolicy.canAccess(User.Role.TEACHER, "GET", "/events"));
        assertFalse(AccountRolePolicy.canAccess(User.Role.TEACHER, "GET", "/posts"));
        assertFalse(AccountRolePolicy.canAccess(User.Role.TEACHER, "GET", "/users/search"));
        assertFalse(AccountRolePolicy.canAccess(User.Role.TEACHER, "GET", "/clubs"));
        assertFalse(AccountRolePolicy.canAccess(User.Role.TEACHER, "GET", "/clubs/users/42"));
        assertFalse(AccountRolePolicy.canAccess(User.Role.TEACHER, "POST", "/navigation/route"));
        assertFalse(AccountRolePolicy.canAccess(User.Role.TEACHER, "POST", "/map/poi"));
        assertFalse(AccountRolePolicy.canAccess(User.Role.TEACHER, "PATCH", "/map/poi/12"));
    }

    @Test
    void studentsAndDevelopersHaveTheSameAuthenticatedApiAccess() {
        assertTrue(AccountRolePolicy.canAccess(User.Role.STUDENT, "GET", "/posts"));
        assertTrue(AccountRolePolicy.canAccess(User.Role.STUDENT, "POST", "/events/77/registration"));
        assertTrue(AccountRolePolicy.canAccess(User.Role.DEV, "GET", "/auth/me"));
        assertTrue(AccountRolePolicy.canAccess(User.Role.DEV, "GET", "/test/diagnostics"));
    }

    @Test
    void undefinedAndLegacyRolesFailClosed() {
        assertFalse(AccountRolePolicy.canAccess(User.Role.AUTHORITY, "GET", "/posts"));
        assertFalse(AccountRolePolicy.canAccess(User.Role.TESTER, "GET", "/posts"));
        assertFalse(AccountRolePolicy.canAccess(User.Role.CAMPUS_CONNECT, "GET", "/map/poi"));
        assertFalse(AccountRolePolicy.canAccess(User.Role.ADMIN, "GET", "/posts"));
        assertFalse(AccountRolePolicy.canAccess(User.Role.MODERATOR, "GET", "/posts"));
        assertFalse(AccountRolePolicy.canAccess(null, "GET", "/events"));
    }
}

package com.dorm.common.security;

/** Checks permissions for a server-authenticated administrative principal. */
public interface PermissionChecker {
    void requirePermissions(AuthenticatedUser user, String... requiredPermissions);
}

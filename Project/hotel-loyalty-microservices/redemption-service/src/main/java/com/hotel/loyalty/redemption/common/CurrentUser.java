package com.hotel.loyalty.redemption.common;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Helpers for the authenticated caller (the JWT subject is the user's uid).
 *
 * @since 2.0
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    /** uid of the caller. */
    public static String uid() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    /** True when the caller is a manager. */
    public static boolean isManager() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_MANAGER".equals(a.getAuthority()));
    }

    /**
     * IDOR defence: a guest may only touch their own data; managers may touch any.
     *
     * @param uid the uid named in the request
     */
    public static void checkSelfOrManager(String uid) {
        if (!isManager() && !uid.equals(uid())) {
            throw new AccessDeniedException("Not your resource");
        }
    }
}

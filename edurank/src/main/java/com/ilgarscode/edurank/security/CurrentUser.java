package com.ilgarscode.edurank.security;

import com.ilgarscode.edurank.exception.ForbiddenException;
import com.ilgarscode.edurank.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Access to the authenticated user of the current request. */
@Component
public class CurrentUser {

    private static final String ADMIN_AUTHORITY = "ROLE_ADMIN";

    public String id() {
        return authentication().getName();
    }

    public boolean isAdmin() {
        return authentication().getAuthorities()
                .stream()
                .anyMatch(a -> ADMIN_AUTHORITY.equals(a.getAuthority()));
    }

    /** Throws 403 unless the current user owns the resource or is an admin. */
    public void requireSelfOrAdmin(String ownerId, String message) {
        if (!isAdmin() && !id().equals(ownerId)) {
            throw new ForbiddenException(message);
        }
    }

    private Authentication authentication() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new UnauthorizedException("Autentifikasiya tələb olunur");
        }

        return authentication;
    }
}

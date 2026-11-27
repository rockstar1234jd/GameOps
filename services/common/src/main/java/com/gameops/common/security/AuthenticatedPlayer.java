package com.gameops.common.security;

import com.gameops.common.error.BadRequestException;
import com.gameops.common.error.ForbiddenOperationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

/**
 * Derives caller identity and authorization checks from a validated JWT.
 */
public final class AuthenticatedPlayer {

    private AuthenticatedPlayer() {
    }

    public static UUID requirePlayerId(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null) {
            throw new BadRequestException("INVALID_SUBJECT", "JWT subject is required");
        }
        try {
            return UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("INVALID_SUBJECT", "JWT subject must be a valid UUID");
        }
    }

    public static boolean isAdmin(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    /**
     * Resolves target player ID: defaults to JWT subject when omitted, or enforces ownership unless caller is ADMIN.
     */
    public static UUID resolveTargetPlayerId(Jwt jwt, Authentication authentication, UUID requestedPlayerId) {
        UUID tokenPlayerId = requirePlayerId(jwt);
        if (requestedPlayerId == null || requestedPlayerId.equals(tokenPlayerId)) {
            return tokenPlayerId;
        }
        if (isAdmin(authentication)) {
            return requestedPlayerId;
        }
        throw new ForbiddenOperationException(
                "PLAYER_IDENTITY_MISMATCH",
                "Cannot perform operation on behalf of another player without ADMIN role"
        );
    }
}

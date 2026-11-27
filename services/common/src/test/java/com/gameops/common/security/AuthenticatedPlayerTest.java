package com.gameops.common.security;

import com.gameops.common.error.BadRequestException;
import com.gameops.common.error.ForbiddenOperationException;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthenticatedPlayerTest {

    @Test
    void requirePlayerIdParsesValidUuidSubject() {
        UUID id = UUID.randomUUID();
        Jwt jwt = Jwt.withTokenValue("tok")
                .header("alg", "HS256")
                .subject(id.toString())
                .issuedAt(Instant.now())
                .build();

        assertThat(AuthenticatedPlayer.requirePlayerId(jwt)).isEqualTo(id);
    }

    @Test
    void requirePlayerIdRejectsInvalidSubject() {
        Jwt jwt = Jwt.withTokenValue("tok")
                .header("alg", "HS256")
                .subject("not-a-uuid")
                .build();

        assertThatThrownBy(() -> AuthenticatedPlayer.requirePlayerId(jwt))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void resolveTargetPlayerIdEnforcesOwnershipForNonAdmin() {
        UUID caller = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        Jwt jwt = Jwt.withTokenValue("tok")
                .header("alg", "HS256")
                .subject(caller.toString())
                .build();
        var playerAuth = new TestingAuthenticationToken(jwt, null, "ROLE_PLAYER");
        var adminAuth = new TestingAuthenticationToken(jwt, null, "ROLE_ADMIN");

        assertThat(AuthenticatedPlayer.resolveTargetPlayerId(jwt, playerAuth, null)).isEqualTo(caller);
        assertThat(AuthenticatedPlayer.resolveTargetPlayerId(jwt, playerAuth, caller)).isEqualTo(caller);
        assertThat(AuthenticatedPlayer.resolveTargetPlayerId(jwt, adminAuth, other)).isEqualTo(other);

        assertThatThrownBy(() -> AuthenticatedPlayer.resolveTargetPlayerId(jwt, playerAuth, other))
                .isInstanceOf(ForbiddenOperationException.class);
    }
}

package com.gameops.player;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PlayerApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${gameops.security.jwt-secret}")
    private String jwtSecret;

    @Test
    void unauthenticatedRequestsReturn401WithRequestId() throws Exception {
        mockMvc.perform(post("/api/v1/players")
                        .header("X-Request-Id", "req-unauth-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"neo\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("X-Request-Id", "req-unauth-1"))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.requestId").value("req-unauth-1"));
    }

    @Test
    void createAndReadPlayerEnforcesValidationUniquenessAndOwnership() throws Exception {
        UUID playerId = UUID.randomUUID();
        String playerToken = signToken(playerId, List.of("PLAYER"));
        String adminToken = signToken(UUID.randomUUID(), List.of("ADMIN"));

        // Invalid username -> 400
        mockMvc.perform(post("/api/v1/players")
                        .header("Authorization", "Bearer " + playerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        // Create player -> 201
        mockMvc.perform(post("/api/v1/players")
                        .header("Authorization", "Bearer " + playerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"CommanderShepard\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(playerId.toString()))
                .andExpect(jsonPath("$.username").value("CommanderShepard"));

        // Read player -> 200
        mockMvc.perform(get("/api/v1/players/{id}", playerId)
                        .header("Authorization", "Bearer " + playerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("CommanderShepard"));

        // Read missing player -> 404
        mockMvc.perform(get("/api/v1/players/{id}", UUID.randomUUID())
                        .header("Authorization", "Bearer " + playerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PLAYER_NOT_FOUND"));

        // Duplicate username (case-insensitive) by admin -> 409
        mockMvc.perform(post("/api/v1/players")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"commandershepard\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USERNAME_ALREADY_EXISTS"));

        // Non-admin trying to impersonate another player ID -> 403
        UUID someoneElse = UUID.randomUUID();
        String body = objectMapper.writeValueAsString(Map.of("id", someoneElse, "username", "imposter"));
        mockMvc.perform(post("/api/v1/players")
                        .header("Authorization", "Bearer " + playerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PLAYER_IDENTITY_MISMATCH"));

        // Admin stats restricted for PLAYER -> 403, allowed for ADMIN -> 200
        mockMvc.perform(get("/api/v1/admin/stats")
                        .header("Authorization", "Bearer " + playerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPlayers").isNumber());

        // Public health probe -> 200
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    private String signToken(UUID subject, List<String> roles) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(subject.toString())
                .claim("roles", roles)
                .issueTime(new Date())
                .expirationTime(Date.from(Instant.now().plusSeconds(3600)))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(new MACSigner(jwtSecret.getBytes(StandardCharsets.UTF_8)));
        return jwt.serialize();
    }
}

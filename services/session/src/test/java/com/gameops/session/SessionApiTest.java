package com.gameops.session;

import com.fasterxml.jackson.databind.JsonNode;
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
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SessionApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${gameops.security.jwt-secret}")
    private String jwtSecret;

    @Test
    void sessionLifecycleEnforcesCapacityOwnershipAndStateTransitions() throws Exception {
        UUID ownerId = UUID.randomUUID();
        UUID player2Id = UUID.randomUUID();
        UUID player3Id = UUID.randomUUID();
        String ownerToken = signToken(ownerId, List.of("PLAYER"));
        String p2Token = signToken(player2Id, List.of("PLAYER"));
        String p3Token = signToken(player3Id, List.of("PLAYER"));
        String adminToken = signToken(UUID.randomUUID(), List.of("ADMIN"));

        // Unauthenticated -> 401
        mockMvc.perform(post("/api/v1/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"capacity\":2}"))
                .andExpect(status().isUnauthorized());

        // Invalid capacity -> 400
        mockMvc.perform(post("/api/v1/sessions")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"capacity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        // Create session capacity 2 -> 201
        MvcResult createResult = mockMvc.perform(post("/api/v1/sessions")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"capacity\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.capacity").value(2))
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        String sessionId = createdJson.get("id").asText();

        // Owner joins -> 200
        mockMvc.perform(post("/api/v1/sessions/{id}/join", sessionId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberCount").value(1));

        // Duplicate join -> 409
        mockMvc.perform(post("/api/v1/sessions/{id}/join", sessionId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_JOINED"));

        // Player 2 joins -> 200 (now full)
        mockMvc.perform(post("/api/v1/sessions/{id}/join", sessionId)
                        .header("Authorization", "Bearer " + p2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberCount").value(2));

        // Player 3 rejected because capacity reached -> 409
        mockMvc.perform(post("/api/v1/sessions/{id}/join", sessionId)
                        .header("Authorization", "Bearer " + p3Token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SESSION_FULL"));

        // Non-owner cannot close session -> 403
        mockMvc.perform(post("/api/v1/sessions/{id}/close", sessionId)
                        .header("Authorization", "Bearer " + p2Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SESSION_CLOSE_FORBIDDEN"));

        // Owner closes session -> 200
        mockMvc.perform(post("/api/v1/sessions/{id}/close", sessionId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        // Double close -> 409
        mockMvc.perform(post("/api/v1/sessions/{id}/close", sessionId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SESSION_ALREADY_CLOSED"));

        // Joining closed session -> 409
        mockMvc.perform(post("/api/v1/sessions/{id}/join", sessionId)
                        .header("Authorization", "Bearer " + p3Token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SESSION_CLOSED"));

        // Read missing session -> 404
        mockMvc.perform(get("/api/v1/sessions/{id}", UUID.randomUUID())
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNotFound());

        // Admin stats restricted for player, allowed for admin
        mockMvc.perform(get("/api/v1/admin/stats")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.closedSessions").isNumber());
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

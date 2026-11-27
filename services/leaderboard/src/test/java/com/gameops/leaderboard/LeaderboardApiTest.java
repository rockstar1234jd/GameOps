package com.gameops.leaderboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gameops.leaderboard.domain.BestScoreEntity;
import com.gameops.leaderboard.domain.BestScoreId;
import com.gameops.leaderboard.repository.BestScoreRepository;
import com.gameops.leaderboard.repository.ScoreEventRepository;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LeaderboardApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ScoreEventRepository scoreEventRepository;

    @Autowired
    private BestScoreRepository bestScoreRepository;

    @Value("${gameops.security.jwt-secret}")
    private String jwtSecret;

    @BeforeEach
    void cleanDb() {
        bestScoreRepository.deleteAll();
        scoreEventRepository.deleteAll();
    }

    @Test
    void scoreIngestionSupportsIdempotentReplayAndRejectsConflictsAndBadInputs() throws Exception {
        UUID playerId = UUID.randomUUID();
        String playerToken = signToken(playerId, List.of("PLAYER"));
        String adminToken = signToken(UUID.randomUUID(), List.of("ADMIN"));

        // Unauthenticated -> 401
        mockMvc.perform(post("/api/v1/scores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventId\":\"e0\",\"gameId\":\"apex\",\"season\":1,\"score\":100}"))
                .andExpect(status().isUnauthorized());

        // Negative score -> 400
        mockMvc.perform(post("/api/v1/scores")
                        .header("Authorization", "Bearer " + playerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventId\":\"e-neg\",\"gameId\":\"apex\",\"season\":1,\"score\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        // Impersonation by non-admin -> 403
        String spoofBody = objectMapper.writeValueAsString(Map.of(
                "eventId", "e-spoof",
                "playerId", UUID.randomUUID(),
                "gameId", "apex",
                "season", 1,
                "score", 500
        ));
        mockMvc.perform(post("/api/v1/scores")
                        .header("Authorization", "Bearer " + playerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(spoofBody))
                .andExpect(status().isForbidden());

        // First submission -> 201
        String eventPayload = "{\"eventId\":\"evt-100\",\"gameId\":\"apex\",\"season\":1,\"score\":1500}";
        mockMvc.perform(post("/api/v1/scores")
                        .header("Authorization", "Bearer " + playerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(eventPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.duplicate").value(false))
                .andExpect(jsonPath("$.personalBest").value(1500));

        // Identical duplicate replay -> 200 without double counting
        mockMvc.perform(post("/api/v1/scores")
                        .header("Authorization", "Bearer " + playerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(eventPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicate").value(true))
                .andExpect(jsonPath("$.personalBest").value(1500));

        assertThat(scoreEventRepository.count()).isEqualTo(1);

        // Conflicting payload with same eventId -> 409
        mockMvc.perform(post("/api/v1/scores")
                        .header("Authorization", "Bearer " + playerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventId\":\"evt-100\",\"gameId\":\"apex\",\"season\":1,\"score\":9999}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SCORE_EVENT_CONFLICT"));

        // Lower score keeps personal best at 1500
        mockMvc.perform(post("/api/v1/scores")
                        .header("Authorization", "Bearer " + playerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventId\":\"evt-101\",\"gameId\":\"apex\",\"season\":1,\"score\":900}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.personalBest").value(1500));

        // Admin stats restricted for player, allowed for admin
        mockMvc.perform(get("/api/v1/admin/stats")
                        .header("Authorization", "Bearer " + playerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalScoreEvents").value(2));
    }

    @Test
    void leaderboardRanksDeterministicallyWithTieBreaksAndPagination() throws Exception {
        UUID p1 = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID p2 = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID p3 = UUID.fromString("00000000-0000-0000-0000-000000000003");
        UUID p4 = UUID.fromString("00000000-0000-0000-0000-000000000004");

        Instant t1 = Instant.parse("2026-01-01T10:00:00Z");
        Instant t2 = Instant.parse("2026-01-01T10:05:00Z");

        // p3 has highest score; p2 and p1 tie at 2000 (p2 achieved earlier so p2 beats p1); p4 lowest
        bestScoreRepository.saveAll(List.of(
                new BestScoreEntity(new BestScoreId(p1, "titanfall", 2), 2000L, t2),
                new BestScoreEntity(new BestScoreId(p2, "titanfall", 2), 2000L, t1),
                new BestScoreEntity(new BestScoreId(p3, "titanfall", 2), 3500L, t2),
                new BestScoreEntity(new BestScoreId(p4, "titanfall", 2), 1200L, t1)
        ));

        String token = signToken(p1, List.of("PLAYER"));

        // Limit bounds check -> 400
        mockMvc.perform(get("/api/v1/leaderboards/titanfall?season=2&limit=101")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        // Page 0, limit 2 -> [p3 (rank 1), p2 (rank 2)]
        mockMvc.perform(get("/api/v1/leaderboards/titanfall?season=2&limit=2&page=0")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEntries").value(4))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.entries[0].rank").value(1))
                .andExpect(jsonPath("$.entries[0].playerId").value(p3.toString()))
                .andExpect(jsonPath("$.entries[1].rank").value(2))
                .andExpect(jsonPath("$.entries[1].playerId").value(p2.toString()));

        // Page 1, limit 2 -> [p1 (rank 3), p4 (rank 4)]
        mockMvc.perform(get("/api/v1/leaderboards/titanfall?season=2&limit=2&page=1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[0].rank").value(3))
                .andExpect(jsonPath("$.entries[0].playerId").value(p1.toString()))
                .andExpect(jsonPath("$.entries[1].rank").value(4))
                .andExpect(jsonPath("$.entries[1].playerId").value(p4.toString()));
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

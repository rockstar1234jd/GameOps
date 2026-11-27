package com.gameops.leaderboard.api;

import com.gameops.common.security.AuthenticatedPlayer;
import com.gameops.common.web.RequestCorrelationFilter;
import com.gameops.leaderboard.service.LeaderboardService;
import com.gameops.leaderboard.service.ScoreIngestionCoordinator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(name = "Scores & Leaderboards", description = "Idempotent score ingestion and ranked seasonal leaderboards")
public class LeaderboardController {

    private final ScoreIngestionCoordinator coordinator;
    private final LeaderboardService leaderboardService;

    public LeaderboardController(ScoreIngestionCoordinator coordinator, LeaderboardService leaderboardService) {
        this.coordinator = coordinator;
        this.leaderboardService = leaderboardService;
    }

    @PostMapping("/scores")
    @Operation(summary = "Submit score event (201 created, 200 idempotent replay, 409 conflict)")
    public ResponseEntity<ScoreSubmissionResponse> submitScore(
            @Valid @RequestBody SubmitScoreRequest request,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication
    ) {
        UUID playerId = AuthenticatedPlayer.resolveTargetPlayerId(jwt, authentication, request.playerId());
        ScoreSubmissionResponse response = coordinator.submitScore(
                request.eventId().trim(),
                playerId,
                request.gameId().trim(),
                request.season(),
                request.score()
        );
        HttpStatus status = response.duplicate() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status)
                .header(RequestCorrelationFilter.REQUEST_ID_HEADER, RequestCorrelationFilter.currentRequestId())
                .body(response);
    }

    @GetMapping("/leaderboards/{gameId}")
    @Operation(summary = "Query ranked leaderboard for a game and season")
    public ResponseEntity<LeaderboardResponse> getLeaderboard(
            @PathVariable
            @NotBlank
            @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Invalid gameId format")
            String gameId,
            @RequestParam(defaultValue = "1") @Min(1) @Max(10000) int season,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit,
            @RequestParam(defaultValue = "0") @Min(0) int page
    ) {
        return ResponseEntity.ok(leaderboardService.getLeaderboard(gameId.trim(), season, page, limit));
    }
}

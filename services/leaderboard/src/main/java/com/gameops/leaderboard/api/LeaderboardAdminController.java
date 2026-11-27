package com.gameops.leaderboard.api;

import com.gameops.common.config.GameOpsCommonProperties;
import com.gameops.leaderboard.service.LeaderboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Leaderboard Admin", description = "Administrative leaderboard operations (ROLE_ADMIN only)")
public class LeaderboardAdminController {

    private final LeaderboardService leaderboardService;
    private final GameOpsCommonProperties commonProperties;

    public LeaderboardAdminController(
            LeaderboardService leaderboardService,
            GameOpsCommonProperties commonProperties
    ) {
        this.leaderboardService = leaderboardService;
        this.commonProperties = commonProperties;
    }

    @GetMapping("/stats")
    @Operation(summary = "Get leaderboard service admin stats")
    public Map<String, Object> stats() {
        return Map.of(
                "service", commonProperties.getName(),
                "version", commonProperties.getVersion(),
                "totalScoreEvents", leaderboardService.countScoreEvents(),
                "timestamp", Instant.now()
        );
    }

    @PostMapping("/cache/evict")
    @Operation(summary = "Manually evict cached leaderboard pages for a game and season")
    public Map<String, Object> evictCache(
            @RequestParam String gameId,
            @RequestParam(defaultValue = "1") int season
    ) {
        leaderboardService.evictCache(gameId, season);
        return Map.of("evicted", true, "gameId", gameId, "season", season);
    }
}

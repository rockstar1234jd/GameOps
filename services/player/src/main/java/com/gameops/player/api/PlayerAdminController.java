package com.gameops.player.api;

import com.gameops.common.config.GameOpsCommonProperties;
import com.gameops.player.service.PlayerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Player Admin", description = "Administrative player endpoints (ROLE_ADMIN only)")
public class PlayerAdminController {

    private final PlayerService playerService;
    private final GameOpsCommonProperties commonProperties;

    public PlayerAdminController(PlayerService playerService, GameOpsCommonProperties commonProperties) {
        this.playerService = playerService;
        this.commonProperties = commonProperties;
    }

    @GetMapping("/stats")
    @Operation(summary = "Get player service admin stats")
    public Map<String, Object> stats() {
        return Map.of(
                "service", commonProperties.getName(),
                "version", commonProperties.getVersion(),
                "totalPlayers", playerService.countPlayers(),
                "timestamp", Instant.now()
        );
    }
}

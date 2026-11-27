package com.gameops.session.api;

import com.gameops.common.config.GameOpsCommonProperties;
import com.gameops.session.domain.SessionStatus;
import com.gameops.session.service.SessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Session Admin", description = "Administrative session endpoints (ROLE_ADMIN only)")
public class SessionAdminController {

    private final SessionService sessionService;
    private final GameOpsCommonProperties commonProperties;

    public SessionAdminController(SessionService sessionService, GameOpsCommonProperties commonProperties) {
        this.sessionService = sessionService;
        this.commonProperties = commonProperties;
    }

    @GetMapping("/stats")
    @Operation(summary = "Get session service admin stats")
    public Map<String, Object> stats() {
        return Map.of(
                "service", commonProperties.getName(),
                "version", commonProperties.getVersion(),
                "openSessions", sessionService.countByStatus(SessionStatus.OPEN),
                "closedSessions", sessionService.countByStatus(SessionStatus.CLOSED),
                "timestamp", Instant.now()
        );
    }
}

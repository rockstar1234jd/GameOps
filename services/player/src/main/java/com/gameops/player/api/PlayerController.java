package com.gameops.player.api;

import com.gameops.common.security.AuthenticatedPlayer;
import com.gameops.common.web.RequestCorrelationFilter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
import com.gameops.player.service.PlayerService;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/players")
@Validated
@Tag(name = "Players", description = "Player profile registration and lookup")
public class PlayerController {

    private final PlayerService playerService;

    public PlayerController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @PostMapping
    @Operation(summary = "Create player profile")
    public ResponseEntity<PlayerResponse> createPlayer(
            @Valid @RequestBody CreatePlayerRequest request,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication
    ) {
        UUID targetId = resolveCreateId(request, jwt, authentication);
        PlayerResponse created = playerService.createPlayer(targetId, request.username());
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(RequestCorrelationFilter.REQUEST_ID_HEADER, RequestCorrelationFilter.currentRequestId())
                .body(created);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Read player profile by ID")
    public ResponseEntity<PlayerResponse> getPlayer(@PathVariable UUID id) {
        return ResponseEntity.ok(playerService.getPlayer(id));
    }

    @GetMapping
    @Operation(summary = "List player profiles (paginated)")
    public ResponseEntity<Page<PlayerResponse>> listPlayers(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(playerService.listPlayers(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        ));
    }

    private UUID resolveCreateId(CreatePlayerRequest request, Jwt jwt, Authentication authentication) {
        if (AuthenticatedPlayer.isAdmin(authentication)) {
            return request.id() != null ? request.id() : UUID.randomUUID();
        }
        return AuthenticatedPlayer.resolveTargetPlayerId(jwt, authentication, request.id());
    }
}

package com.gameops.session.api;

import com.gameops.common.security.AuthenticatedPlayer;
import com.gameops.common.web.RequestCorrelationFilter;
import com.gameops.session.service.SessionService;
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

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/sessions")
@Validated
@Tag(name = "Sessions", description = "Concurrency-safe game session lifecycle management")
public class SessionController {

    private final SessionService sessionService;

    public SessionController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @PostMapping
    @Operation(summary = "Create a new game session")
    public ResponseEntity<SessionResponse> createSession(
            @Valid @RequestBody CreateSessionRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID ownerId = AuthenticatedPlayer.requirePlayerId(jwt);
        SessionResponse created = sessionService.createSession(ownerId, request.capacity());
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(RequestCorrelationFilter.REQUEST_ID_HEADER, RequestCorrelationFilter.currentRequestId())
                .body(created);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get session details and current members")
    public ResponseEntity<SessionResponse> getSession(@PathVariable UUID id) {
        return ResponseEntity.ok(sessionService.getSession(id));
    }

    @GetMapping
    @Operation(summary = "List game sessions (paginated)")
    public ResponseEntity<Page<SessionResponse>> listSessions(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(sessionService.listSessions(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        ));
    }

    @PostMapping("/{id}/join")
    @Operation(summary = "Join an open game session")
    public ResponseEntity<SessionResponse> joinSession(
            @PathVariable UUID id,
            @RequestBody(required = false) JoinSessionRequest request,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication
    ) {
        UUID requestedPlayerId = request != null ? request.playerId() : null;
        UUID playerId = AuthenticatedPlayer.resolveTargetPlayerId(jwt, authentication, requestedPlayerId);
        return ResponseEntity.ok(sessionService.joinSession(id, playerId));
    }

    @PostMapping("/{id}/close")
    @Operation(summary = "Close a game session (owner or ADMIN only)")
    public ResponseEntity<SessionResponse> closeSession(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication
    ) {
        UUID actorId = AuthenticatedPlayer.requirePlayerId(jwt);
        boolean isAdmin = AuthenticatedPlayer.isAdmin(authentication);
        return ResponseEntity.ok(sessionService.closeSession(id, actorId, isAdmin));
    }
}

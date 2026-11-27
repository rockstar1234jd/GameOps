package com.gameops.player.api;

import com.gameops.player.domain.PlayerEntity;

import java.time.Instant;
import java.util.UUID;

public record PlayerResponse(UUID id, String username, Instant createdAt) {
    public static PlayerResponse from(PlayerEntity entity) {
        return new PlayerResponse(entity.getId(), entity.getUsername(), entity.getCreatedAt());
    }
}

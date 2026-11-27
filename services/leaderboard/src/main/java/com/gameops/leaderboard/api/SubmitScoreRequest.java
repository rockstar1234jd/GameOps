package com.gameops.leaderboard.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record SubmitScoreRequest(
        @NotBlank(message = "eventId is required")
        @Size(max = 128, message = "eventId must be at most 128 characters")
        String eventId,

        UUID playerId,

        @NotBlank(message = "gameId is required")
        @Size(max = 64, message = "gameId must be at most 64 characters")
        @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "gameId may contain only letters, digits, ., _, -")
        String gameId,

        @NotNull(message = "season is required")
        @Min(value = 1, message = "season must be >= 1")
        @Max(value = 10000, message = "season must be <= 10000")
        Integer season,

        @NotNull(message = "score is required")
        @Min(value = 0, message = "score must be nonnegative")
        Long score
) {
}

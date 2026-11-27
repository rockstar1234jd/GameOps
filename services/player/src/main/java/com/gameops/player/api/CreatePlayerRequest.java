package com.gameops.player.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreatePlayerRequest(
        UUID id,
        @NotBlank(message = "username is required")
        @Size(min = 3, max = 32, message = "username must be between 3 and 32 characters")
        @Pattern(regexp = "^[a-zA-Z0-9_.-]+$", message = "username may contain only letters, digits, _, ., -")
        String username
) {
}

package com.gameops.session.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CreateSessionRequest(
        @NotNull(message = "capacity is required")
        @Min(value = 1, message = "capacity must be >= 1")
        @Max(value = 100, message = "capacity must be <= 100")
        Integer capacity
) {
}

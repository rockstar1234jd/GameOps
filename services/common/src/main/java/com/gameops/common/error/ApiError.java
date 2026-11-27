package com.gameops.common.error;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/**
 * Standard JSON error payload returned by all GameOps services.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(
        String code,
        String message,
        String requestId,
        Instant timestamp,
        String path,
        List<FieldViolation> details
) {
    public record FieldViolation(String field, String message) {
    }

    public static ApiError of(String code, String message, String requestId, String path) {
        return new ApiError(code, message, requestId, Instant.now(), path, List.of());
    }

    public static ApiError of(
            String code,
            String message,
            String requestId,
            String path,
            List<FieldViolation> details
    ) {
        return new ApiError(code, message, requestId, Instant.now(), path, details);
    }
}

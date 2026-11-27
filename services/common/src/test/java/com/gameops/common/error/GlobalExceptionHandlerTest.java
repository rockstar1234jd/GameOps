package com.gameops.common.error;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsDatabaseFailureTo503ServiceUnavailable() {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/leaderboards/apex");
        ResponseEntity<ApiError> response = handler.handleDatabaseUnavailable(
                new DataAccessResourceFailureException("Connection refused"),
                req
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("SERVICE_UNAVAILABLE");
        assertThat(response.getBody().path()).isEqualTo("/api/v1/leaderboards/apex");
    }

    @Test
    void mapsDomainExceptionToConfiguredStatus() {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/sessions/1/join");
        ResponseEntity<ApiError> response = handler.handleGameOpsException(
                new ConflictException("SESSION_FULL", "Session has reached maximum capacity"),
                req
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("SESSION_FULL");
    }
}

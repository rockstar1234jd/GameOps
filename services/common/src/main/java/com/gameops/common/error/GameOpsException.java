package com.gameops.common.error;

import org.springframework.http.HttpStatus;

/**
 * Base domain exception carrying an HTTP status and stable machine-readable error code.
 */
public class GameOpsException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public GameOpsException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}

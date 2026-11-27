package com.gameops.common.error;

import org.springframework.http.HttpStatus;

public class ConflictException extends GameOpsException {
    public ConflictException(String code, String message) {
        super(HttpStatus.CONFLICT, code, message);
    }
}

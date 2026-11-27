package com.gameops.common.error;

import org.springframework.http.HttpStatus;

public class BadRequestException extends GameOpsException {
    public BadRequestException(String code, String message) {
        super(HttpStatus.BAD_REQUEST, code, message);
    }
}

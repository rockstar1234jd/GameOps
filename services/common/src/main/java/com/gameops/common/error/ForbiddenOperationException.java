package com.gameops.common.error;

import org.springframework.http.HttpStatus;

public class ForbiddenOperationException extends GameOpsException {
    public ForbiddenOperationException(String code, String message) {
        super(HttpStatus.FORBIDDEN, code, message);
    }
}

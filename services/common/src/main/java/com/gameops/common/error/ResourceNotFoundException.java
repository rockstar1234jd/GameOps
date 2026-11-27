package com.gameops.common.error;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends GameOpsException {
    public ResourceNotFoundException(String code, String message) {
        super(HttpStatus.NOT_FOUND, code, message);
    }
}

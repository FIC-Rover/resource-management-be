package com.fic.resource_management.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class AppException extends ResponseStatusException {

    private AppException(HttpStatus status, String message) {
        super(status, message);
    }

    public static AppException notFound(String message) {
        return new AppException(HttpStatus.NOT_FOUND, message);
    }

    public static AppException conflict(String message) {
        return new AppException(HttpStatus.CONFLICT, message);
    }

    public static AppException badGateway(String message) {
        return new AppException(HttpStatus.BAD_GATEWAY, message);
    }
}

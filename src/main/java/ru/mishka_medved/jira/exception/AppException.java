package ru.mishka_medved.jira.exception;

import org.springframework.http.HttpStatus;

/** Базовое бизнес-исключение приложения. */
public class AppException extends RuntimeException {

    private final HttpStatus status;

    public AppException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}

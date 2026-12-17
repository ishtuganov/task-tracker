package ru.ulstu.tracker.common;

/** У пользователя нет прав на действие (HTTP 403). */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}

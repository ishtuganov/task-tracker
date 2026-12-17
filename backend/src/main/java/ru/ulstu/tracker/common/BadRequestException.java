package ru.ulstu.tracker.common;

/** Некорректные данные запроса (HTTP 400). */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}

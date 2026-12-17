package ru.ulstu.tracker.common;

/** Запрошенный объект не найден (HTTP 404). */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}

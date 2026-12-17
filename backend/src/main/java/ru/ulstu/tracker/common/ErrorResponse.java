package ru.ulstu.tracker.common;

/** Тело ответа с ошибкой: {"error": "текст"}. */
public record ErrorResponse(String error) {
}

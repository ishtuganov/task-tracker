package ru.ulstu.tracker.tasks;

import ru.ulstu.tracker.common.ConflictException;

/** Недопустимый переход между статусами (HTTP 409). */
public class InvalidStatusTransitionException extends ConflictException {

    public InvalidStatusTransitionException(TaskStatus from, TaskStatus to) {
        super("Недопустимый переход статуса: " + from + " -> " + to);
    }
}

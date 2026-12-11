package ru.ulstu.tracker.tasks;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@Disabled
class TaskStatusTest {

    @ParameterizedTest
    @CsvSource({
        "BACKLOG, TODO",
        "TODO, IN_PROGRESS",
        "IN_PROGRESS, IN_REVIEW",
        "IN_REVIEW, DONE",
        "TODO, BACKLOG",
        "IN_PROGRESS, TODO",
        "IN_REVIEW, IN_PROGRESS",
        "DONE, IN_REVIEW"
    })
    void canMoveTo_adjacentStatuses_returnsTrue(TaskStatus from, TaskStatus to) {
        assertTrue(from.canMoveTo(to));
    }

    @ParameterizedTest
    @CsvSource({
        "BACKLOG, IN_PROGRESS",
        "BACKLOG, DONE",
        "TODO, DONE",
        "DONE, BACKLOG",
        "DONE, TODO",
        "BACKLOG, BACKLOG"
    })
    void canMoveTo_skippingOrSameStatus_returnsFalse(TaskStatus from, TaskStatus to) {
        assertFalse(from.canMoveTo(to));
    }

    @Test
    void canMoveTo_null_returnsFalse() {
        assertFalse(TaskStatus.BACKLOG.canMoveTo(null));
    }
}

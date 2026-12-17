package ru.ulstu.tracker.reports;

import java.util.Map;
import ru.ulstu.tracker.tasks.TaskStatus;

/** Состояние задач проекта: число задач в каждом статусе, доля выполненных и число просроченных. */
public record StatusReport(Map<TaskStatus, Long> counts, long total, double donePercent, long overdue) {
}

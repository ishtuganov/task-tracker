package ru.ulstu.tracker.reports;

import java.math.BigDecimal;
import ru.ulstu.tracker.tasks.TaskStatus;

public record PlanFactRow(Long taskId, String title, TaskStatus status, BigDecimal estimate, BigDecimal spent,
        BigDecimal difference, boolean overrun) {
}

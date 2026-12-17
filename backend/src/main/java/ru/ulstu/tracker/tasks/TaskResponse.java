package ru.ulstu.tracker.tasks;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public record TaskResponse(Long id, Long projectId, String title, String description, TaskStatus status,
        TaskPriority priority, Long assigneeId, String assigneeName, BigDecimal estimateHours, LocalDate dueDate,
        boolean overdue, List<String> labels, LocalDateTime createdAt, LocalDateTime updatedAt) {

    public static TaskResponse from(Task task) {
        List<String> labels = new ArrayList<>(task.getLabels());
        labels.sort(String::compareTo);
        return new TaskResponse(task.getId(), task.getProject().getId(), task.getTitle(), task.getDescription(),
                task.getStatus(), task.getPriority(),
                task.getAssignee() == null ? null : task.getAssignee().getId(),
                task.getAssignee() == null ? null : task.getAssignee().getName(),
                task.getEstimateHours(), task.getDueDate(), task.isOverdue(LocalDate.now()), labels,
                task.getCreatedAt(), task.getUpdatedAt());
    }
}

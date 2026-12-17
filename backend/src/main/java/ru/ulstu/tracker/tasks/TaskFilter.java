package ru.ulstu.tracker.tasks;

import java.util.Locale;

/** Условия поиска и фильтрации задач проекта. Незаданные условия (null) не учитываются. */
public record TaskFilter(TaskStatus status, Long assigneeId, TaskPriority priority, String label, String query) {

    public static TaskFilter none() {
        return new TaskFilter(null, null, null, null, null);
    }

    public boolean matches(Task task) {
        if (status != null && task.getStatus() != status) {
            return false;
        }
        if (priority != null && task.getPriority() != priority) {
            return false;
        }
        if (assigneeId != null
                && (task.getAssignee() == null || !assigneeId.equals(task.getAssignee().getId()))) {
            return false;
        }
        if (label != null && !label.isBlank() && !hasLabel(task, label)) {
            return false;
        }
        return query == null || query.isBlank() || containsText(task, query);
    }

    private static boolean hasLabel(Task task, String wanted) {
        String normalized = wanted.trim().toLowerCase(Locale.ROOT);
        return task.getLabels().stream().anyMatch(item -> item.toLowerCase(Locale.ROOT).equals(normalized));
    }

    private static boolean containsText(Task task, String text) {
        String needle = text.trim().toLowerCase(Locale.ROOT);
        String title = task.getTitle().toLowerCase(Locale.ROOT);
        String description = task.getDescription() == null ? "" : task.getDescription().toLowerCase(Locale.ROOT);
        return title.contains(needle) || description.contains(needle);
    }
}

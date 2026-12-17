package ru.ulstu.tracker.tasks;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import ru.ulstu.tracker.auth.AppUser;
import ru.ulstu.tracker.projects.Project;

/** Задача 16: поиск и фильтрация задач. */
class TaskFilterTest {

    private AppUser anna;
    private Task task;

    @BeforeEach
    void setUp() {
        AppUser author = new AppUser("ivan@example.com", "Иван", "HASH");
        anna = new AppUser("anna@example.com", "Анна", "HASH");
        ReflectionTestUtils.setField(anna, "id", 2L);
        task = new Task(new Project("Курсовой", null, author), "Сделать вход", "Форма и проверка пароля", author);
        task.update("Сделать вход", "Форма и проверка пароля", TaskPriority.HIGH, anna, null, null,
                Set.of("backend", "auth"));
    }

    @Test
    void none_matchesEverything() {
        assertTrue(TaskFilter.none().matches(task));
    }

    @Test
    void matches_byStatus() {
        assertTrue(new TaskFilter(TaskStatus.BACKLOG, null, null, null, null).matches(task));
        assertFalse(new TaskFilter(TaskStatus.DONE, null, null, null, null).matches(task));
    }

    @Test
    void matches_byAssigneeAndPriority() {
        assertTrue(new TaskFilter(null, 2L, TaskPriority.HIGH, null, null).matches(task));
        assertFalse(new TaskFilter(null, 3L, null, null, null).matches(task));
        assertFalse(new TaskFilter(null, null, TaskPriority.LOW, null, null).matches(task));
    }

    @Test
    void matches_byLabelIgnoringCase() {
        assertTrue(new TaskFilter(null, null, null, " Backend ", null).matches(task));
        assertFalse(new TaskFilter(null, null, null, "frontend", null).matches(task));
    }

    @Test
    void matches_byTextInTitleOrDescription() {
        assertTrue(new TaskFilter(null, null, null, null, "ВХОД").matches(task));
        assertTrue(new TaskFilter(null, null, null, null, "пароля").matches(task));
        assertFalse(new TaskFilter(null, null, null, null, "отчёт").matches(task));
    }

    @Test
    void matches_allConditionsMustHold() {
        assertFalse(new TaskFilter(TaskStatus.BACKLOG, 2L, TaskPriority.HIGH, "auth", "отчёт").matches(task));
    }

    @Test
    void isOverdue_onlyWhenDueDateHasPassedAndTaskIsNotDone() {
        LocalDate today = LocalDate.of(2026, 11, 10);
        task.update("t", null, TaskPriority.LOW, null, null, today.minusDays(1), Set.of());
        assertTrue(task.isOverdue(today));

        task.changeStatus(TaskStatus.DONE);
        assertFalse(task.isOverdue(today));

        task.changeStatus(TaskStatus.TODO);
        task.update("t", null, TaskPriority.LOW, null, null, today, Set.of());
        assertFalse(task.isOverdue(today));
    }
}

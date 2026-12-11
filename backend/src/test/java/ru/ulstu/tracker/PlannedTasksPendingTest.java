package ru.ulstu.tracker;

import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Приёмочные тесты для задач, которые ещё не реализованы. Номера соответствуют списку задач из ЛР2.
 * Когда задача будет готова, у теста убирается @Disabled и пишется проверка по критериям готовности.
 */
@Disabled
class PlannedTasksPendingTest {

    private static final String TODO = "Задача ещё не реализована";

    @Test
    @Disabled("Задача 7: администратор добавляет участника и меняет его роль")
    void task07_manageProjectMembersAndRoles() {
        fail(TODO);
    }

    @Test
    @Disabled("Задача 9: редактирование и удаление задачи")
    void task09_editAndDeleteTask() {
        fail(TODO);
    }

    @Test
    @Disabled("Задача 11: исполнитель, приоритет и метки")
    void task11_assigneePriorityAndLabels() {
        fail(TODO);
    }

    @Test
    @Disabled("Задача 12: плановая оценка задачи в часах")
    void task12_plannedEstimate() {
        fail(TODO);
    }

    @Test
    @Disabled("Задача 13: учёт затраченного времени")
    void task13_timeTracking() {
        fail(TODO);
    }

    @Test
    @Disabled("Задача 14: комментарии к задачам")
    void task14_comments() {
        fail(TODO);
    }

    @Test
    @Disabled("Задача 16: поиск и фильтрация задач")
    void task16_searchAndFilterTasks() {
        fail(TODO);
    }

    @Test
    @Disabled("Задача 19: отчёт о состоянии задач проекта")
    void task19_projectStatusReport() {
        fail(TODO);
    }

    @Test
    @Disabled("Задача 20: расчёт данных диаграммы сгорания")
    void task20_burndownCalculation() {
        fail(TODO);
    }

    @Test
    @Disabled("Задача 22: отчёт план/факт по трудозатратам")
    void task22_planActualReport() {
        fail(TODO);
    }
}

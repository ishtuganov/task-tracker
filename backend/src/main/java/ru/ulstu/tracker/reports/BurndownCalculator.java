package ru.ulstu.tracker.reports;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Расчёт данных диаграммы сгорания. Класс не зависит от Spring и базы данных:
 * получает готовые данные о задачах и возвращает точки графика.
 */
public final class BurndownCalculator {

    /** Событие смены статуса: с этой даты задача выполнена (done = true) или снова открыта (false). */
    public record DoneEvent(LocalDate date, boolean done) {
    }

    /** Снимок задачи для расчёта: оценка, дата создания и события выполнения по порядку. */
    public record TaskSnapshot(BigDecimal estimate, LocalDate createdOn, List<DoneEvent> events) {
    }

    private BurndownCalculator() {
        // служебный класс, объекты не создаются
    }

    public static List<BurndownPoint> calculate(List<TaskSnapshot> tasks, LocalDate from, LocalDate to) {
        List<BurndownPoint> points = new ArrayList<>();
        long days = to.toEpochDay() - from.toEpochDay() + 1;
        BigDecimal scope = remaining(tasks, from);
        for (long i = 0; i < days; i++) {
            LocalDate day = from.plusDays(i);
            BigDecimal ideal = days == 1
                    ? scope
                    : scope.multiply(BigDecimal.valueOf(days - 1 - i))
                            .divide(BigDecimal.valueOf(days - 1), 2, RoundingMode.HALF_UP);
            points.add(new BurndownPoint(day, ideal, remaining(tasks, day)));
        }
        return points;
    }

    /** Остаток трудозатрат на конец дня: оценки созданных к этому дню и ещё не выполненных задач. */
    static BigDecimal remaining(List<TaskSnapshot> tasks, LocalDate day) {
        BigDecimal sum = BigDecimal.ZERO;
        for (TaskSnapshot task : tasks) {
            if (task.estimate() != null && !task.createdOn().isAfter(day) && !isDone(task, day)) {
                sum = sum.add(task.estimate());
            }
        }
        return sum.setScale(2, RoundingMode.HALF_UP);
    }

    private static boolean isDone(TaskSnapshot task, LocalDate day) {
        boolean done = false;
        for (DoneEvent event : task.events()) {
            if (!event.date().isAfter(day)) {
                done = event.done();
            }
        }
        return done;
    }
}

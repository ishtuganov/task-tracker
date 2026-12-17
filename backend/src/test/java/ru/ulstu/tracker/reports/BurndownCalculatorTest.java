package ru.ulstu.tracker.reports;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import ru.ulstu.tracker.reports.BurndownCalculator.DoneEvent;
import ru.ulstu.tracker.reports.BurndownCalculator.TaskSnapshot;

/** Задача 20: расчёт данных диаграммы сгорания. */
class BurndownCalculatorTest {

    private static final LocalDate DAY0 = LocalDate.of(2026, 11, 2);

    private static BigDecimal bd(String value) {
        return new BigDecimal(value).setScale(2);
    }

    private static List<BigDecimal> actual(List<BurndownPoint> points) {
        return points.stream().map(BurndownPoint::actual).toList();
    }

    private static List<BigDecimal> ideal(List<BurndownPoint> points) {
        return points.stream().map(BurndownPoint::ideal).toList();
    }

    @Test
    void calculate_tasksFinishedOnDifferentDays_actualRemainingDecreasesStepByStep() {
        TaskSnapshot big = new TaskSnapshot(bd("8"), DAY0, List.of(new DoneEvent(DAY0.plusDays(4), true)));
        TaskSnapshot small = new TaskSnapshot(bd("4"), DAY0, List.of(new DoneEvent(DAY0.plusDays(2), true)));

        List<BurndownPoint> points = BurndownCalculator.calculate(List.of(big, small), DAY0, DAY0.plusDays(4));

        assertEquals(5, points.size());
        assertEquals(List.of(bd("12"), bd("12"), bd("8"), bd("8"), bd("0")), actual(points));
    }

    @Test
    void calculate_idealLineIsStraightFromInitialScopeToZero() {
        TaskSnapshot task = new TaskSnapshot(bd("12"), DAY0, List.of());

        List<BurndownPoint> points = BurndownCalculator.calculate(List.of(task), DAY0, DAY0.plusDays(4));

        assertEquals(List.of(bd("12"), bd("9"), bd("6"), bd("3"), bd("0")), ideal(points));
    }

    @Test
    void calculate_taskAddedLater_increasesActualRemaining() {
        TaskSnapshot first = new TaskSnapshot(bd("5"), DAY0, List.of());
        TaskSnapshot added = new TaskSnapshot(bd("3"), DAY0.plusDays(2), List.of());

        List<BurndownPoint> points = BurndownCalculator.calculate(List.of(first, added), DAY0, DAY0.plusDays(3));

        assertEquals(List.of(bd("5"), bd("5"), bd("8"), bd("8")), actual(points));
    }

    @Test
    void calculate_taskReopenedAfterDone_countsAsRemainingAgain() {
        TaskSnapshot task = new TaskSnapshot(bd("6"), DAY0,
                List.of(new DoneEvent(DAY0.plusDays(1), true), new DoneEvent(DAY0.plusDays(3), false)));

        List<BurndownPoint> points = BurndownCalculator.calculate(List.of(task), DAY0, DAY0.plusDays(4));

        assertEquals(List.of(bd("6"), bd("0"), bd("0"), bd("6"), bd("6")), actual(points));
    }

    @Test
    void calculate_taskWithoutEstimate_isIgnored() {
        TaskSnapshot noEstimate = new TaskSnapshot(null, DAY0, List.of());

        List<BurndownPoint> points = BurndownCalculator.calculate(List.of(noEstimate), DAY0, DAY0.plusDays(1));

        assertEquals(List.of(bd("0"), bd("0")), actual(points));
    }

    @Test
    void calculate_singleDay_idealEqualsInitialScope() {
        TaskSnapshot task = new TaskSnapshot(bd("7"), DAY0, List.of());

        List<BurndownPoint> points = BurndownCalculator.calculate(List.of(task), DAY0, DAY0);

        assertEquals(1, points.size());
        assertEquals(bd("7"), points.get(0).ideal());
        assertEquals(bd("7"), points.get(0).actual());
    }

    @Test
    void calculate_noTasks_returnsZeroLine() {
        List<BurndownPoint> points = BurndownCalculator.calculate(List.of(), DAY0, DAY0.plusDays(2));

        assertTrue(points.stream().allMatch(point -> point.actual().signum() == 0));
    }
}

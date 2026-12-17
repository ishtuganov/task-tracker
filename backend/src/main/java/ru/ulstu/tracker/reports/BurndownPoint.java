package ru.ulstu.tracker.reports;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Точка диаграммы сгорания: идеальный и фактический остаток трудозатрат на конец дня. */
public record BurndownPoint(LocalDate date, BigDecimal ideal, BigDecimal actual) {
}

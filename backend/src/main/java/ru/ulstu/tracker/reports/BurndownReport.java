package ru.ulstu.tracker.reports;

import java.time.LocalDate;
import java.util.List;

public record BurndownReport(LocalDate from, LocalDate to, List<BurndownPoint> points) {
}

package ru.ulstu.tracker.reports;

import java.math.BigDecimal;
import java.util.List;

public record PlanFactReport(List<PlanFactRow> rows, BigDecimal totalEstimate, BigDecimal totalSpent) {
}

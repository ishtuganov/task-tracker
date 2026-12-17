package ru.ulstu.tracker.time;

import java.math.BigDecimal;
import java.util.List;

public record TimeSummaryResponse(List<TimeEntryResponse> entries, BigDecimal totalHours) {
}

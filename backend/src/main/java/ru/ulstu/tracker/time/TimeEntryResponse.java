package ru.ulstu.tracker.time;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TimeEntryResponse(Long id, Long userId, String userName, BigDecimal hours, LocalDate date,
        String note) {

    public static TimeEntryResponse from(TimeEntry entry) {
        return new TimeEntryResponse(entry.getId(), entry.getUser().getId(), entry.getUser().getName(),
                entry.getHours(), entry.getWorkDate(), entry.getNote());
    }
}

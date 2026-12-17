package ru.ulstu.tracker.tasks;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record TaskUpdateRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 2000) String description,
        @NotNull TaskPriority priority,
        Long assigneeId,
        @DecimalMin("0.0") @Digits(integer = 4, fraction = 2) BigDecimal estimateHours,
        LocalDate dueDate,
        @Size(max = 10) List<@Size(max = 30) String> labels) {
}

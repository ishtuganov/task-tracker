package ru.ulstu.tracker.time;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record TimeRequest(
        @NotNull @DecimalMin("0.01") @DecimalMax("24.00") BigDecimal hours,
        LocalDate date,
        @Size(max = 255) String note) {
}

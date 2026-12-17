package ru.ulstu.tracker.projects;

import jakarta.validation.constraints.NotNull;

public record RoleRequest(@NotNull ProjectRole role) {
}

package ru.mishka_medved.jira.dto.task;

import jakarta.validation.constraints.NotNull;
import ru.mishka_medved.jira.enums.TaskStatus;

public record TaskStatusRequest(
        @NotNull(message = "Status is required")
        TaskStatus status
) {}

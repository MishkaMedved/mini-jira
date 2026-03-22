package ru.mishka_medved.jira.dto.task;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.mishka_medved.jira.enums.Priority;

public record TaskRequest(

        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must be up to 200 characters")
        String title,

        String description,

        @NotNull(message = "Priority is required")
        Priority priority,

        Long assigneeId,

        // null — корневая задача, non-null — подзадача
        Long parentId
) {}

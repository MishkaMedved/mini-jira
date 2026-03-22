package ru.mishka_medved.jira.dto.task;

import ru.mishka_medved.jira.enums.Priority;
import ru.mishka_medved.jira.enums.TaskStatus;

import java.time.LocalDateTime;

public record TaskResponse(
        Long id,
        String title,
        String description,
        TaskStatus status,
        Priority priority,
        Long projectId,
        String projectName,
        Long assigneeId,
        String assigneeUsername,
        Long reporterId,
        String reporterUsername,
        Long parentId,
        int subtaskCount,
        int commentCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}

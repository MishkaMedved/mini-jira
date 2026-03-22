package ru.mishka_medved.jira.dto.task;

import ru.mishka_medved.jira.enums.Priority;
import ru.mishka_medved.jira.enums.TaskStatus;

/** Параметры фильтрации/поиска задач (все поля опциональны). */
public record TaskFilterRequest(
        String search,       // поиск по title / description
        TaskStatus status,
        Priority priority,
        Long assigneeId,
        Long reporterId
) {}

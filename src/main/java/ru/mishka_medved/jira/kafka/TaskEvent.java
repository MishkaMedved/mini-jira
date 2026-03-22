package ru.mishka_medved.jira.kafka;

import ru.mishka_medved.jira.enums.TaskStatus;

import java.time.LocalDateTime;

/**
 * Универсальное событие задачи, отправляемое в Kafka.
 * Тип события определяется полем {@code eventType}.
 */
public record TaskEvent(
        EventType eventType,
        Long      taskId,
        String    taskTitle,
        Long      projectId,
        String    assigneeUsername,  // null если не назначен
        String    reporterUsername,
        TaskStatus newStatus,        // null для событий не связанных со статусом
        LocalDateTime occurredAt
) {
    public enum EventType {
        TASK_CREATED,
        TASK_ASSIGNED,
        STATUS_CHANGED,
        COMMENT_ADDED
    }
}

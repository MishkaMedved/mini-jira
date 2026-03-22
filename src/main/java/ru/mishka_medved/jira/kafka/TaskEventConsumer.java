package ru.mishka_medved.jira.kafka;

import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Консьюмер событий задач.
 * Сейчас логирует — в будущем можно добавить email/push уведомления.
 */
@Slf4j
@Component
public class TaskEventConsumer {

    @KafkaListener(topics = KafkaTopics.TASK_EVENTS, groupId = "${spring.kafka.consumer.group-id}")
    public void consume(TaskEvent event) {
        switch (event.eventType()) {
            case TASK_CREATED -> log.info("[KAFKA] Task created: '{}' (id={}) in project {}",
                    event.taskTitle(), event.taskId(), event.projectId());

            case TASK_ASSIGNED -> log.info("[KAFKA] Task '{}' assigned to '{}'",
                    event.taskTitle(), event.assigneeUsername());

            case STATUS_CHANGED -> log.info("[KAFKA] Task '{}' status → {}",
                    event.taskTitle(), event.newStatus());

            case COMMENT_ADDED -> log.info("[KAFKA] New comment on task '{}' by '{}'",
                    event.taskTitle(), event.reporterUsername());

            default -> log.warn("[KAFKA] Unknown event type: {}", event.eventType());
        }
    }
}

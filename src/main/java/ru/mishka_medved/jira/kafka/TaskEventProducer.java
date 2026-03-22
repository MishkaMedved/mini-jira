package ru.mishka_medved.jira.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskEventProducer {

    private final KafkaTemplate<String, TaskEvent> kafkaTemplate;

    /**
     * Отправляет событие в топик {@code task.events}.
     * Ключ = taskId (обеспечивает порядок событий одной задачи в одной партиции).
     */
    public void send(TaskEvent event) {
        String key = String.valueOf(event.taskId());
        CompletableFuture<SendResult<String, TaskEvent>> future =
                kafkaTemplate.send(KafkaTopics.TASK_EVENTS, key, event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to send TaskEvent [{}] for task {}: {}",
                        event.eventType(), event.taskId(), ex.getMessage());
            } else {
                log.debug("TaskEvent [{}] sent to partition {} offset {}",
                        event.eventType(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}

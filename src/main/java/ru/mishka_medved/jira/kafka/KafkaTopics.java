package ru.mishka_medved.jira.kafka;

/** Централизованное хранилище имён Kafka-топиков. */
public final class KafkaTopics {

    private KafkaTopics() {}

    public static final String TASK_EVENTS = "task.events";
}

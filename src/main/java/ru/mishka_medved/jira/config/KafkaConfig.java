package ru.mishka_medved.jira.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import ru.mishka_medved.jira.kafka.KafkaTopics;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic taskEventsTopic() {
        return TopicBuilder.name(KafkaTopics.TASK_EVENTS)
                .partitions(3)
                .replicas(1)
                .build();
    }
}

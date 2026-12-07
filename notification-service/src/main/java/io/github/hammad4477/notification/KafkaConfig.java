package io.github.hammad4477.notification;

import io.github.hammad4477.events.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    NewTopic orderStatusTopic() {
        return TopicBuilder.name(Topics.ORDER_STATUS).partitions(3).replicas(1).build();
    }
}

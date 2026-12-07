package io.github.hammad4477.order.config;

import io.github.hammad4477.events.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Every service declares the topics it reads and writes, so they exist with the
 * same partition count no matter which service starts first.
 */
@Configuration
public class KafkaConfig {

    @Bean
    NewTopic orderCreatedTopic() {
        return TopicBuilder.name(Topics.ORDER_CREATED).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic inventoryResultTopic() {
        return TopicBuilder.name(Topics.INVENTORY_RESULT).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic orderStatusTopic() {
        return TopicBuilder.name(Topics.ORDER_STATUS).partitions(3).replicas(1).build();
    }

    /** Retries a failing message 3 times, then parks it on a ".DLT" topic. */
    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, Object> template) {
        return new DefaultErrorHandler(new DeadLetterPublishingRecoverer(template), new FixedBackOff(1000L, 3));
    }
}

package io.github.hammad4477.order.messaging;

import io.github.hammad4477.events.OrderCreatedEvent;
import io.github.hammad4477.events.OrderStatusChangedEvent;
import io.github.hammad4477.events.Topics;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Bridges Spring application events to Kafka once the database transaction
 * has committed. The order id is the message key, so all events for one order
 * land in the same partition and stay in order.
 */
@Component
public class OrderEventPublisher {

    private final KafkaTemplate<String, Object> kafka;

    public OrderEventPublisher(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @TransactionalEventListener
    public void onOrderCreated(OrderCreatedEvent event) {
        kafka.send(Topics.ORDER_CREATED, event.orderId().toString(), event);
    }

    @TransactionalEventListener
    public void onStatusChanged(OrderStatusChangedEvent event) {
        kafka.send(Topics.ORDER_STATUS, event.orderId().toString(), event);
    }
}

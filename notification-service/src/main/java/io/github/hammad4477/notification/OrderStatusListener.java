package io.github.hammad4477.notification;

import io.github.hammad4477.events.OrderStatusChangedEvent;
import io.github.hammad4477.events.Topics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderStatusListener {

    private final NotificationService notifications;

    public OrderStatusListener(NotificationService notifications) {
        this.notifications = notifications;
    }

    @KafkaListener(topics = Topics.ORDER_STATUS)
    public void onStatusChanged(OrderStatusChangedEvent event) {
        notifications.notifyCustomer(event);
    }
}

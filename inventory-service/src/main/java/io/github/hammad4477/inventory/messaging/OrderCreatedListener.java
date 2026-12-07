package io.github.hammad4477.inventory.messaging;

import io.github.hammad4477.events.InventoryResultEvent;
import io.github.hammad4477.events.OrderCreatedEvent;
import io.github.hammad4477.events.Topics;
import io.github.hammad4477.inventory.service.InventoryService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class OrderCreatedListener {

    private final InventoryService inventory;
    private final KafkaTemplate<String, Object> kafka;

    public OrderCreatedListener(InventoryService inventory, KafkaTemplate<String, Object> kafka) {
        this.inventory = inventory;
        this.kafka = kafka;
    }

    /**
     * The reservation commits first, then the result is sent. If sending fails
     * the listener throws, Kafka redelivers the order, and the stored result is
     * replayed without reserving the stock twice.
     */
    @KafkaListener(topics = Topics.ORDER_CREATED)
    public void onOrderCreated(OrderCreatedEvent event)
            throws ExecutionException, InterruptedException, TimeoutException {
        InventoryResultEvent result = inventory.reserve(event);
        kafka.send(Topics.INVENTORY_RESULT, result.orderId().toString(), result).get(10, TimeUnit.SECONDS);
    }
}

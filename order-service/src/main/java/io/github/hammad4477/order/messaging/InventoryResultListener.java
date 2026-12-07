package io.github.hammad4477.order.messaging;

import io.github.hammad4477.events.InventoryResultEvent;
import io.github.hammad4477.events.Topics;
import io.github.hammad4477.order.service.OrderService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class InventoryResultListener {

    private final OrderService orderService;

    public InventoryResultListener(OrderService orderService) {
        this.orderService = orderService;
    }

    @KafkaListener(topics = Topics.INVENTORY_RESULT)
    public void onInventoryResult(InventoryResultEvent result) {
        orderService.applyInventoryResult(result);
    }
}

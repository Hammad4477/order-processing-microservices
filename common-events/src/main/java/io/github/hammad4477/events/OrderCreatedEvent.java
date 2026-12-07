package io.github.hammad4477.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Published by order-service when a customer places a new order. */
public record OrderCreatedEvent(
        Long orderId,
        String customerEmail,
        List<OrderLine> lines,
        BigDecimal totalAmount,
        Instant createdAt) {
}

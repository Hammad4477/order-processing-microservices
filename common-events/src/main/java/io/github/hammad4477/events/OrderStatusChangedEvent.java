package io.github.hammad4477.events;

import java.time.Instant;

/** Published by order-service whenever an order moves to a final status. */
public record OrderStatusChangedEvent(
        Long orderId,
        String customerEmail,
        String status,
        String reason,
        Instant changedAt) {
}

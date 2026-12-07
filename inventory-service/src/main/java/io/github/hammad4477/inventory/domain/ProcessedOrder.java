package io.github.hammad4477.inventory.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Remembers every order this service has already handled. Kafka delivers
 * at least once, so the same order event can arrive twice; this table makes
 * the consumer idempotent.
 */
@Entity
@Table(name = "processed_orders")
public class ProcessedOrder {

    @Id
    @Column(name = "order_id")
    private Long orderId;

    @Column(nullable = false)
    private boolean reserved;

    private String reason;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt = Instant.now();

    protected ProcessedOrder() {
    }

    public ProcessedOrder(Long orderId, boolean reserved, String reason) {
        this.orderId = orderId;
        this.reserved = reserved;
        this.reason = reason;
    }

    public Long getOrderId() {
        return orderId;
    }

    public boolean isReserved() {
        return reserved;
    }

    public String getReason() {
        return reason;
    }
}

package io.github.hammad4477.order.api;

import io.github.hammad4477.order.domain.Order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        String customerEmail,
        String status,
        String statusReason,
        BigDecimal totalAmount,
        Instant createdAt,
        Instant updatedAt,
        List<Item> items) {

    public record Item(String sku, int quantity, BigDecimal unitPrice) {
    }

    public static OrderResponse from(Order order) {
        List<Item> items = order.getItems().stream()
                .map(i -> new Item(i.getSku(), i.getQuantity(), i.getUnitPrice()))
                .toList();
        return new OrderResponse(order.getId(), order.getCustomerEmail(), order.getStatus().name(),
                order.getStatusReason(), order.getTotalAmount(), order.getCreatedAt(),
                order.getUpdatedAt(), items);
    }

    /** Summary view used in list endpoints, without loading the order lines. */
    public static OrderResponse summary(Order order) {
        return new OrderResponse(order.getId(), order.getCustomerEmail(), order.getStatus().name(),
                order.getStatusReason(), order.getTotalAmount(), order.getCreatedAt(),
                order.getUpdatedAt(), List.of());
    }
}

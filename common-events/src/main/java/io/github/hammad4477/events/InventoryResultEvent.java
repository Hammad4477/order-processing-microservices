package io.github.hammad4477.events;

/** Published by inventory-service after it tries to reserve stock for an order. */
public record InventoryResultEvent(Long orderId, boolean reserved, String reason) {

    public static InventoryResultEvent reserved(Long orderId) {
        return new InventoryResultEvent(orderId, true, null);
    }

    public static InventoryResultEvent rejected(Long orderId, String reason) {
        return new InventoryResultEvent(orderId, false, reason);
    }
}

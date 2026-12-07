package io.github.hammad4477.events;

/** A single product line inside an order. */
public record OrderLine(String sku, int quantity) {
}

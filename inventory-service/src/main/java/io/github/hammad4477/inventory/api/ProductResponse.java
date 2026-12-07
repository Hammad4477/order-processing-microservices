package io.github.hammad4477.inventory.api;

import io.github.hammad4477.inventory.domain.Product;

public record ProductResponse(String sku, String name, int availableQuantity) {

    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getSku(), p.getName(), p.getAvailableQuantity());
    }
}

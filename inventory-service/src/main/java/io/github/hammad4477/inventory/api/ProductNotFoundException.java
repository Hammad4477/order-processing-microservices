package io.github.hammad4477.inventory.api;

public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(String sku) {
        super("Product " + sku + " was not found");
    }
}

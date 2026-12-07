package io.github.hammad4477.order.api;

public class OrderNotFoundException extends RuntimeException {

    public OrderNotFoundException(Long id) {
        super("Order " + id + " was not found");
    }
}

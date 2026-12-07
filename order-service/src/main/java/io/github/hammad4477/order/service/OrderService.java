package io.github.hammad4477.order.service;

import io.github.hammad4477.events.InventoryResultEvent;
import io.github.hammad4477.events.OrderCreatedEvent;
import io.github.hammad4477.events.OrderLine;
import io.github.hammad4477.events.OrderStatusChangedEvent;
import io.github.hammad4477.order.api.CreateOrderRequest;
import io.github.hammad4477.order.api.OrderNotFoundException;
import io.github.hammad4477.order.api.OrderResponse;
import io.github.hammad4477.order.domain.Order;
import io.github.hammad4477.order.domain.OrderItem;
import io.github.hammad4477.order.domain.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orders;
    private final ApplicationEventPublisher events;

    public OrderService(OrderRepository orders, ApplicationEventPublisher events) {
        this.orders = orders;
        this.events = events;
    }

    /**
     * Saves the order as PENDING. The Kafka event is published only after the
     * transaction commits (see {@code OrderEventPublisher}), so other services
     * never hear about an order that was rolled back.
     */
    @Transactional
    public OrderResponse placeOrder(CreateOrderRequest request) {
        Order order = new Order(request.customerEmail());
        request.items().forEach(i -> order.addItem(new OrderItem(i.sku(), i.quantity(), i.unitPrice())));
        Order saved = orders.save(order);

        List<OrderLine> lines = saved.getItems().stream()
                .map(i -> new OrderLine(i.getSku(), i.getQuantity()))
                .toList();
        events.publishEvent(new OrderCreatedEvent(saved.getId(), saved.getCustomerEmail(), lines,
                saved.getTotalAmount(), saved.getCreatedAt()));

        log.info("Order {} placed for {} (total {})", saved.getId(), saved.getCustomerEmail(), saved.getTotalAmount());
        return OrderResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long id) {
        return orders.findWithItemsById(id)
                .map(OrderResponse::from)
                .orElseThrow(() -> new OrderNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> listOrders(String customerEmail, Pageable pageable) {
        return orders.findByCustomerEmail(customerEmail, pageable).map(OrderResponse::summary);
    }

    /** Applies the inventory decision. Safe to call twice for the same order. */
    @Transactional
    public void applyInventoryResult(InventoryResultEvent result) {
        Order order = orders.findById(result.orderId()).orElse(null);
        if (order == null) {
            log.warn("Inventory result for unknown order {}, ignoring", result.orderId());
            return;
        }
        if (!order.decide(result.reserved(), result.reason())) {
            log.info("Order {} already {}, ignoring duplicate result", order.getId(), order.getStatus());
            return;
        }
        events.publishEvent(new OrderStatusChangedEvent(order.getId(), order.getCustomerEmail(),
                order.getStatus().name(), order.getStatusReason(), Instant.now()));
        log.info("Order {} is now {}", order.getId(), order.getStatus());
    }
}

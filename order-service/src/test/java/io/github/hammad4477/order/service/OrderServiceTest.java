package io.github.hammad4477.order.service;

import io.github.hammad4477.events.InventoryResultEvent;
import io.github.hammad4477.events.OrderCreatedEvent;
import io.github.hammad4477.events.OrderStatusChangedEvent;
import io.github.hammad4477.order.api.CreateOrderRequest;
import io.github.hammad4477.order.api.OrderNotFoundException;
import io.github.hammad4477.order.api.OrderResponse;
import io.github.hammad4477.order.domain.Order;
import io.github.hammad4477.order.domain.OrderRepository;
import io.github.hammad4477.order.domain.OrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    OrderRepository orders;

    @Mock
    ApplicationEventPublisher events;

    @InjectMocks
    OrderService service;

    @Test
    void placeOrderSavesPendingOrderAndPublishesEvent() {
        when(orders.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        CreateOrderRequest request = new CreateOrderRequest("sara@example.com",
                List.of(new CreateOrderRequest.Item("KB-101", 3, new BigDecimal("10.00"))));

        OrderResponse response = service.placeOrder(request);

        assertThat(response.status()).isEqualTo("PENDING");
        assertThat(response.totalAmount()).isEqualByComparingTo("30.00");

        ArgumentCaptor<OrderCreatedEvent> captor = ArgumentCaptor.forClass(OrderCreatedEvent.class);
        verify(events).publishEvent(captor.capture());
        assertThat(captor.getValue().lines()).singleElement()
                .satisfies(line -> {
                    assertThat(line.sku()).isEqualTo("KB-101");
                    assertThat(line.quantity()).isEqualTo(3);
                });
    }

    @Test
    void rejectedInventoryResultRejectsOrderAndPublishesStatus() {
        Order order = new Order("sara@example.com");
        when(orders.findById(7L)).thenReturn(Optional.of(order));

        service.applyInventoryResult(InventoryResultEvent.rejected(7L, "Not enough stock"));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
        ArgumentCaptor<OrderStatusChangedEvent> captor = ArgumentCaptor.forClass(OrderStatusChangedEvent.class);
        verify(events).publishEvent(captor.capture());
        assertThat(captor.getValue().status()).isEqualTo("REJECTED");
        assertThat(captor.getValue().reason()).isEqualTo("Not enough stock");
    }

    @Test
    void duplicateInventoryResultIsIgnored() {
        Order order = new Order("sara@example.com");
        order.decide(true, null);
        when(orders.findById(7L)).thenReturn(Optional.of(order));

        service.applyInventoryResult(InventoryResultEvent.rejected(7L, "duplicate"));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        verify(events, never()).publishEvent(any());
    }

    @Test
    void getOrderThrowsWhenMissing() {
        when(orders.findWithItemsById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getOrder(99L)).isInstanceOf(OrderNotFoundException.class);
    }
}

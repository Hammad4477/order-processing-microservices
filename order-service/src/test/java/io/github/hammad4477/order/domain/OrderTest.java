package io.github.hammad4477.order.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class OrderTest {

    @Test
    void totalIsSumOfLineTotals() {
        Order order = new Order("ali@example.com");
        order.addItem(new OrderItem("KB-101", 2, new BigDecimal("49.99")));
        order.addItem(new OrderItem("MS-202", 1, new BigDecimal("19.50")));

        assertThat(order.getTotalAmount()).isEqualByComparingTo("119.48");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void decideOnlyChangesPendingOrders() {
        Order order = new Order("ali@example.com");

        assertThat(order.decide(true, null)).isTrue();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);

        assertThat(order.decide(false, "late duplicate")).isFalse();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(order.getStatusReason()).isNull();
    }
}

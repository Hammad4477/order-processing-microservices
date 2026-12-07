package io.github.hammad4477.notification;

import io.github.hammad4477.events.OrderStatusChangedEvent;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationServiceTest {

    private final NotificationService service = new NotificationService();

    @Test
    void confirmedOrderGetsConfirmationMessage() {
        Notification n = service.notifyCustomer(
                new OrderStatusChangedEvent(1L, "ali@example.com", "CONFIRMED", null, Instant.now()));

        assertThat(n.subject()).isEqualTo("Order #1 confirmed");
        assertThat(n.recipient()).isEqualTo("ali@example.com");
    }

    @Test
    void rejectedOrderMessageIncludesReason() {
        Notification n = service.notifyCustomer(
                new OrderStatusChangedEvent(2L, "ali@example.com", "REJECTED", "Not enough stock", Instant.now()));

        assertThat(n.body()).contains("Not enough stock");
    }

    @Test
    void keepsNewestFirstAndCapsAt100() {
        for (long i = 1; i <= 105; i++) {
            service.notifyCustomer(new OrderStatusChangedEvent(i, "a@b.c", "CONFIRMED", null, Instant.now()));
        }

        assertThat(service.recent()).hasSize(100);
        assertThat(service.recent().getFirst().orderId()).isEqualTo(105L);
    }
}

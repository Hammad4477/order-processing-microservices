package io.github.hammad4477.notification;

import io.github.hammad4477.events.OrderStatusChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Builds the customer message for an order status change. In this demo the
 * message is logged and kept in memory (latest 100) instead of being emailed,
 * so the project runs without an SMTP server.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final int MAX_KEPT = 100;

    private final Deque<Notification> recent = new ConcurrentLinkedDeque<>();

    public Notification notifyCustomer(OrderStatusChangedEvent event) {
        Notification notification = switch (event.status()) {
            case "CONFIRMED" -> new Notification(event.orderId(), event.customerEmail(),
                    "Order #" + event.orderId() + " confirmed",
                    "Good news! Your order is confirmed and will ship soon.", Instant.now());
            case "REJECTED" -> new Notification(event.orderId(), event.customerEmail(),
                    "Order #" + event.orderId() + " could not be completed",
                    "Sorry, we could not complete your order: " + event.reason(), Instant.now());
            default -> new Notification(event.orderId(), event.customerEmail(),
                    "Order #" + event.orderId() + " update",
                    "Your order status is now " + event.status(), Instant.now());
        };
        recent.addFirst(notification);
        while (recent.size() > MAX_KEPT) {
            recent.pollLast();
        }
        log.info("Notified {}: {}", notification.recipient(), notification.subject());
        return notification;
    }

    public List<Notification> recent() {
        return new ArrayList<>(recent);
    }
}

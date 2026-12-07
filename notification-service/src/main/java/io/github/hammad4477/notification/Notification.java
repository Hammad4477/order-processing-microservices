package io.github.hammad4477.notification;

import java.time.Instant;

public record Notification(Long orderId, String recipient, String subject, String body, Instant sentAt) {
}

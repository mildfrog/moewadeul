package com.moewadeul.notification.inbox;

import com.moewadeul.notification.event.NotificationType;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

record NotificationResponse(
        long notificationId,
        NotificationType type,
        String title,
        String body,
        @Nullable String link,
        @Nullable Instant readAt,
        Instant createdAt) {

    static NotificationResponse from(NotificationItem item) {
        return new NotificationResponse(
                item.notificationId(),
                NotificationType.valueOf(item.type()),
                item.title(),
                item.body(),
                item.link(),
                item.readAt(),
                item.createdAt());
    }
}

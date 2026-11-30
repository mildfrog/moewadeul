package com.moewadeul.notification.api.inbox;

import com.moewadeul.notification.application.inbox.NotificationItem;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

record NotificationResponse(
        long notificationId,
        String type,
        String title,
        String body,
        @Nullable String link,
        @Nullable Instant readAt,
        Instant createdAt) {

    static NotificationResponse from(NotificationItem item) {
        return new NotificationResponse(
                item.notificationId(),
                item.type(),
                item.title(),
                item.body(),
                item.link(),
                item.readAt(),
                item.createdAt());
    }
}

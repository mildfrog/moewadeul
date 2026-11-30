package com.moewadeul.notification.inbox;

import java.time.Instant;

public record NotificationItem(
        long notificationId, String type, String title, String body, String link, Instant readAt, Instant createdAt) {}

package com.moewadeul.notification.event.infrastructure;

import java.time.Instant;

public record NotificationMailBacklogRow(long pendingCount, long failedCount, Instant oldestPendingCreatedAt) {}

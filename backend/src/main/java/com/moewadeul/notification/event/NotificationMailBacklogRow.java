package com.moewadeul.notification.event;

import java.time.Instant;

record NotificationMailBacklogRow(long pendingCount, long failedCount, Instant oldestPendingCreatedAt) {}

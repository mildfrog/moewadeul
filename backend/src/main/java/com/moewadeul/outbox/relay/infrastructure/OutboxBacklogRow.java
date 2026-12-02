package com.moewadeul.outbox.relay.infrastructure;

import com.moewadeul.outbox.event.domain.OutboxLane;
import java.time.Instant;

public record OutboxBacklogRow(OutboxLane lane, long pendingCount, long failedCount, Instant oldestPendingCreatedAt) {}

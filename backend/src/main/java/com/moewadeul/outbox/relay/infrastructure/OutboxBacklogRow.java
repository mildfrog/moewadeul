package com.moewadeul.outbox.relay.infrastructure;

import com.moewadeul.common.outbox.OutboxLane;
import java.time.Instant;

public record OutboxBacklogRow(OutboxLane lane, long pendingCount, long failedCount, Instant oldestPendingCreatedAt) {}

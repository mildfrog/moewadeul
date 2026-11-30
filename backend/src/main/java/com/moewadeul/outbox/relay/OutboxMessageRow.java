package com.moewadeul.outbox.relay;

import java.time.Instant;

record OutboxMessageRow(
        long id, String eventType, String aggregateType, long aggregateId, String payload, Instant createdAt) {}

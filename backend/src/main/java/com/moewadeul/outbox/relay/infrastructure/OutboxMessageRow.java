package com.moewadeul.outbox.relay.infrastructure;

import java.time.Instant;

public record OutboxMessageRow(
        long id, String eventType, String aggregateType, long aggregateId, String payload, Instant createdAt) {}

package com.moewadeul.outbox.event.domain;

import com.moewadeul.common.module.ModuleApi;
import java.time.Instant;

@ModuleApi
public record OutboxMessage(
        long eventId, String eventType, String aggregateType, long aggregateId, String payload, Instant occurredAt) {}

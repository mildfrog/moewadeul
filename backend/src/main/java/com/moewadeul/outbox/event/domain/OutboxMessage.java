package com.moewadeul.outbox.event.domain;

import java.time.Instant;
import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public record OutboxMessage(
        long eventId, String eventType, String aggregateType, long aggregateId, String payload, Instant occurredAt) {}

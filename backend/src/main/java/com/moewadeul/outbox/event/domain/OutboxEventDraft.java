package com.moewadeul.outbox.event.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public record OutboxEventDraft(String eventType, String aggregateType, long aggregateId, Object payload) {}

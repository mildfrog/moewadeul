package com.moewadeul.outbox.event.domain;

import com.moewadeul.common.module.ModuleApi;

@ModuleApi
public record OutboxEventDraft(String eventType, String aggregateType, long aggregateId, Object payload) {}

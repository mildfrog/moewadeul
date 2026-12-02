package com.moewadeul.outbox.event.domain;

import com.moewadeul.common.module.ModuleApi;

@ModuleApi
public enum OutboxEventStatus {
    PENDING,
    PUBLISHED,
    FAILED
}

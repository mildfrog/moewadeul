package com.moewadeul.idempotency.execution;

public record IdempotentRequest(long memberId, String key, String operation, Object payload) {}

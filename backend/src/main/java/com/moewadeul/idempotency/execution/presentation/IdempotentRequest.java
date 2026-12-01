package com.moewadeul.idempotency.execution.presentation;

import com.moewadeul.common.module.ModuleApi;

@ModuleApi
public record IdempotentRequest(long memberId, String key, String operation, Object payload) {}

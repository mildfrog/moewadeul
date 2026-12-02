package com.moewadeul.idempotency.execution.application;

import com.moewadeul.common.module.ModuleApi;

@ModuleApi
public record IdempotentCommand(long memberId, String key, String operation, Object payload) {}

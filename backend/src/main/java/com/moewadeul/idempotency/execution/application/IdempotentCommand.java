package com.moewadeul.idempotency.execution.application;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public record IdempotentCommand(long memberId, String key, String operation, Object payload) {}

package com.moewadeul.idempotency.execution.domain;

import java.io.Serializable;

public record IdempotencyRecordId(long memberId, String idempotencyKey) implements Serializable {}

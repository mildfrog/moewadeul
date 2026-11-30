package com.moewadeul.idempotency.execution;

import java.io.Serializable;

public record IdempotencyRecordId(long memberId, String idempotencyKey) implements Serializable {}

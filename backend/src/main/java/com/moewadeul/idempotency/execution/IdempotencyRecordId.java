package com.moewadeul.idempotency.execution;

import java.io.Serializable;

record IdempotencyRecordId(long memberId, String idempotencyKey) implements Serializable {}

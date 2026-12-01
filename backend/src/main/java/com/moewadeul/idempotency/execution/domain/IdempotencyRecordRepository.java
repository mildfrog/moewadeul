package com.moewadeul.idempotency.execution.domain;

import java.time.Instant;
import java.util.Optional;

public interface IdempotencyRecordRepository {

    <S extends IdempotencyRecord> S saveAndFlush(S record);

    <S extends IdempotencyRecord> S save(S record);

    Optional<IdempotencyRecord> findById(IdempotencyRecordId id);

    Optional<IdempotencyRecord> findByIdForUpdate(IdempotencyRecordId id);

    int takeOverClaim(long memberId, String idempotencyKey, Instant claimedAt, Instant now);

    int releaseClaim(long memberId, String idempotencyKey, Instant claimedAt);
}

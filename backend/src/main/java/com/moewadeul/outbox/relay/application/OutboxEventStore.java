package com.moewadeul.outbox.relay.application;

import com.moewadeul.outbox.event.domain.OutboxLane;
import com.moewadeul.outbox.event.domain.OutboxMessage;
import com.moewadeul.outbox.relay.domain.OutboxProperties;
import com.moewadeul.outbox.relay.infrastructure.OutboxEventMapper;
import com.moewadeul.outbox.relay.infrastructure.OutboxMessageRow;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
class OutboxEventStore {

    private final OutboxEventMapper mapper;
    private final OutboxProperties properties;
    private final Clock clock;

    @Transactional
    public Claim claim(Instant now, OutboxLane lane) {
        List<Long> ids = mapper.selectClaimableIds(now, properties.batchSize(), lane);
        Instant leaseUntil = properties.retryPolicy().leaseUntil(now);
        if (ids.isEmpty()) {
            return new Claim(leaseUntil, List.of());
        }
        mapper.lease(ids, leaseUntil, now);
        return new Claim(
                leaseUntil,
                mapper.selectByIds(ids).stream()
                        .map(OutboxEventStore::toDelivery)
                        .toList());
    }

    @Transactional
    public int releaseLease(Instant leaseUntil, List<Long> eventIds) {
        return mapper.releaseLease(eventIds, leaseUntil, clock.instant());
    }

    @Transactional
    public int releaseLeasesOfPreviousRun() {
        return mapper.releaseFirstAttemptLeases(clock.instant());
    }

    @Transactional
    public void markPublished(long eventId, Instant leaseUntil) {
        int updated = mapper.markPublished(eventId, leaseUntil, clock.instant());
        if (updated == 0) {
            log.warn("outbox event was not pending or its lease was lost when marking published eventId={}", eventId);
        }
    }

    @Transactional
    public void markFailedAttempt(long eventId, Instant leaseUntil, String error, boolean transientFailure) {
        int updated = mapper.markFailedAttempt(
                eventId, leaseUntil, error, transientFailure, properties.retryPolicy(), clock.instant());
        if (updated == 0) {
            log.warn("outbox event was not pending or its lease was lost when marking failed eventId={}", eventId);
        }
    }

    private static Delivery toDelivery(OutboxMessageRow row) {
        return new Delivery(
                row.subscriber(),
                new OutboxMessage(
                        row.id(),
                        row.eventType(),
                        row.aggregateType(),
                        row.aggregateId(),
                        row.payload(),
                        row.createdAt()));
    }

    public record Claim(Instant leaseUntil, List<Delivery> deliveries) {}

    /** 행 하나는 사건 하나를 구독 모듈 하나에 전달하는 일이다. */
    public record Delivery(String subscriber, OutboxMessage message) {}
}

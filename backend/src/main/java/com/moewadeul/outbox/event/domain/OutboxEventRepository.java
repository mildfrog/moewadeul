package com.moewadeul.outbox.event.domain;

public interface OutboxEventRepository {

    <S extends OutboxEvent> S save(S event);

    boolean existsByEventTypeAndAggregateTypeAndAggregateIdAndStatus(
            String eventType, String aggregateType, long aggregateId, OutboxEventStatus status);
}

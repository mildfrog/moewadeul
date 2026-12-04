package com.moewadeul.outbox.event.domain;

import org.springframework.data.repository.Repository;

public interface OutboxEventRepository extends Repository<OutboxEvent, Long> {

    <S extends OutboxEvent> S save(S event);

    boolean existsByEventTypeAndAggregateTypeAndAggregateIdAndStatus(
            String eventType, String aggregateType, long aggregateId, OutboxEventStatus status);
}

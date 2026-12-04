package com.moewadeul.outbox.event.application;

import com.moewadeul.outbox.event.domain.OutboxEvent;
import com.moewadeul.outbox.event.domain.OutboxEventDraft;
import com.moewadeul.outbox.event.domain.OutboxEventRepository;
import com.moewadeul.outbox.event.domain.OutboxEventStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.modulith.NamedInterface;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@NamedInterface(name = "api", propagate = false)
@Component
@RequiredArgsConstructor
public class OutboxEventRecorder {

    private final OutboxEventRepository outboxEventRepository;
    private final OutboxSubscriptions subscriptions;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String eventType, String aggregateType, long aggregateId, Object payload) {
        recordDeferred(eventType, aggregateType, aggregateId, payload, Duration.ZERO);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordDeferred(
            String eventType, String aggregateType, long aggregateId, Object payload, Duration delay) {
        Instant now = Instant.now(clock);
        Instant lockedUntil = delay.isZero() ? null : now.plus(delay);
        String payloadJson = toJson(payload);
        for (OutboxSubscriptions.Subscription subscription : subscriptions.of(eventType)) {
            outboxEventRepository.save(OutboxEvent.pendingUntil(
                    eventType,
                    subscription.subscriber(),
                    subscription.lane(),
                    aggregateType,
                    aggregateId,
                    payloadJson,
                    now,
                    lockedUntil));
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordAll(List<OutboxEventDraft> events) {
        events.forEach(event -> record(event.eventType(), event.aggregateType(), event.aggregateId(), event.payload()));
    }

    public boolean hasPending(String eventType, String aggregateType, long aggregateId) {
        return outboxEventRepository.existsByEventTypeAndAggregateTypeAndAggregateIdAndStatus(
                eventType, aggregateType, aggregateId, OutboxEventStatus.PENDING);
    }

    private String toJson(Object payload) {
        if (payload == null) {
            throw new IllegalArgumentException("이벤트 payload가 null입니다.");
        }
        try {
            return jsonMapper.writeValueAsString(payload);
        } catch (JacksonException e) {
            throw new IllegalArgumentException(
                    "이벤트 payload를 JSON으로 바꿀 수 없습니다. payload 타입="
                            + payload.getClass().getName(),
                    e);
        }
    }
}

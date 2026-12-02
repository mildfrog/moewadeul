package com.moewadeul.notification.event.application;

import com.moewadeul.outbox.event.domain.OutboxEventHandler;
import com.moewadeul.outbox.event.domain.OutboxLane;
import com.moewadeul.outbox.event.domain.OutboxMessage;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

// 구독자 이름은 처리기 클래스가 놓인 모듈에서 정해진다. 한 사건을 두 모듈이 구독하는 경우를 시험하려면 outbox 밖 모듈에 처리기가 있어야 한다.
public class OtherModuleOutboxEventHandler implements OutboxEventHandler {

    public static final String SUBSCRIBER = "notification";
    public static final String FAILURE_MESSAGE = "simulated other module failure";

    private final Set<String> eventTypes;
    private final OutboxLane lane;
    private final List<Long> calledEventIds = new CopyOnWriteArrayList<>();
    private final AtomicInteger remainingFailures = new AtomicInteger();

    public OtherModuleOutboxEventHandler(String eventType, OutboxLane lane) {
        this.eventTypes = Set.of(eventType);
        this.lane = lane;
    }

    @Override
    public Set<String> eventTypes() {
        return eventTypes;
    }

    @Override
    public OutboxLane lane() {
        return lane;
    }

    @Override
    public void handle(OutboxMessage message) {
        calledEventIds.add(message.eventId());
        if (remainingFailures.getAndUpdate(remaining -> remaining > 0 ? remaining - 1 : 0) > 0) {
            throw new IllegalStateException(FAILURE_MESSAGE);
        }
    }

    public void failNextCalls(int count) {
        remainingFailures.set(count);
    }

    public List<Long> calledEventIds() {
        return List.copyOf(calledEventIds);
    }
}

package com.moewadeul.outbox.event.application;

import com.moewadeul.common.module.ModuleNames;
import com.moewadeul.outbox.event.domain.OutboxEventHandler;
import com.moewadeul.outbox.event.domain.OutboxLane;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

/** 사건 이름마다 그 사건을 받는 모듈(구독자)과 처리기를 안다. 구독자 이름은 처리기 클래스가 놓인 모듈이다. */
@Component
public class OutboxSubscriptions implements SmartInitializingSingleton {

    // 처리기 → 정리 서비스 → OutboxEventRecorder 로 이어지는 빈이 있어, 생성자에서 처리기를 받으면 빈 순환이 된다.
    private final ObjectProvider<OutboxEventHandler> handlers;
    private volatile Map<String, Map<String, OutboxEventHandler>> handlersBySubscriberByEventType;

    public OutboxSubscriptions(ObjectProvider<OutboxEventHandler> handlers) {
        this.handlers = handlers;
    }

    @Override
    public void afterSingletonsInstantiated() {
        index();
    }

    public List<Subscription> of(String eventType) {
        if (eventType == null || eventType.isBlank()) {
            throw new IllegalArgumentException("이벤트 eventType 값이 비어 있습니다.");
        }
        Map<String, OutboxEventHandler> bySubscriber = index().get(eventType);
        if (bySubscriber == null) {
            throw new IllegalStateException("이벤트를 구독하는 처리기가 없습니다. eventType=" + eventType);
        }
        return bySubscriber.entrySet().stream()
                .map(entry -> new Subscription(entry.getKey(), entry.getValue().lane()))
                .toList();
    }

    public Optional<OutboxEventHandler> handlerOf(String eventType, String subscriber) {
        return Optional.ofNullable(index().getOrDefault(eventType, Map.of()).get(subscriber));
    }

    private Map<String, Map<String, OutboxEventHandler>> index() {
        Map<String, Map<String, OutboxEventHandler>> index = handlersBySubscriberByEventType;
        if (index == null) {
            index = indexByEventTypeAndSubscriber(handlers.orderedStream().toList());
            handlersBySubscriberByEventType = index;
        }
        return index;
    }

    private static Map<String, Map<String, OutboxEventHandler>> indexByEventTypeAndSubscriber(
            List<OutboxEventHandler> handlers) {
        Map<String, SortedMap<String, OutboxEventHandler>> index = new HashMap<>();
        for (OutboxEventHandler handler : handlers) {
            String subscriber = ModuleNames.of(AopUtils.getTargetClass(handler));
            for (String eventType : handler.eventTypes()) {
                OutboxEventHandler previous =
                        index.computeIfAbsent(eventType, key -> new TreeMap<>()).put(subscriber, handler);
                if (previous != null) {
                    throw new IllegalStateException("duplicate outbox event handler for eventType=" + eventType
                            + " subscriber=" + subscriber + ": "
                            + previous.getClass().getName() + ", "
                            + handler.getClass().getName());
                }
            }
        }
        Map<String, Map<String, OutboxEventHandler>> frozen = new HashMap<>();
        index.forEach(
                (eventType, bySubscriber) -> frozen.put(eventType, Collections.unmodifiableSortedMap(bySubscriber)));
        return Map.copyOf(frozen);
    }

    public record Subscription(String subscriber, OutboxLane lane) {}
}

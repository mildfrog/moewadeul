package com.moewadeul.outbox.event.domain;

import com.moewadeul.common.module.ModuleApi;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

@ModuleApi
public enum OutboxLane {
    MAIL,
    DEFAULT;

    public static Set<String> mailEventTypes(Collection<? extends OutboxEventHandler> handlers) {
        return handlers.stream()
                .filter(handler -> handler.lane() == MAIL)
                .flatMap(handler -> handler.eventTypes().stream())
                .collect(Collectors.toUnmodifiableSet());
    }
}

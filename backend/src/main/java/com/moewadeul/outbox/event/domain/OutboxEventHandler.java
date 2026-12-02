package com.moewadeul.outbox.event.domain;

import com.moewadeul.common.module.ModuleApi;
import java.util.Set;

@ModuleApi
public interface OutboxEventHandler {

    Set<String> eventTypes();

    default OutboxLane lane() {
        return OutboxLane.DEFAULT;
    }

    void handle(OutboxMessage message);
}

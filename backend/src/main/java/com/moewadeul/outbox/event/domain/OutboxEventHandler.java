package com.moewadeul.outbox.event.domain;

import java.util.Set;
import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public interface OutboxEventHandler {

    Set<String> eventTypes();

    default OutboxLane lane() {
        return OutboxLane.DEFAULT;
    }

    void handle(OutboxMessage message);
}

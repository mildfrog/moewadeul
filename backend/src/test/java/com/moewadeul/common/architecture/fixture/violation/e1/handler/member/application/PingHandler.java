package com.moewadeul.common.architecture.fixture.violation.e1.handler.member.application;

import com.moewadeul.common.architecture.fixture.violation.e1.handler.common.event.DemoEvents;
import com.moewadeul.common.outbox.OutboxEventHandler;
import com.moewadeul.common.outbox.OutboxMessage;
import java.util.Set;

public class PingHandler implements OutboxEventHandler {

    @Override
    public Set<String> eventTypes() {
        return Set.of(DemoEvents.PING, DemoEvents.OTHER);
    }

    @Override
    public void handle(OutboxMessage message) {}
}

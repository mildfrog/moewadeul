package com.moewadeul.common.architecture.fixture.violation.e3.unreadable.member.application;

import com.moewadeul.common.architecture.fixture.violation.e3.unreadable.common.event.DemoEvents;
import com.moewadeul.common.outbox.OutboxEventHandler;
import com.moewadeul.common.outbox.OutboxMessage;
import java.util.Set;

public class PingHandler implements OutboxEventHandler {

    private final Set<String> types = Set.of(DemoEvents.PING);

    @Override
    public Set<String> eventTypes() {
        return types;
    }

    @Override
    public void handle(OutboxMessage message) {}
}

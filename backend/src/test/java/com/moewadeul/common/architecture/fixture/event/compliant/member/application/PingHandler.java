package com.moewadeul.common.architecture.fixture.event.compliant.member.application;

import com.moewadeul.common.architecture.fixture.event.compliant.common.event.DemoEvents;
import com.moewadeul.outbox.event.domain.OutboxEventHandler;
import com.moewadeul.outbox.event.domain.OutboxMessage;
import java.util.Set;

public class PingHandler implements OutboxEventHandler {

    @Override
    public Set<String> eventTypes() {
        return Set.of(DemoEvents.PING);
    }

    @Override
    public void handle(OutboxMessage message) {}
}

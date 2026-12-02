package com.moewadeul.outbox.relay.application;

import com.moewadeul.outbox.event.domain.OutboxLane;
import com.moewadeul.outbox.relay.domain.OutboxProperties;
import java.time.Duration;

public class OutboxFixture {

    private final OutboxPublisher publisher;
    private final OutboxProperties properties;

    OutboxFixture(OutboxPublisher publisher, OutboxProperties properties) {
        this.publisher = publisher;
        this.properties = properties;
    }

    public int publishPending(OutboxLane lane) {
        return publisher.publishPending(lane);
    }

    public Duration retryDelay() {
        return properties.retryDelay();
    }

    public Duration retryMaxDelay() {
        return properties.retryMaxDelay();
    }
}

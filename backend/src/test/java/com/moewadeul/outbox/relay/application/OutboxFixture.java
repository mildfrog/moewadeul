package com.moewadeul.outbox.relay.application;

import com.moewadeul.outbox.event.application.OutboxSubscriptions;
import com.moewadeul.outbox.event.domain.OutboxEventHandler;
import com.moewadeul.outbox.event.domain.OutboxLane;
import com.moewadeul.outbox.relay.domain.OutboxProperties;
import java.time.Duration;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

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

    public static OutboxSubscriptions subscriptionsOf(OutboxEventHandler... handlers) {
        StaticListableBeanFactory beanFactory = new StaticListableBeanFactory();
        for (int index = 0; index < handlers.length; index++) {
            beanFactory.addBean("handler" + index, handlers[index]);
        }
        return new OutboxSubscriptions(beanFactory.getBeanProvider(OutboxEventHandler.class));
    }
}

package com.moewadeul.common.architecture.fixture.violation.e2.producer.basecamp.application;

import com.moewadeul.common.architecture.fixture.violation.e2.producer.common.event.DemoEvents;

public class PingRecorder {

    public String eventType() {
        return DemoEvents.PING;
    }
}

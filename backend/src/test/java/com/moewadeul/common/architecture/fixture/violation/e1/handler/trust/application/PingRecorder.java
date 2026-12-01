package com.moewadeul.common.architecture.fixture.violation.e1.handler.trust.application;

import com.moewadeul.common.architecture.fixture.violation.e1.handler.common.event.DemoEvents;

public class PingRecorder {

    public String eventType() {
        return DemoEvents.PING;
    }
}

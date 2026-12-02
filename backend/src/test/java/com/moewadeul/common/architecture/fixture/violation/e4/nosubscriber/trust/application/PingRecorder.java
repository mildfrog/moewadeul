package com.moewadeul.common.architecture.fixture.violation.e4.nosubscriber.trust.application;

import com.moewadeul.common.architecture.fixture.violation.e4.nosubscriber.common.event.DemoEvents;

public class PingRecorder {

    public String eventType() {
        return DemoEvents.PING;
    }
}

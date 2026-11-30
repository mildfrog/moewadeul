package com.moewadeul.common.architecture.fixture.violation.e3.unreadable.trust.application;

import com.moewadeul.common.architecture.fixture.violation.e3.unreadable.common.event.DemoEvents;

public class PingRecorder {

    public String eventType() {
        return DemoEvents.PING;
    }
}

package com.moewadeul.common.architecture.fixture.event.compliant.trust.application;

import com.moewadeul.common.architecture.fixture.event.compliant.common.event.DemoEvents;

public class PingRecorder {

    public String eventType() {
        return DemoEvents.PING;
    }
}

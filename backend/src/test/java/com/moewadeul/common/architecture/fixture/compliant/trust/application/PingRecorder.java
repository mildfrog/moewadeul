package com.moewadeul.common.architecture.fixture.compliant.trust.application;

import com.moewadeul.common.architecture.fixture.compliant.common.event.DemoEvents;

public class PingRecorder {

    public String eventType() {
        return DemoEvents.PING;
    }
}

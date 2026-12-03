package com.moewadeul.outbox.event.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public enum OutboxLane {
    MAIL,
    DEFAULT
}

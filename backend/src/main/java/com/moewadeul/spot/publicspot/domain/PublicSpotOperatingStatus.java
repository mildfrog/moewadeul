package com.moewadeul.spot.publicspot.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public enum PublicSpotOperatingStatus {
    OPERATING,
    TEMPORARILY_CLOSED,
    PERMANENTLY_CLOSED
}

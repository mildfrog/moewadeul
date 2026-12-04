package com.moewadeul.spot.bakji.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public enum BakjiSignalLevel {
    NONE,
    WEAK,
    GOOD
}

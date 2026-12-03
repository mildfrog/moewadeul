package com.moewadeul.spot.place.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public enum SpotType {
    CAMPSITE,
    FOREST,
    BAKJI
}

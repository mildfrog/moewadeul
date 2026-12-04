package com.moewadeul.spot.publicspot.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public enum PublicSpotSetting {
    MOUNTAIN,
    FOREST,
    VALLEY,
    BEACH,
    ISLAND,
    RIVER,
    LAKE,
    CITY
}

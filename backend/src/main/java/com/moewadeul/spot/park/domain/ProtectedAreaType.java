package com.moewadeul.spot.park.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public enum ProtectedAreaType {
    NATIONAL_PARK,
    PROVINCIAL_PARK,
    COUNTY_PARK,
    OTHER
}

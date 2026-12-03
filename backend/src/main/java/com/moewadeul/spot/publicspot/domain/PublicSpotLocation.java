package com.moewadeul.spot.publicspot.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public record PublicSpotLocation(String externalId, String name, double latitude, double longitude) {}

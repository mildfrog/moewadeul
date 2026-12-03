package com.moewadeul.spot.publicspot.application;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public record PublicSpotUpsertResult(int inserted, int updated, int unchanged, int skipped) {}

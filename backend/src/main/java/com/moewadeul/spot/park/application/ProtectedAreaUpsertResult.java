package com.moewadeul.spot.park.application;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public record ProtectedAreaUpsertResult(int inserted, int updated) {}

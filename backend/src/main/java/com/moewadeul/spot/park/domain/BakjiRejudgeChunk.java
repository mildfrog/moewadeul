package com.moewadeul.spot.park.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public record BakjiRejudgeChunk(BakjiRejudgeCounts counts, Long lastId) {}

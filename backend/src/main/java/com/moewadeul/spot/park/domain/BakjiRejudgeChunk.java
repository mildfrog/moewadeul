package com.moewadeul.spot.park.domain;

import com.moewadeul.common.module.ModuleApi;

@ModuleApi
public record BakjiRejudgeChunk(BakjiRejudgeCounts counts, Long lastId) {}

package com.moewadeul.spot.publicspot.application;

import com.moewadeul.common.module.ModuleApi;

@ModuleApi
public record PublicSpotUpsertResult(int inserted, int updated, int unchanged, int skipped) {}

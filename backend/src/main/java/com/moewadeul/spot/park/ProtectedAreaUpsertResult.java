package com.moewadeul.spot.park;

import com.moewadeul.common.module.ModuleApi;

@ModuleApi
public record ProtectedAreaUpsertResult(int inserted, int updated) {}

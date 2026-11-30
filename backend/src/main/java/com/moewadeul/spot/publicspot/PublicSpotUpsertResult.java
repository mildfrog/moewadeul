package com.moewadeul.spot.publicspot;

public record PublicSpotUpsertResult(int inserted, int updated, int unchanged, int skipped) {}

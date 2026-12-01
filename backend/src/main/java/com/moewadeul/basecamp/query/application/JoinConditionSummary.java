package com.moewadeul.basecamp.query.application;

import org.jspecify.annotations.Nullable;

public record JoinConditionSummary(
        @Nullable Integer minTrustLevel,
        @Nullable Integer ageGroupMin,
        @Nullable Integer ageGroupMax,
        boolean sameGenderOnly) {}

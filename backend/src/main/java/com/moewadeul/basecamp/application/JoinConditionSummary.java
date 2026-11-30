package com.moewadeul.basecamp.application;

import org.jspecify.annotations.Nullable;

public record JoinConditionSummary(
        @Nullable Integer minTrustLevel,
        @Nullable Integer ageGroupMin,
        @Nullable Integer ageGroupMax,
        boolean sameGenderOnly) {}

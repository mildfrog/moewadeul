package com.moewadeul.spot.detail.domain;

public record SpotJoinCondition(
        Integer minTrustLevel, Integer ageGroupMin, Integer ageGroupMax, boolean sameGenderOnly) {}

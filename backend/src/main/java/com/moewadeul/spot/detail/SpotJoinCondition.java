package com.moewadeul.spot.detail;

public record SpotJoinCondition(
        Integer minTrustLevel, Integer ageGroupMin, Integer ageGroupMax, boolean sameGenderOnly) {}

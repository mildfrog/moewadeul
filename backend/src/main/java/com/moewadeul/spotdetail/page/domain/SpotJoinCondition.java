package com.moewadeul.spotdetail.page.domain;

public record SpotJoinCondition(
        Integer minTrustLevel, Integer ageGroupMin, Integer ageGroupMax, boolean sameGenderOnly) {}

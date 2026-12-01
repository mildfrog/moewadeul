package com.moewadeul.spot.detail.domain;

import java.time.LocalDate;

public record SpotRecruitingBasecamp(
        long basecampId,
        String title,
        LocalDate startDate,
        LocalDate endDate,
        int capacity,
        int headcount,
        SpotJoinCondition joinCondition) {}

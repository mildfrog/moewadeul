package com.moewadeul.basecamp.query.application;

import com.moewadeul.basecamp.lifecycle.domain.BasecampStatus;
import com.moewadeul.basecamp.query.domain.BasecampSpotType;
import com.moewadeul.basecamp.query.domain.JoinEligibility;
import java.time.LocalDate;

public record BasecampSearchItem(
        long basecampId,
        String title,
        SpotSummary spot,
        LocalDate startDate,
        LocalDate endDate,
        int capacity,
        int headcount,
        BasecampStatus status,
        JoinConditionSummary joinCondition,
        JoinEligibility eligibility) {

    public record SpotSummary(long spotId, String name, BasecampSpotType type, double lat, double lng) {}
}

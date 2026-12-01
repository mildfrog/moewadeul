package com.moewadeul.basecamp.query.application;

import com.moewadeul.basecamp.lifecycle.domain.BasecampRelation;
import com.moewadeul.basecamp.lifecycle.domain.BasecampStatus;
import com.moewadeul.basecamp.query.domain.BasecampSpotType;
import java.time.LocalDate;

public record MyBasecampItem(
        long basecampId,
        String title,
        SpotSummary spot,
        LocalDate startDate,
        LocalDate endDate,
        int capacity,
        int headcount,
        BasecampStatus status,
        BasecampRelation myRelation) {

    public record SpotSummary(long spotId, String name, BasecampSpotType type) {}
}

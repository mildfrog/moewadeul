package com.moewadeul.basecamp.query.infrastructure;

import com.moewadeul.basecamp.lifecycle.domain.BasecampRelation;
import com.moewadeul.basecamp.lifecycle.domain.BasecampStatus;
import com.moewadeul.basecamp.query.domain.BasecampSpotType;
import java.time.LocalDate;

public record MyBasecampRow(
        long basecampId,
        String title,
        long spotId,
        String spotName,
        BasecampSpotType spotType,
        LocalDate startDate,
        LocalDate endDate,
        int capacity,
        int headcount,
        BasecampStatus status,
        BasecampRelation myRelation) {}

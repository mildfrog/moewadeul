package com.moewadeul.basecamp.query;

import com.moewadeul.basecamp.lifecycle.BasecampRelation;
import com.moewadeul.basecamp.lifecycle.BasecampStatus;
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

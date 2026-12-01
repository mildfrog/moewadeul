package com.moewadeul.basecamp.query.infrastructure;

import com.moewadeul.basecamp.lifecycle.domain.BasecampStatus;
import com.moewadeul.basecamp.query.domain.BasecampSpotType;
import com.moewadeul.common.profile.Gender;
import java.time.LocalDate;

public record BasecampSearchRow(
        long basecampId,
        String title,
        long spotId,
        String spotName,
        BasecampSpotType spotType,
        double spotLat,
        double spotLng,
        LocalDate startDate,
        LocalDate endDate,
        int capacity,
        int headcount,
        BasecampStatus status,
        Integer minTrustLevel,
        Integer ageGroupMin,
        Integer ageGroupMax,
        boolean sameGenderOnly,
        Gender requiredGender) {}

package com.moewadeul.spot.detail;

import java.time.LocalDate;

record SpotRecruitingBasecampRow(
        long basecampId,
        String title,
        LocalDate startDate,
        LocalDate endDate,
        int capacity,
        int headcount,
        Integer minTrustLevel,
        Integer ageGroupMin,
        Integer ageGroupMax,
        boolean sameGenderOnly) {}

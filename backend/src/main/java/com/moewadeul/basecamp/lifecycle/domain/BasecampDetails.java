package com.moewadeul.basecamp.lifecycle.domain;

import java.time.LocalDate;

public record BasecampDetails(
        String title,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        Capacity capacity,
        JoinCondition joinCondition) {}

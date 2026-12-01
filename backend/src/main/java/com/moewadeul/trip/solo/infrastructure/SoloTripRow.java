package com.moewadeul.trip.solo.infrastructure;

import java.time.LocalDate;

public record SoloTripRow(
        long soloTripId, long spotId, String spotName, String spotType, LocalDate startDate, LocalDate endDate) {}

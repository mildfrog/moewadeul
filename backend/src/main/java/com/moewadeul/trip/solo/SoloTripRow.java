package com.moewadeul.trip.solo;

import java.time.LocalDate;

record SoloTripRow(
        long soloTripId, long spotId, String spotName, String spotType, LocalDate startDate, LocalDate endDate) {}

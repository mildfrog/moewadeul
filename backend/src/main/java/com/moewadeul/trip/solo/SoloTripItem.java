package com.moewadeul.trip.solo;

import java.time.LocalDate;

public record SoloTripItem(
        long soloTripId, long spotId, String spotName, String spotType, LocalDate startDate, LocalDate endDate) {

    static SoloTripItem from(SoloTripRow row) {
        return new SoloTripItem(
                row.soloTripId(), row.spotId(), row.spotName(), row.spotType(), row.startDate(), row.endDate());
    }
}

package com.moewadeul.trip.solo.presentation;

import com.moewadeul.trip.solo.application.SoloTripItem;
import java.time.LocalDate;

record SoloTripItemResponse(long soloTripId, Spot spot, LocalDate startDate, LocalDate endDate) {

    public record Spot(long spotId, String name, String type) {}

    static SoloTripItemResponse from(SoloTripItem item) {
        return new SoloTripItemResponse(
                item.soloTripId(),
                new Spot(item.spotId(), item.spotName(), item.spotType()),
                item.startDate(),
                item.endDate());
    }
}

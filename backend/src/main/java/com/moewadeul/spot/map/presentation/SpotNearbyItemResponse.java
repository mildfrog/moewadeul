package com.moewadeul.spot.map.presentation;

import com.moewadeul.spot.map.application.SpotNearbyItem;
import com.moewadeul.spot.place.domain.SpotType;

record SpotNearbyItemResponse(
        long spotId,
        SpotType type,
        String name,
        double lat,
        double lng,
        boolean parkWarning,
        boolean closedNow,
        double distanceKm) {

    static SpotNearbyItemResponse from(SpotNearbyItem item) {
        return new SpotNearbyItemResponse(
                item.spotId(),
                item.type(),
                item.name(),
                item.lat(),
                item.lng(),
                item.parkWarning(),
                item.closedNow(),
                item.distanceKm());
    }
}

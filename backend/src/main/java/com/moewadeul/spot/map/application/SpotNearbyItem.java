package com.moewadeul.spot.map.application;

import com.moewadeul.spot.place.domain.SpotType;

public record SpotNearbyItem(
        long spotId,
        SpotType type,
        String name,
        double lat,
        double lng,
        boolean parkWarning,
        boolean closedNow,
        double distanceKm) {}

package com.moewadeul.spot.map;

import com.moewadeul.spot.place.SpotType;
import com.moewadeul.spot.publicspot.PublicSpotOperatingStatus;
import java.time.LocalDate;

public record SpotNearbyRow(
        long spotId,
        SpotType type,
        String name,
        double lat,
        double lng,
        boolean parkWarning,
        PublicSpotOperatingStatus operatingStatus,
        LocalDate closedFrom,
        LocalDate closedUntil,
        double distanceMeters) {}

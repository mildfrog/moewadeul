package com.moewadeul.spot.map.domain;

import com.moewadeul.spot.place.domain.SpotType;

public record SpotMarker(
        long spotId, SpotType type, String name, double lat, double lng, boolean parkWarning, boolean closedNow) {}

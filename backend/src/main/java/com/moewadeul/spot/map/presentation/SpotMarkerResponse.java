package com.moewadeul.spot.map.presentation;

import com.moewadeul.spot.map.domain.SpotMarker;
import com.moewadeul.spot.place.domain.SpotType;

record SpotMarkerResponse(
        long spotId, SpotType type, String name, double lat, double lng, boolean parkWarning, boolean closedNow) {

    static SpotMarkerResponse from(SpotMarker marker) {
        return new SpotMarkerResponse(
                marker.spotId(),
                marker.type(),
                marker.name(),
                marker.lat(),
                marker.lng(),
                marker.parkWarning(),
                marker.closedNow());
    }
}

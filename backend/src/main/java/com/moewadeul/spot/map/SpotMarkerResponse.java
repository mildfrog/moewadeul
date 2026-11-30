package com.moewadeul.spot.map;

import com.moewadeul.spot.place.SpotType;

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

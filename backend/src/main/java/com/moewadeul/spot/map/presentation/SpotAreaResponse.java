package com.moewadeul.spot.map.presentation;

import com.moewadeul.spot.map.application.SpotAreaResult;
import java.util.List;

record SpotAreaResponse(List<SpotMarkerResponse> markers, List<SpotClusterResponse> clusters) {

    static SpotAreaResponse from(SpotAreaResult result) {
        List<SpotMarkerResponse> markers =
                result.markers().stream().map(SpotMarkerResponse::from).toList();
        List<SpotClusterResponse> clusters =
                result.clusters().stream().map(SpotClusterResponse::from).toList();
        return new SpotAreaResponse(markers, clusters);
    }
}

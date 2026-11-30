package com.moewadeul.spot.map;

import java.util.List;

record SpotAreaResult(List<SpotMarker> markers, List<SpotCluster> clusters) {

    public SpotAreaResult {
        markers = List.copyOf(markers);
        clusters = List.copyOf(clusters);
    }
}

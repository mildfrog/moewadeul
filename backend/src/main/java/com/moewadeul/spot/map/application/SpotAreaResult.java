package com.moewadeul.spot.map.application;

import com.moewadeul.spot.map.domain.SpotCluster;
import com.moewadeul.spot.map.domain.SpotMarker;
import java.util.List;

public record SpotAreaResult(List<SpotMarker> markers, List<SpotCluster> clusters) {

    public SpotAreaResult {
        markers = List.copyOf(markers);
        clusters = List.copyOf(clusters);
    }
}

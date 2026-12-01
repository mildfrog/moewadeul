package com.moewadeul.spot.map.presentation;

import com.moewadeul.spot.map.domain.SpotCluster;

record SpotClusterResponse(double lat, double lng, long count) {

    static SpotClusterResponse from(SpotCluster cluster) {
        return new SpotClusterResponse(cluster.lat(), cluster.lng(), cluster.count());
    }
}

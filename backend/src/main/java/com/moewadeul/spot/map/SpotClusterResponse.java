package com.moewadeul.spot.map;

record SpotClusterResponse(double lat, double lng, long count) {

    static SpotClusterResponse from(SpotCluster cluster) {
        return new SpotClusterResponse(cluster.lat(), cluster.lng(), cluster.count());
    }
}

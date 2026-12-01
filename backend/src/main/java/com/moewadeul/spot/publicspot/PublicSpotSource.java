package com.moewadeul.spot.publicspot;

import com.moewadeul.common.module.ModuleApi;
import com.moewadeul.spot.place.SpotType;

@ModuleApi
public enum PublicSpotSource {
    GOCAMPING(SpotType.CAMPSITE),
    FOREST(SpotType.FOREST),
    FOREST_STANDARD(SpotType.FOREST);

    private final SpotType spotType;

    PublicSpotSource(SpotType spotType) {
        this.spotType = spotType;
    }

    SpotType spotType() {
        return spotType;
    }
}

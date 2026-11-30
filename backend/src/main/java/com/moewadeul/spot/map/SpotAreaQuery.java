package com.moewadeul.spot.map;

import com.moewadeul.spot.place.SpotType;
import com.moewadeul.spot.publicspot.PublicSpotSetting;
import java.util.Set;

public record SpotAreaQuery(
        double swLat,
        double swLng,
        double neLat,
        double neLng,
        Set<SpotType> types,
        Set<PublicSpotSetting> settings,
        boolean hasWater,
        boolean hasToilet,
        boolean excludeWarning,
        boolean hideClosed) {

    public SpotAreaQuery {
        types = Set.copyOf(types);
        settings = Set.copyOf(settings);
    }
}

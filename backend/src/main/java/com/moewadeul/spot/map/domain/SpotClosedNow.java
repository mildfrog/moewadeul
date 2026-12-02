package com.moewadeul.spot.map.domain;

import com.moewadeul.common.module.ModuleApi;
import com.moewadeul.spot.place.domain.SpotType;
import com.moewadeul.spot.publicspot.domain.PublicSpotOperatingStatus;
import java.time.LocalDate;

@ModuleApi
public final class SpotClosedNow {

    private SpotClosedNow() {}

    public static boolean isClosedOn(
            SpotType type,
            PublicSpotOperatingStatus operatingStatus,
            LocalDate closedFrom,
            LocalDate closedUntil,
            LocalDate today) {
        if (type == SpotType.BAKJI) {
            return false;
        }
        SpotClosure closure = new SpotClosure(operatingStatus, closedFrom, closedUntil);
        return closure.isClosedOn(today);
    }
}

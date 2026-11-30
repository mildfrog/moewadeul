package com.moewadeul.spot.map;

import com.moewadeul.spot.place.SpotType;
import com.moewadeul.spot.publicspot.PublicSpotOperatingStatus;
import java.time.LocalDate;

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

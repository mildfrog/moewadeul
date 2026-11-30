package com.moewadeul.spot.detail;

import com.moewadeul.spot.bakji.BakjiSignalLevel;
import com.moewadeul.spot.park.ProtectedAreaSource;
import com.moewadeul.spot.place.SpotType;
import com.moewadeul.spot.publicspot.PublicSpotOperatingStatus;
import com.moewadeul.spot.publicspot.PublicSpotSource;
import java.time.Instant;
import java.time.LocalDate;

public record SpotDetailRow(
        long spotId,
        SpotType type,
        String name,
        double lat,
        double lng,
        String address,
        boolean parkWarning,
        String areaName,
        ProtectedAreaSource areaSource,
        LocalDate areaSourceDate,
        String description,
        Boolean hasWater,
        Boolean hasToilet,
        BakjiSignalLevel signalLevel,
        long confirmationCount,
        Long reporterId,
        String reporterNickname,
        PublicSpotSource source,
        String category,
        String facilities,
        String phone,
        String homepage,
        LocalDate sourceDate,
        PublicSpotOperatingStatus operatingStatus,
        LocalDate closedFrom,
        LocalDate closedUntil,
        Instant checkedAt) {}

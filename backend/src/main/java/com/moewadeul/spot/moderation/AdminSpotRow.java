package com.moewadeul.spot.moderation;

import com.moewadeul.spot.place.SpotStatus;
import com.moewadeul.spot.place.SpotType;
import java.time.Instant;

record AdminSpotRow(
        long spotId,
        SpotType type,
        String name,
        SpotStatus status,
        double lat,
        double lng,
        boolean parkWarning,
        Long reporterId,
        String reporterNickname,
        long reportCount,
        Instant statusChangedAt) {}

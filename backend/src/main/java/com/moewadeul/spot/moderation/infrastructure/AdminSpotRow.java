package com.moewadeul.spot.moderation.infrastructure;

import com.moewadeul.spot.place.domain.SpotStatus;
import com.moewadeul.spot.place.domain.SpotType;
import java.time.Instant;

public record AdminSpotRow(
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

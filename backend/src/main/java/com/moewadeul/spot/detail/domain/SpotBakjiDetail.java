package com.moewadeul.spot.detail.domain;

import com.moewadeul.spot.bakji.domain.BakjiSignalLevel;

public record SpotBakjiDetail(
        String description,
        boolean hasWater,
        boolean hasToilet,
        BakjiSignalLevel signalLevel,
        long confirmationCount,
        long reporterId,
        String reporterNickname,
        String notice) {}

package com.moewadeul.spot.detail;

import com.moewadeul.spot.bakji.BakjiSignalLevel;

public record SpotBakjiDetail(
        String description,
        boolean hasWater,
        boolean hasToilet,
        BakjiSignalLevel signalLevel,
        long confirmationCount,
        long reporterId,
        String reporterNickname,
        String notice) {}

package com.moewadeul.spot.moderation.application;

import com.moewadeul.common.moderation.ModerationResult;

public class SpotModerationFixture {

    private final SpotModerationService spotModerationService;

    SpotModerationFixture(SpotModerationService spotModerationService) {
        this.spotModerationService = spotModerationService;
    }

    public ModerationResult hide(long spotId, long adminId) {
        return spotModerationService.hide(spotId, adminId);
    }
}

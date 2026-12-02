package com.moewadeul.spot.moderation.presentation;

import com.moewadeul.common.moderation.ModerationResult;

record SpotStatusResponse(long spotId, String status) {

    static SpotStatusResponse from(ModerationResult result) {
        return new SpotStatusResponse(result.targetId(), result.status());
    }
}

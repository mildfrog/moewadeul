package com.moewadeul.trust.companion;

import java.time.Instant;

public record CompanionReviewPendingRow(
        long basecampId, String basecampTitle, Instant completedAt, long targetId, String targetNickname) {}

package com.moewadeul.trust.companion;

import java.time.Instant;

record CompanionReviewReceivedRow(
        long reviewId,
        long basecampId,
        String basecampTitle,
        Instant completedAt,
        long reviewerId,
        String reviewerNickname,
        boolean rejoinWanted,
        String tags,
        String comment,
        Instant createdAt,
        boolean reverseWritten) {}

package com.moewadeul.trust.companion;

import java.time.Instant;

record CompanionReviewWriteContextRow(
        boolean basecampCompleted,
        Instant completedAt,
        boolean reviewerActive,
        boolean revieweeActive,
        boolean alreadyWritten) {}

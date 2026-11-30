package com.moewadeul.basecamp.membership;

import com.moewadeul.basecamp.lifecycle.BasecampApplicationStatus;
import java.time.Instant;

record BasecampApplicationRow(
        long applicationId, long applicantId, BasecampApplicationStatus status, String message, Instant appliedAt) {}

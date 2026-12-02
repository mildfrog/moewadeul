package com.moewadeul.basecamp.membership.infrastructure;

import com.moewadeul.basecamp.lifecycle.domain.BasecampApplicationStatus;
import java.time.Instant;

public record BasecampApplicationRow(
        long applicationId, long applicantId, BasecampApplicationStatus status, String message, Instant appliedAt) {}

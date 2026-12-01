package com.moewadeul.program.catalog.infrastructure;

import com.moewadeul.program.enrollment.domain.ProgramApplicationStatus;
import com.moewadeul.program.enrollment.domain.ProgramCancelReason;
import java.time.Instant;

public record ProgramApplicantRow(
        long applicationId,
        long memberId,
        String nickname,
        ProgramApplicationStatus status,
        Instant paymentDueAt,
        Instant confirmedAt,
        Instant canceledAt,
        ProgramCancelReason cancelReason,
        Instant reviewRequestedAt,
        Instant createdAt) {}

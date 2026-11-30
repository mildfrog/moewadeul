package com.moewadeul.program.catalog;

import com.moewadeul.program.enrollment.ProgramApplicationStatus;
import com.moewadeul.program.enrollment.ProgramCancelReason;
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

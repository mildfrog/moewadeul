package com.moewadeul.program.catalog.infrastructure;

import com.moewadeul.program.catalog.domain.ProgramStatus;
import com.moewadeul.program.enrollment.domain.ProgramApplicationStatus;
import com.moewadeul.program.enrollment.domain.ProgramCancelReason;
import java.time.Instant;

public record MyProgramApplicationRow(
        long applicationId,
        ProgramApplicationStatus status,
        Instant paymentDueAt,
        Instant confirmedAt,
        Instant canceledAt,
        ProgramCancelReason cancelReason,
        Instant createdAt,
        long programId,
        String title,
        String locationText,
        Instant startAt,
        Instant endAt,
        int fee,
        ProgramStatus programStatus,
        Instant applyOpenAt,
        Instant applyCloseAt) {}

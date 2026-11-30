package com.moewadeul.program.catalog;

import com.moewadeul.program.enrollment.ProgramApplicationStatus;
import com.moewadeul.program.enrollment.ProgramCancelReason;
import java.time.Instant;

public record MyProgramApplicationItem(
        long applicationId,
        ProgramApplicationStatus status,
        Instant paymentDueAt,
        Instant confirmedAt,
        Instant canceledAt,
        ProgramCancelReason cancelReason,
        Instant createdAt,
        Program program) {

    public record Program(
            long programId,
            String title,
            String locationText,
            Instant startAt,
            Instant endAt,
            int fee,
            ProgramPhase status) {}
}

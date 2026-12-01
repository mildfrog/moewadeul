package com.moewadeul.program.catalog.presentation;

import com.moewadeul.program.catalog.application.MyProgramApplicationItem;
import com.moewadeul.program.catalog.domain.ProgramPhase;
import com.moewadeul.program.enrollment.domain.ProgramApplicationStatus;
import com.moewadeul.program.enrollment.domain.ProgramCancelReason;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

record MyProgramApplicationResponse(
        long applicationId,
        ProgramApplicationStatus status,
        @Nullable Instant paymentDueAt,
        @Nullable Instant confirmedAt,
        @Nullable Instant canceledAt,
        @Nullable ProgramCancelReason cancelReason,
        Instant createdAt,
        ProgramResponse program) {

    static MyProgramApplicationResponse from(MyProgramApplicationItem item) {
        MyProgramApplicationItem.Program program = item.program();
        return new MyProgramApplicationResponse(
                item.applicationId(),
                item.status(),
                item.paymentDueAt(),
                item.confirmedAt(),
                item.canceledAt(),
                item.cancelReason(),
                item.createdAt(),
                new ProgramResponse(
                        program.programId(),
                        program.title(),
                        program.locationText(),
                        program.startAt(),
                        program.endAt(),
                        program.fee(),
                        program.status()));
    }

    public record ProgramResponse(
            long programId,
            String title,
            String locationText,
            Instant startAt,
            Instant endAt,
            int fee,
            ProgramPhase status) {}
}

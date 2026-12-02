package com.moewadeul.program.enrollment.presentation;

import com.moewadeul.program.enrollment.application.ProgramApplyResult;
import com.moewadeul.program.enrollment.domain.ProgramApplicationStatus;
import java.time.Instant;

record ProgramApplyResponse(long applicationId, ProgramApplicationStatus status, Instant paymentDueAt, int amount) {

    public static ProgramApplyResponse from(ProgramApplyResult result) {
        return new ProgramApplyResponse(
                result.applicationId(), result.status(), result.paymentDueAt(), result.amount());
    }
}

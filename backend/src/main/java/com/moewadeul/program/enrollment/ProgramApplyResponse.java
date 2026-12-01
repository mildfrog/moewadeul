package com.moewadeul.program.enrollment;

import java.time.Instant;

record ProgramApplyResponse(long applicationId, ProgramApplicationStatus status, Instant paymentDueAt, int amount) {

    static ProgramApplyResponse from(ProgramApplyResult result) {
        return new ProgramApplyResponse(
                result.applicationId(), result.status(), result.paymentDueAt(), result.amount());
    }
}

package com.moewadeul.program.enrollment;

import java.time.Instant;

record ProgramPayResponse(long applicationId, ProgramApplicationStatus status, Instant paidAt) {

    static ProgramPayResponse from(ProgramPayResult result) {
        return new ProgramPayResponse(result.applicationId(), result.status(), result.paidAt());
    }
}

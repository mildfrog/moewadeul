package com.moewadeul.program.enrollment.presentation;

import com.moewadeul.program.enrollment.application.ProgramPayResult;
import com.moewadeul.program.enrollment.domain.ProgramApplicationStatus;
import java.time.Instant;

record ProgramPayResponse(long applicationId, ProgramApplicationStatus status, Instant paidAt) {

    static ProgramPayResponse from(ProgramPayResult result) {
        return new ProgramPayResponse(result.applicationId(), result.status(), result.paidAt());
    }
}

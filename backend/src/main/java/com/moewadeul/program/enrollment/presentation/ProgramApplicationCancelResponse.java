package com.moewadeul.program.enrollment.presentation;

import com.moewadeul.program.enrollment.application.ProgramApplicationCancelResult;
import com.moewadeul.program.enrollment.domain.ProgramApplicationStatus;

record ProgramApplicationCancelResponse(ProgramApplicationStatus status, boolean refunded) {

    static ProgramApplicationCancelResponse from(ProgramApplicationCancelResult result) {
        return new ProgramApplicationCancelResponse(result.status(), result.refunded());
    }
}

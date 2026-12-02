package com.moewadeul.program.management.presentation;

import com.moewadeul.program.management.application.ProgramCancelResult;

record AdminProgramCancelResponse(long programId, String status, int canceledApplicationCount) {

    static AdminProgramCancelResponse from(ProgramCancelResult result) {
        return new AdminProgramCancelResponse(result.programId(), result.status(), result.canceledApplicationCount());
    }
}

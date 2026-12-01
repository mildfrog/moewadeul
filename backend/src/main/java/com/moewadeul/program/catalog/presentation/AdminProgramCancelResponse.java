package com.moewadeul.program.catalog.presentation;

import com.moewadeul.program.catalog.application.ProgramCancelResult;

record AdminProgramCancelResponse(long programId, String status, int canceledApplicationCount) {

    static AdminProgramCancelResponse from(ProgramCancelResult result) {
        return new AdminProgramCancelResponse(result.programId(), result.status(), result.canceledApplicationCount());
    }
}

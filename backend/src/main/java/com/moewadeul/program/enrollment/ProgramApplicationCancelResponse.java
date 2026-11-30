package com.moewadeul.program.enrollment;

record ProgramApplicationCancelResponse(ProgramApplicationStatus status, boolean refunded) {

    static ProgramApplicationCancelResponse from(ProgramApplicationCancelResult result) {
        return new ProgramApplicationCancelResponse(result.status(), result.refunded());
    }
}

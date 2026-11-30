package com.moewadeul.program.enrollment;

import java.time.Instant;

public record ProgramApplyResult(
        long applicationId, ProgramApplicationStatus status, Instant paymentDueAt, int amount) {}

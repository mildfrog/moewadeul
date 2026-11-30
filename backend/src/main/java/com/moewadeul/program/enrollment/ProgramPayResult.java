package com.moewadeul.program.enrollment;

import java.time.Instant;

public record ProgramPayResult(long applicationId, ProgramApplicationStatus status, Instant paidAt) {}

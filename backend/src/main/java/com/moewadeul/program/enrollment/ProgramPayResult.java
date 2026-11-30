package com.moewadeul.program.enrollment;

import java.time.Instant;

record ProgramPayResult(long applicationId, ProgramApplicationStatus status, Instant paidAt) {}

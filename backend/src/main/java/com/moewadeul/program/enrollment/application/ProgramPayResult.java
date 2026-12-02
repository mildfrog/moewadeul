package com.moewadeul.program.enrollment.application;

import com.moewadeul.program.enrollment.domain.ProgramApplicationStatus;
import java.time.Instant;

public record ProgramPayResult(long applicationId, ProgramApplicationStatus status, Instant paidAt) {}

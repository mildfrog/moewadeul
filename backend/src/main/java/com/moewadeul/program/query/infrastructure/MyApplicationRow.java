package com.moewadeul.program.query.infrastructure;

import com.moewadeul.program.enrollment.domain.ProgramApplicationStatus;
import java.time.Instant;

public record MyApplicationRow(long applicationId, ProgramApplicationStatus status, Instant paymentDueAt) {}

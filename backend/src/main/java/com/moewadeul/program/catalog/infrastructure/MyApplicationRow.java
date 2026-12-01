package com.moewadeul.program.catalog.infrastructure;

import com.moewadeul.program.enrollment.domain.ProgramApplicationStatus;
import java.time.Instant;

public record MyApplicationRow(long applicationId, ProgramApplicationStatus status, Instant paymentDueAt) {}

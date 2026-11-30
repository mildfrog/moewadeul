package com.moewadeul.program.catalog;

import com.moewadeul.program.enrollment.ProgramApplicationStatus;
import java.time.Instant;

record MyApplicationRow(long applicationId, ProgramApplicationStatus status, Instant paymentDueAt) {}

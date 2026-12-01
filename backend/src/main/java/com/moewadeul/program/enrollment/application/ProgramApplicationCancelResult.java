package com.moewadeul.program.enrollment.application;

import com.moewadeul.program.enrollment.domain.ProgramApplicationStatus;

public record ProgramApplicationCancelResult(ProgramApplicationStatus status, boolean refunded) {}

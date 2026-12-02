package com.moewadeul.program.query.application;

import com.moewadeul.program.enrollment.domain.ProgramApplicationStatus;

public record MyProgramApplicationQuery(ProgramApplicationStatus status, int page, int size) {}

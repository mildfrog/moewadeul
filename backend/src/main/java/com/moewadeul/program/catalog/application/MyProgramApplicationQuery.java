package com.moewadeul.program.catalog.application;

import com.moewadeul.program.enrollment.domain.ProgramApplicationStatus;

public record MyProgramApplicationQuery(ProgramApplicationStatus status, int page, int size) {}

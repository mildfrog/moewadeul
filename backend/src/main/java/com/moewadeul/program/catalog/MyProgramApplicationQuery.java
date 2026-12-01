package com.moewadeul.program.catalog;

import com.moewadeul.program.enrollment.ProgramApplicationStatus;

record MyProgramApplicationQuery(ProgramApplicationStatus status, int page, int size) {}

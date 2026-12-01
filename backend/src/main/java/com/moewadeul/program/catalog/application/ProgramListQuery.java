package com.moewadeul.program.catalog.application;

import com.moewadeul.program.catalog.domain.ProgramPhase;

public record ProgramListQuery(ProgramPhase phase, int page, int size) {}

package com.moewadeul.program.catalog.application;

public record ProgramCancelResult(long programId, String status, int canceledApplicationCount) {}

package com.moewadeul.program.catalog;

public record ProgramCancelResult(long programId, String status, int canceledApplicationCount) {}

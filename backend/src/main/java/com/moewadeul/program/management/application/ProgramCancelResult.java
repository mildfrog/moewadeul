package com.moewadeul.program.management.application;

public record ProgramCancelResult(long programId, String status, int canceledApplicationCount) {}

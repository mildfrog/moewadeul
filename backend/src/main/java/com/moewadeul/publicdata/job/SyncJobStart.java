package com.moewadeul.publicdata.job;

import java.util.Optional;

public record SyncJobStart(long runId, Optional<ResumePoint> resumePoint) {}

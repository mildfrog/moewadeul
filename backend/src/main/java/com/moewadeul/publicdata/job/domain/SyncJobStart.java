package com.moewadeul.publicdata.job.domain;

import java.util.Optional;

public record SyncJobStart(long runId, Optional<ResumePoint> resumePoint) {}

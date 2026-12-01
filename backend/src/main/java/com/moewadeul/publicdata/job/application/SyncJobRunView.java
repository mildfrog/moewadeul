package com.moewadeul.publicdata.job.application;

import com.moewadeul.publicdata.job.domain.SyncJobStatus;
import com.moewadeul.publicdata.job.domain.SyncJobType;
import java.time.Instant;

public record SyncJobRunView(
        long jobRunId,
        SyncJobType jobType,
        SyncJobStatus status,
        int processedCount,
        int skippedCount,
        String errorMessage,
        Instant startedAt,
        Instant finishedAt) {}

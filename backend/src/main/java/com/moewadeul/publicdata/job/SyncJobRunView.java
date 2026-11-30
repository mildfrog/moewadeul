package com.moewadeul.publicdata.job;

import java.time.Instant;

record SyncJobRunView(
        long jobRunId,
        SyncJobType jobType,
        SyncJobStatus status,
        int processedCount,
        int skippedCount,
        String errorMessage,
        Instant startedAt,
        Instant finishedAt) {}

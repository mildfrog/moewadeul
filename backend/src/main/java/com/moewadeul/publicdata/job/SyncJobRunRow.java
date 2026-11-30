package com.moewadeul.publicdata.job;

import java.time.Instant;

record SyncJobRunRow(
        long id,
        SyncJobType jobType,
        SyncJobStatus status,
        int processedCount,
        int skippedCount,
        String errorMessage,
        Instant startedAt,
        Instant finishedAt) {}

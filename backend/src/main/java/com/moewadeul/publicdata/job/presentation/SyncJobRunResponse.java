package com.moewadeul.publicdata.job.presentation;

import com.moewadeul.publicdata.job.application.SyncJobRunView;
import com.moewadeul.publicdata.job.domain.SyncJobStatus;
import com.moewadeul.publicdata.job.domain.SyncJobType;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

record SyncJobRunResponse(
        long jobRunId,
        SyncJobType jobType,
        SyncJobStatus status,
        int processedCount,
        int skippedCount,
        @Nullable String errorMessage,
        Instant startedAt,
        @Nullable Instant finishedAt) {

    static SyncJobRunResponse from(SyncJobRunView view) {
        return new SyncJobRunResponse(
                view.jobRunId(),
                view.jobType(),
                view.status(),
                view.processedCount(),
                view.skippedCount(),
                view.errorMessage(),
                view.startedAt(),
                view.finishedAt());
    }
}

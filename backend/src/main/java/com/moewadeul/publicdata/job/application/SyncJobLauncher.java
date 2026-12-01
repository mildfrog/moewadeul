package com.moewadeul.publicdata.job.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.publicdata.job.domain.PublicDataErrorCode;
import com.moewadeul.publicdata.job.domain.SyncJob;
import com.moewadeul.publicdata.job.domain.SyncJobStart;
import com.moewadeul.publicdata.job.domain.SyncJobType;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class SyncJobLauncher {

    private final SyncJobRunService syncJobRunService;
    private final Map<SyncJobType, SyncJob<?>> jobs = new EnumMap<>(SyncJobType.class);
    private final ThreadPoolTaskExecutor syncJobExecutor;

    SyncJobLauncher(
            SyncJobRunService syncJobRunService,
            List<SyncJob<?>> jobs,
            @Qualifier(SyncJobExecutorConfig.SYNC_JOB_EXECUTOR) ThreadPoolTaskExecutor syncJobExecutor) {
        this.syncJobRunService = syncJobRunService;
        this.syncJobExecutor = syncJobExecutor;
        for (SyncJob<?> job : jobs) {
            if (this.jobs.putIfAbsent(job.type(), job) != null) {
                throw new IllegalStateException("같은 종류의 동기화 작업이 둘 이상 등록되었습니다. jobType=" + job.type());
            }
        }
        for (SyncJobType jobType : SyncJobType.values()) {
            if (!this.jobs.containsKey(jobType)) {
                throw new IllegalStateException("동기화 작업이 등록되지 않았습니다. jobType=" + jobType);
            }
        }
    }

    public long launch(SyncJobType jobType, long adminId) {
        SyncJob<?> job = jobs.get(jobType);
        SyncJobStart start = syncJobRunService
                .begin(jobType, job.staleAfter(), adminId)
                .orElseThrow(() -> new BusinessException(PublicDataErrorCode.SYNC_JOB_ALREADY_RUNNING));
        submit(jobType, start, job);
        log.info("sync job launched jobType={} runId={}", jobType, start.runId());
        return start.runId();
    }

    private void submit(SyncJobType jobType, SyncJobStart start, SyncJob<?> job) {
        try {
            syncJobExecutor.execute(() -> runJob(jobType, start, job));
        } catch (TaskRejectedException e) {
            log.warn("sync job rejected jobType={} runId={}", jobType, start.runId());
            syncJobRunService.reject(start.runId());
            throw e;
        }
    }

    private static void runJob(SyncJobType jobType, SyncJobStart start, SyncJob<?> job) {
        try {
            job.run(start);
        } catch (RuntimeException e) {
            log.error("sync job failed jobType={} runId={}", jobType, start.runId(), e);
        }
    }
}

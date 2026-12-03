package com.moewadeul.publicdata.job.application;

import com.moewadeul.admin.audit.application.AdminAuditRecorder;
import com.moewadeul.admin.audit.domain.AdminAuditAction;
import com.moewadeul.admin.audit.domain.AdminAuditTargetType;
import com.moewadeul.common.error.UniqueViolations;
import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.publicdata.job.domain.ResumePoint;
import com.moewadeul.publicdata.job.domain.SyncJobRun;
import com.moewadeul.publicdata.job.domain.SyncJobRunRepository;
import com.moewadeul.publicdata.job.domain.SyncJobStart;
import com.moewadeul.publicdata.job.domain.SyncJobStatus;
import com.moewadeul.publicdata.job.domain.SyncJobType;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class SyncJobRunService {

    static final String STALE_RUN_MESSAGE = "실행 기록이 오래 갱신되지 않아, 다음 실행이 작업 도중 서버가 꺼진 것으로 보고 실패로 처리했습니다.";
    static final String PREVIOUS_PROCESS_MESSAGE = "앱이 다시 시작할 때, 이전 프로세스가 끝내지 못하고 멈춘 실행으로 보고 실패로 처리했습니다.";

    private static final String RUNNING_UNIQUE_CONSTRAINT = "uk_sync_job_run_running";
    // 같은 종류를 동시에 시작하면 InnoDB가 같은 키를 넣으려는 트랜잭션 하나를 교착 상태 오류로 중단시키기도 해서 다시 시도한다.
    private static final int MAX_START_ATTEMPTS = 3;

    private final SyncJobRunRepository syncJobRunRepository;
    private final AdminAuditRecorder adminAuditRecorder;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public Optional<SyncJobStart> begin(SyncJobType jobType, Duration staleAfter) {
        return begin(jobType, staleAfter, null);
    }

    public Optional<SyncJobStart> begin(SyncJobType jobType, Duration staleAfter, Long adminId) {
        OutsideTransaction.require("잠금 충돌로 다시 시도하려면 시도마다 새 트랜잭션이어야 한다.");
        for (int attempt = 1; ; attempt++) {
            try {
                // 유니크 제약 위반이 트랜잭션 안에서 나면 Spring이 롤백 전용으로 표시해서, 안에서 잡아도 커밋할 때 다시 예외가 난다.
                // 그래서 예외를 트랜잭션 밖인 여기서 받는다.
                return transaction.execute(status -> start(jobType, staleAfter, adminId));
            } catch (DataIntegrityViolationException e) {
                if (!UniqueViolations.violates(e, RUNNING_UNIQUE_CONSTRAINT)) {
                    throw e;
                }
                log.info("sync job already running jobType={} reason=concurrent start", jobType);
                return Optional.empty();
            } catch (PessimisticLockingFailureException e) {
                if (attempt >= MAX_START_ATTEMPTS) {
                    throw e;
                }
                log.warn("sync job start lost a lock conflict, retrying jobType={} attempt={}", jobType, attempt);
            }
        }
    }

    private Optional<SyncJobStart> start(SyncJobType jobType, Duration staleAfter, Long adminId) {
        Instant now = clock.instant();
        Optional<SyncJobRun> latest = syncJobRunRepository.findFirstByJobTypeOrderByIdDesc(jobType);
        if (latest.isPresent() && latest.get().isRunning()) {
            SyncJobRun running = latest.get();
            if (!running.isStale(now, staleAfter)) {
                log.info("sync job already running jobType={} runId={}", jobType, running.getId());
                return Optional.empty();
            }
            failStaleRun(running, now);
        }
        Optional<ResumePoint> resumePoint = latest.flatMap(SyncJobRun::resumePoint);
        String startCursor = resumePoint.map(ResumePoint::cursor).orElse(null);
        SyncJobRun started = syncJobRunRepository.save(SyncJobRun.start(jobType, startCursor, now));
        if (adminId != null) {
            adminAuditRecorder.record(
                    adminId,
                    AdminAuditAction.SYNC_JOB_RUN,
                    AdminAuditTargetType.SYNC_JOB_RUN,
                    started.getId(),
                    Map.of("jobType", jobType.name()));
        }
        return Optional.of(new SyncJobStart(started.getId(), resumePoint));
    }

    // DB는 종류마다 RUNNING 기록을 하나만 받는다. 그런데 Hibernate는 새 기록의 INSERT를 바로 보내고 기존 기록의 UPDATE는 커밋할 때 보낸다.
    // 그러면 오래된 기록이 아직 RUNNING인 채로 새 RUNNING 기록이 들어가 제약 위반이 난다. 그래서 오래된 기록을 실패로 바꾼 뒤 바로 DB에 쓴다.
    private void failStaleRun(SyncJobRun running, Instant now) {
        running.fail(STALE_RUN_MESSAGE, now);
        syncJobRunRepository.flush();
        log.warn("stale sync job marked failed jobType={} runId={}", running.getJobType(), running.getId());
    }

    @Transactional
    public void recordProgress(long runId, String cursor, int processedDelta, int skippedDelta) {
        getRun(runId).recordProgress(cursor, processedDelta, skippedDelta, clock.instant());
    }

    @Transactional
    public void complete(long runId) {
        getRun(runId).complete(clock.instant());
    }

    @Transactional
    public void fail(long runId, String message) {
        getRun(runId).fail(message, clock.instant());
    }

    @Transactional
    public void reject(long runId) {
        getRun(runId).reject(clock.instant());
    }

    @Transactional
    public int failRunsLeftByPreviousProcess() {
        Instant now = clock.instant();
        List<SyncJobRun> running = syncJobRunRepository.findByStatus(SyncJobStatus.RUNNING);
        running.forEach(run -> {
            run.fail(PREVIOUS_PROCESS_MESSAGE, now);
            log.warn(
                    "sync job left running by previous process marked failed jobType={} runId={}",
                    run.getJobType(),
                    run.getId());
        });
        return running.size();
    }

    @Transactional(readOnly = true)
    public boolean hasCompletedSinceStartOf(SyncJobType jobType, long runId) {
        Instant startedAt = getRun(runId).getStartedAt();
        return syncJobRunRepository.existsByJobTypeAndStatusAndFinishedAtAfter(
                jobType, SyncJobStatus.COMPLETED, startedAt);
    }

    private SyncJobRun getRun(long runId) {
        return syncJobRunRepository
                .findById(runId)
                .orElseThrow(() -> new IllegalStateException("실행 기록이 없습니다. runId=" + runId));
    }
}

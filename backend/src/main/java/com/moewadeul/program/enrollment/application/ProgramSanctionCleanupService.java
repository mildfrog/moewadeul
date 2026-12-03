package com.moewadeul.program.enrollment.application;

import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.outbox.event.application.OutboxEventRecorder;
import com.moewadeul.program.enrollment.application.ProgramApplicationLocker.LockedApplication;
import com.moewadeul.program.enrollment.domain.ProgramApplication;
import com.moewadeul.program.enrollment.domain.ProgramApplicationRepository;
import com.moewadeul.program.enrollment.domain.ProgramApplicationStatus;
import com.moewadeul.program.enrollment.domain.ProgramCancelReason;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
class ProgramSanctionCleanupService {

    private final ProgramApplicationRepository applicationRepository;
    private final ProgramApplicationLocker applicationLocker;
    private final ProgramSeatReleaseRecorder seatReleaseRecorder;
    private final OutboxEventRecorder outboxEventRecorder;
    private final TransactionTemplate transaction;
    private final TransactionTemplate readCommitted;
    private final Clock clock;

    ProgramSanctionCleanupService(
            ProgramApplicationRepository applicationRepository,
            ProgramApplicationLocker applicationLocker,
            ProgramSeatReleaseRecorder seatReleaseRecorder,
            OutboxEventRecorder outboxEventRecorder,
            TransactionTemplate transaction,
            PlatformTransactionManager transactionManager,
            Clock clock) {
        this.applicationRepository = applicationRepository;
        this.applicationLocker = applicationLocker;
        this.seatReleaseRecorder = seatReleaseRecorder;
        this.outboxEventRecorder = outboxEventRecorder;
        this.transaction = transaction;
        this.readCommitted = new TransactionTemplate(transactionManager);
        this.readCommitted.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        this.clock = clock;
    }

    public void cleanUp(long memberId, ProgramCancelReason reason) {
        OutsideTransaction.require("신청마다 따로 커밋해야 한 건의 실패가 나머지 정리를 되돌리지 않는다.");
        List<Long> applicationIds = applicationRepository.findPendingPaymentIdsByMember(memberId);
        List<Long> failedApplicationIds = new ArrayList<>();
        int canceledCount = 0;
        for (long applicationId : applicationIds) {
            try {
                if (cancelPending(applicationId, memberId, reason)) {
                    canceledCount++;
                }
            } catch (RuntimeException e) {
                log.error(
                        "program cleanup failed reason={} memberId={} applicationId={}",
                        reason,
                        memberId,
                        applicationId,
                        e);
                failedApplicationIds.add(applicationId);
            }
        }
        int reviewRequestedCount = 0;
        boolean reviewFailed = false;
        try {
            reviewRequestedCount = transaction.execute(
                    status -> applicationRepository.requestReviewForConfirmed(memberId, clock.instant()));
        } catch (RuntimeException e) {
            log.error("program review request failed reason={} memberId={}", reason, memberId, e);
            reviewFailed = true;
        }
        log.info(
                "program cleanup reason={} memberId={} targets={} canceled={} reviewRequested={} failed={}",
                reason,
                memberId,
                applicationIds.size(),
                canceledCount,
                reviewRequestedCount,
                failedApplicationIds.size());
        if (!failedApplicationIds.isEmpty() || reviewFailed) {
            throw new IllegalStateException("행사 신청 정리에 실패한 항목이 있습니다. reason=" + reason + " applicationIds="
                    + failedApplicationIds + " reviewFailed=" + reviewFailed);
        }
    }

    boolean cancelPending(long applicationId, long memberId, ProgramCancelReason reason) {
        return readCommitted.execute(status -> cancelPendingLocked(applicationId, memberId, reason));
    }

    private boolean cancelPendingLocked(long applicationId, long memberId, ProgramCancelReason reason) {
        LockedApplication locked = applicationLocker.lock(applicationId).orElse(null);
        if (locked == null || locked.application().getStatus() != ProgramApplicationStatus.PENDING_PAYMENT) {
            return false;
        }
        ProgramApplication application = locked.application();
        Instant now = clock.instant();
        application.cancelByMemberRemoval(reason, now);
        outboxEventRecorder.recordAll(application.pullEvents());
        seatReleaseRecorder.record(locked.program(), now);
        log.info(
                "program application canceled reason={} applicationId={} memberId={}", reason, applicationId, memberId);
        return true;
    }
}

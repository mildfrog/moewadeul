package com.moewadeul.program.enrollment.application;

import com.moewadeul.common.event.ProgramEvents;
import com.moewadeul.common.transaction.ReadCommittedTransaction;
import com.moewadeul.outbox.event.application.OutboxEventRecorder;
import com.moewadeul.program.catalog.domain.Program;
import com.moewadeul.program.enrollment.domain.ProgramApplicationRepository;
import com.moewadeul.program.enrollment.domain.ProgramVacancyAlertRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProgramSeatReleaseRecorder {

    // 운영 Gmail 계정의 하루 발송 한도(500통)를 만료가 몰린 한 번의 실행이 다 쓰지 않도록, 같은 회원에게는 이 간격 안에 다시 알리지 않는다.
    static final Duration RENOTIFY_INTERVAL = Duration.ofMinutes(30);

    private final ProgramVacancyAlertRepository vacancyAlertRepository;
    private final ProgramApplicationRepository applicationRepository;
    private final OutboxEventRecorder outboxEventRecorder;
    private final SoldOutPrograms soldOutPrograms;

    public void record(Program program, Instant now) {
        ReadCommittedTransaction.require("REPEATABLE READ에서는 알림 대상 잠금 읽기가 갭 락을 잡아 다른 행사의 알림 신청까지 기다리게 한다.");
        releaseSoldOutMarkAfterCommit(program.getId());
        if (!program.takesVacancyAlertsAt(now)) {
            return;
        }
        long programId = program.getId();
        Instant notifiedBefore = now.minus(RENOTIFY_INTERVAL);
        if (applicationRepository.countSeatHolders(programId, now) >= program.getCapacity()) {
            return;
        }
        // 호출자가 행사 행을 배타 잠금으로 쥐고 있어서, INSERT 전에 행사 행 공유 잠금을 잡는 알림 신청은 이 반환이 커밋될 때까지 기다린다.
        List<Long> targets = vacancyAlertRepository.lockAlertTargets(programId, notifiedBefore);
        if (targets.isEmpty()) {
            return;
        }
        vacancyAlertRepository.markNotified(programId, targets, now);
        outboxEventRecorder.record(
                ProgramEvents.SEAT_RELEASED,
                ProgramEvents.PROGRAM_AGGREGATE_TYPE,
                programId,
                new ProgramEvents.SeatReleasedPayload(programId, targets));
        log.info("program seat released programId={} targetCount={}", programId, targets.size());
    }

    private void releaseSoldOutMarkAfterCommit(long programId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                soldOutPrograms.release(programId);
            }
        });
    }
}

package com.moewadeul.basecamp.lifecycle.application;

import com.moewadeul.basecamp.lifecycle.domain.Basecamp;
import com.moewadeul.basecamp.lifecycle.domain.BasecampRepository;
import com.moewadeul.basecamp.lifecycle.domain.MemberRemoval;
import com.moewadeul.basecamp.lifecycle.domain.RemovalCause;
import com.moewadeul.basecamp.lifecycle.infrastructure.BasecampSanctionCleanupMapper;
import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.outbox.event.application.OutboxEventRecorder;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
class BasecampSanctionCleanupService {

    private final BasecampSanctionCleanupMapper cleanupMapper;
    private final BasecampRepository basecampRepository;
    private final OutboxEventRecorder outboxEventRecorder;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public void cleanUp(long memberId, RemovalCause cause) {
        OutsideTransaction.require("베이스캠프마다 따로 커밋해야 한 곳의 실패가 나머지 정리를 되돌리지 않는다.");
        List<Long> basecampIds = cleanupMapper.selectInProgressBasecampIds(memberId);
        List<Long> failedBasecampIds = new ArrayList<>();
        for (long basecampId : basecampIds) {
            try {
                transaction.execute(status -> removeMember(basecampId, memberId, cause));
            } catch (RuntimeException e) {
                log.error("basecamp cleanup failed cause={} memberId={} basecampId={}", cause, memberId, basecampId, e);
                failedBasecampIds.add(basecampId);
            }
        }
        log.info(
                "basecamp cleanup cause={} memberId={} targets={} failed={}",
                cause,
                memberId,
                basecampIds.size(),
                failedBasecampIds.size());
        if (!failedBasecampIds.isEmpty()) {
            throw new IllegalStateException(
                    "베이스캠프 정리에 실패한 베이스캠프가 있습니다. cause=" + cause + " basecampIds=" + failedBasecampIds);
        }
    }

    private MemberRemoval removeMember(long basecampId, long memberId, RemovalCause cause) {
        // 베이스캠프 행을 쓰기 잠금으로 읽는 조회가 이 트랜잭션의 첫 조회여야 한다. MySQL의 반복 가능한 읽기에서는
        // 잠그지 않는 조회가 먼저 일어나면 그 시점에 읽기 스냅숏이 정해져서, 잠금을 얻은 뒤에도 먼저 끝난 다른 트랜잭션의
        // 커밋이 보이지 않는다. 그러면 이미 빠진 멤버를 다시 처리하거나 남은 멤버를 잘못 알린다.
        Basecamp basecamp = basecampRepository.findByIdForUpdate(basecampId).orElse(null);
        if (basecamp == null) {
            return MemberRemoval.NOTHING;
        }
        MemberRemoval removal = basecamp.removeMember(memberId, cause, clock.instant());
        outboxEventRecorder.recordAll(basecamp.pullEvents());
        return removal;
    }
}

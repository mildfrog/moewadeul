package com.moewadeul.basecamp.lifecycle.application;

import com.moewadeul.basecamp.lifecycle.domain.RemovalCause;
import com.moewadeul.basecamp.lifecycle.infrastructure.BasecampSanctionCleanupMapper;
import com.moewadeul.common.transaction.OutsideTransaction;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
class BasecampSanctionCleanupService {

    private final BasecampSanctionCleanupMapper cleanupMapper;
    private final BasecampSanctionCleanupApplier applier;

    public void cleanUp(long memberId, RemovalCause cause) {
        OutsideTransaction.require("베이스캠프마다 따로 커밋해야 한 곳의 실패가 나머지 정리를 되돌리지 않는다.");
        List<Long> basecampIds = cleanupMapper.selectInProgressBasecampIds(memberId);
        List<Long> failedBasecampIds = new ArrayList<>();
        for (long basecampId : basecampIds) {
            try {
                applier.cleanUp(basecampId, memberId, cause);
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
}

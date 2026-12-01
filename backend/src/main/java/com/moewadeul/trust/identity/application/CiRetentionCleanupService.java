package com.moewadeul.trust.identity.application;

import com.moewadeul.common.batch.BatchDeletion;
import com.moewadeul.trust.identity.infrastructure.CiRetentionCleanupMapper;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
class CiRetentionCleanupService {

    static final int BATCH_SIZE = 1000;

    private final CiRetentionCleanupMapper cleanupMapper;
    private final Clock clock;

    public int deleteRetentionExpired() {
        Instant now = Instant.now(clock);
        int deletedTotal =
                BatchDeletion.untilDrained(BATCH_SIZE, size -> cleanupMapper.deleteRetentionExpired(now, size));
        log.info("identity verification deleted count={}", deletedTotal);
        return deletedTotal;
    }
}

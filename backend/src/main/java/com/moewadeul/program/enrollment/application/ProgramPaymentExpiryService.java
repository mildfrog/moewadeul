package com.moewadeul.program.enrollment.application;

import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.program.catalog.domain.Program;
import com.moewadeul.program.enrollment.domain.ExpiryTarget;
import com.moewadeul.program.enrollment.infrastructure.ProgramPaymentExpiryMapper;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
public class ProgramPaymentExpiryService {

    static final int BATCH_SIZE = 500;

    private final ProgramPaymentExpiryMapper expiryMapper;
    private final ProgramPaymentExpiryWriter expiryWriter;
    private final ProgramSeatReleaseRecorder seatReleaseRecorder;
    private final TransactionTemplate readCommitted;
    private final Clock clock;

    ProgramPaymentExpiryService(
            ProgramPaymentExpiryMapper expiryMapper,
            ProgramPaymentExpiryWriter expiryWriter,
            ProgramSeatReleaseRecorder seatReleaseRecorder,
            PlatformTransactionManager transactionManager,
            Clock clock) {
        this.expiryMapper = expiryMapper;
        this.expiryWriter = expiryWriter;
        this.seatReleaseRecorder = seatReleaseRecorder;
        this.readCommitted = new TransactionTemplate(transactionManager);
        this.readCommitted.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        this.clock = clock;
    }

    public Result run() {
        OutsideTransaction.require("신청마다 따로 커밋해야 한 건의 실패가 나머지 만료를 되돌리지 않는다.");
        Instant now = clock.instant();
        int expired = 0;
        int failed = 0;
        long afterId = 0;
        while (true) {
            List<ExpiryTarget> targets = expiryMapper.selectDueTargets(now, afterId, BATCH_SIZE);
            for (ExpiryTarget target : targets) {
                switch (expireOne(target, now)) {
                    case EXPIRED -> expired++;
                    case FAILED -> failed++;
                    case UNCHANGED -> {}
                }
            }
            if (targets.size() < BATCH_SIZE) {
                break;
            }
            afterId = targets.get(targets.size() - 1).applicationId();
        }
        log.info("program payment expiry completed expired={} failed={}", expired, failed);
        return new Result(expired, failed);
    }

    private ItemResult expireOne(ExpiryTarget target, Instant now) {
        try {
            return expire(target, now) ? ItemResult.EXPIRED : ItemResult.UNCHANGED;
        } catch (RuntimeException e) {
            log.error("program payment expiry failed applicationId={}", target.applicationId(), e);
            return ItemResult.FAILED;
        }
    }

    boolean expire(ExpiryTarget target, Instant now) {
        return readCommitted.execute(status -> {
            Optional<Program> expired = expiryWriter.expire(target, now);
            expired.ifPresent(program -> seatReleaseRecorder.record(program, now));
            return expired.isPresent();
        });
    }

    private enum ItemResult {
        EXPIRED,
        UNCHANGED,
        FAILED
    }

    public record Result(int expired, int failed) {}
}

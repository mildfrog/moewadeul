package com.moewadeul.trust.report.application;

import com.moewadeul.common.batch.BatchDeletion;
import com.moewadeul.reportretention.cleanup.domain.ReportContentCleanup;
import com.moewadeul.trust.report.infrastructure.ReportContentCleanupMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.Period;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
class ReportContentCleanupService {

    static final Period RETENTION = ReportContentCleanup.RETENTION;

    static final int BATCH_SIZE = 1000;

    private final ReportContentCleanupMapper cleanupMapper;
    private final Clock clock;

    public Result clearExpiredContent() {
        Instant cutoff =
                Instant.now(clock).atZone(ZoneOffset.UTC).minus(RETENTION).toInstant();
        int reports = BatchDeletion.untilDrainedByIds(
                BATCH_SIZE,
                size -> cleanupMapper.selectHandledReportIds(cutoff, size),
                ids -> cleanupMapper.clearHandledReportContent(ids, cutoff));
        int sanctions = BatchDeletion.untilDrainedByIds(
                BATCH_SIZE,
                size -> cleanupMapper.selectFinishedSanctionIds(cutoff, size),
                ids -> cleanupMapper.clearFinishedSanctionReason(ids, cutoff));
        log.info("report content cleared reportCount={} sanctionCount={}", reports, sanctions);
        return new Result(reports, sanctions);
    }

    public record Result(int reports, int sanctions) {}
}

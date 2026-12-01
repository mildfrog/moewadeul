package com.moewadeul.content.report.application;

import com.moewadeul.content.report.infrastructure.MemoryReportContentCleanupMapper;
import com.moewadeul.reportretention.cleanup.domain.ReportContentCleanup;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
class MemoryReportContentCleanupService extends ReportContentCleanup {

    private final MemoryReportContentCleanupMapper cleanupMapper;

    MemoryReportContentCleanupService(MemoryReportContentCleanupMapper cleanupMapper, Clock clock) {
        super("memory", clock);
        this.cleanupMapper = cleanupMapper;
    }

    @Override
    protected List<Long> selectIdsProcessedBefore(Instant cutoff, int limit) {
        return cleanupMapper.selectIdsProcessedBefore(cutoff, limit);
    }

    @Override
    protected int clearContent(List<Long> ids, Instant cutoff) {
        return cleanupMapper.clearContentByIds(ids, cutoff);
    }
}

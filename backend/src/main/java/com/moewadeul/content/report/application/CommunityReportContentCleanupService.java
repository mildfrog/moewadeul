package com.moewadeul.content.report.application;

import com.moewadeul.content.report.infrastructure.CommunityReportContentCleanupMapper;
import com.moewadeul.reportretention.cleanup.domain.ReportContentCleanup;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
class CommunityReportContentCleanupService extends ReportContentCleanup {

    private final CommunityReportContentCleanupMapper cleanupMapper;

    CommunityReportContentCleanupService(CommunityReportContentCleanupMapper cleanupMapper, Clock clock) {
        super("community", clock);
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

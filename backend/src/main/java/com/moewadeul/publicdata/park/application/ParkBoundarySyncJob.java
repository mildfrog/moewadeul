package com.moewadeul.publicdata.park.application;

import com.moewadeul.publicdata.job.domain.SyncJob;
import com.moewadeul.publicdata.job.domain.SyncJobStart;
import com.moewadeul.publicdata.job.domain.SyncJobType;
import com.moewadeul.publicdata.park.domain.ParkBoundaryLoadProperties;
import com.moewadeul.publicdata.rejudge.application.BakjiRejudgeService;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class ParkBoundarySyncJob implements SyncJob<ParkBoundaryLoadResult> {

    private final ParkBoundaryLoadService parkBoundaryLoadService;
    private final BakjiRejudgeService bakjiRejudgeService;
    private final ParkBoundaryLoadProperties properties;

    @Override
    public SyncJobType type() {
        return SyncJobType.PARK_BOUNDARY;
    }

    @Override
    public Duration staleAfter() {
        return properties.staleAfter();
    }

    @Override
    public ParkBoundaryLoadResult run(SyncJobStart start) {
        ParkBoundaryLoadResult result = parkBoundaryLoadService.run(start);
        if (bakjiRejudgeService.rejudge().isEmpty()) {
            log.info(
                    "bakji rejudge not started because one is running, it repeats itself parkBoundaryRunId={}",
                    start.runId());
        }
        return result;
    }
}

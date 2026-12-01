package com.moewadeul.publicdata.gocamping.application;

import com.moewadeul.common.scheduling.ShutdownSignal;
import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.publicdata.gocamping.domain.GoCampingPage;
import com.moewadeul.publicdata.gocamping.domain.GoCampingProperties;
import com.moewadeul.publicdata.gocamping.domain.GoCampingRecord;
import com.moewadeul.publicdata.gocamping.domain.GoCampingRecordConverter;
import com.moewadeul.publicdata.gocamping.domain.GoCampingSyncProperties;
import com.moewadeul.publicdata.gocamping.infrastructure.GoCampingClient;
import com.moewadeul.publicdata.job.application.SyncJobRunService;
import com.moewadeul.publicdata.job.domain.ResumePoint;
import com.moewadeul.publicdata.job.domain.SyncJob;
import com.moewadeul.publicdata.job.domain.SyncJobStart;
import com.moewadeul.publicdata.job.domain.SyncJobStoppedException;
import com.moewadeul.publicdata.job.domain.SyncJobType;
import com.moewadeul.spot.publicspot.application.PublicSpotCommand;
import com.moewadeul.spot.publicspot.application.PublicSpotSyncService;
import com.moewadeul.spot.publicspot.application.PublicSpotUpsertResult;
import com.moewadeul.spot.publicspot.domain.PublicSpotSource;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
class GoCampingSyncService implements SyncJob<GoCampingSyncResult> {

    private static final PublicSpotUpsertResult NOTHING_UPSERTED = new PublicSpotUpsertResult(0, 0, 0, 0);

    private final SyncJobRunService syncJobRunService;
    private final GoCampingClient goCampingClient;
    private final PublicSpotSyncService publicSpotSyncService;
    private final GoCampingProperties goCampingProperties;
    private final GoCampingSyncProperties syncProperties;
    private final ShutdownSignal shutdownSignal;

    public Optional<GoCampingSyncResult> sync() {
        return syncJobRunService
                .begin(SyncJobType.GOCAMPING, syncProperties.staleAfter())
                .map(this::run);
    }

    @Override
    public SyncJobType type() {
        return SyncJobType.GOCAMPING;
    }

    @Override
    public Duration staleAfter() {
        return syncProperties.staleAfter();
    }

    @Override
    public GoCampingSyncResult run(SyncJobStart start) {
        OutsideTransaction.require("고캠핑 응답을 기다리는 동안 DB 커넥션을 쥐면 안 된다.");
        long runId = start.runId();
        try {
            int firstPage = firstPageAfterRecordingSkip(runId, start.resumePoint());
            log.info("gocamping sync started runId={} firstPage={}", runId, firstPage);
            GoCampingSyncResult result = syncPages(runId, firstPage);
            syncJobRunService.complete(runId);
            logCompleted(result);
            return result;
        } catch (RuntimeException e) {
            recordFailure(runId, e);
            throw e;
        }
    }

    private int firstPageAfterRecordingSkip(long runId, Optional<ResumePoint> resumePoint) {
        if (resumePoint.isEmpty()) {
            return 1;
        }
        int lastDone = Integer.parseInt(resumePoint.get().cursor());
        if (!resumePoint.get().nextFailedAgainAfterResume()) {
            return lastDone + 1;
        }
        int skippedPage = lastDone + 1;
        log.warn("gocamping page skipped after repeated failure runId={} page={}", runId, skippedPage);
        syncJobRunService.recordProgress(runId, String.valueOf(skippedPage), 0, 0);
        return skippedPage + 1;
    }

    private GoCampingSyncResult syncPages(long runId, int firstPage) {
        int pageSize = goCampingProperties.pageSize();
        GoCampingSyncResult result = GoCampingSyncResult.empty(runId);
        int pageNo = firstPage;
        while (true) {
            GoCampingPage page = goCampingClient.fetchPage(pageNo, pageSize);
            if (page.items().isEmpty()) {
                return result;
            }
            GoCampingSyncResult afterPage = syncPage(result, page.items());
            syncJobRunService.recordProgress(
                    runId, String.valueOf(pageNo), page.items().size(), afterPage.skipped() - result.skipped());
            result = afterPage;
            if ((long) pageNo * pageSize >= page.totalCount()) {
                return result;
            }
            if (shutdownSignal.isRequested()) {
                throw new SyncJobStoppedException();
            }
            pageNo++;
        }
    }

    private GoCampingSyncResult syncPage(GoCampingSyncResult result, List<GoCampingRecord> items) {
        Map<Boolean, List<GoCampingRecord>> byRemoved =
                items.stream().collect(Collectors.partitioningBy(GoCampingRecordConverter::isRemoved));
        List<GoCampingRecord> liveItems = byRemoved.get(false);
        List<PublicSpotCommand> commands = liveItems.stream()
                .map(GoCampingRecordConverter::convert)
                .flatMap(Optional::stream)
                .toList();
        List<String> removedIds = byRemoved.get(true).stream()
                .map(GoCampingRecord::contentId)
                .filter(id -> id != null && !id.isBlank())
                .map(String::strip)
                .toList();
        int skipped = liveItems.size() - commands.size() + (byRemoved.get(true).size() - removedIds.size());
        PublicSpotUpsertResult upserted = commands.isEmpty()
                ? NOTHING_UPSERTED
                : publicSpotSyncService.upsert(PublicSpotSource.GOCAMPING, commands);
        int hidden =
                removedIds.isEmpty() ? 0 : publicSpotSyncService.markRemoved(PublicSpotSource.GOCAMPING, removedIds);
        return result.addPage(items.size(), skipped, upserted, hidden);
    }

    private void recordFailure(long runId, RuntimeException cause) {
        log.warn(
                "gocamping sync failed runId={} error={}",
                runId,
                cause.getClass().getSimpleName());
        try {
            syncJobRunService.fail(runId, cause.getClass().getSimpleName() + ": " + cause.getMessage());
        } catch (RuntimeException failure) {
            cause.addSuppressed(failure);
        }
    }

    private static void logCompleted(GoCampingSyncResult result) {
        log.info(
                "gocamping sync completed runId={} pages={} processed={} inserted={} updated={} unchanged={} skipped={} removed={}",
                result.runId(),
                result.pages(),
                result.processedCount(),
                result.inserted(),
                result.updated(),
                result.unchanged(),
                result.skipped(),
                result.removed());
    }
}

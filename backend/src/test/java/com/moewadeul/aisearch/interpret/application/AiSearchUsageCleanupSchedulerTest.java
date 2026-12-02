package com.moewadeul.aisearch.interpret.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.moewadeul.common.scheduling.ScheduledJobMetrics;
import com.moewadeul.common.scheduling.ScheduledJobRunner;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AiSearchUsageCleanupSchedulerTest {

    private static final IllegalStateException FAILURE = new IllegalStateException("DB 연결 실패");

    private final SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
    private final ScheduledJobRunner runner = new ScheduledJobRunner(new ScheduledJobMetrics(meterRegistry));

    @Test
    @DisplayName("[NFR-09][PV-11] AI 사용 기록 정리는 실패를 삼키고 작업 실패 수를 올린다")
    void aiSearchUsageCleanup() {
        AiSearchUsageCleanupService service = mock(AiSearchUsageCleanupService.class);
        AiSearchUsageCleanupScheduler scheduler = new AiSearchUsageCleanupScheduler(service, runner);

        scheduler.cleanUp();
        verify(service).deleteExpiredUsage();
        assertThat(failures("ai-search-usage-cleanup")).isZero();

        doThrow(FAILURE).when(service).deleteExpiredUsage();
        scheduler.cleanUp();
        assertThat(failures("ai-search-usage-cleanup")).isEqualTo(1);
    }

    private double failures(String job) {
        return meterRegistry
                .get("moewadeul.scheduled.job.failures")
                .tag("job", job)
                .counter()
                .count();
    }
}

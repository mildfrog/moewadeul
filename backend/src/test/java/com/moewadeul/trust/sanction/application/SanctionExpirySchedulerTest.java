package com.moewadeul.trust.sanction.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.moewadeul.common.scheduling.ScheduledJobMetrics;
import com.moewadeul.common.scheduling.ScheduledJobRunner;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SanctionExpirySchedulerTest {

    private static final IllegalStateException FAILURE = new IllegalStateException("DB 연결 실패");

    private final SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
    private final ScheduledJobRunner runner = new ScheduledJobRunner(new ScheduledJobMetrics(meterRegistry));

    @Test
    @DisplayName("[NFR-09] 제재 만료 처리는 실패를 삼키고 작업 실패 수를 올린다")
    void sanctionExpiry() {
        SanctionExpiryService service = mock(SanctionExpiryService.class);
        SanctionExpiryScheduler scheduler = new SanctionExpiryScheduler(service, runner);

        scheduler.expire();
        verify(service).run();
        assertThat(failures("sanction-expiry")).isZero();

        doThrow(FAILURE).when(service).run();
        scheduler.expire();
        assertThat(failures("sanction-expiry")).isEqualTo(1);
    }

    private double failures(String job) {
        return meterRegistry
                .get("moewadeul.scheduled.job.failures")
                .tag("job", job)
                .counter()
                .count();
    }
}

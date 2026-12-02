package com.moewadeul.member.login.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.moewadeul.common.scheduling.ScheduledJobMetrics;
import com.moewadeul.common.scheduling.ScheduledJobRunner;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LoginHistoryCleanupSchedulerTest {

    private static final IllegalStateException FAILURE = new IllegalStateException("DB 연결 실패");

    private final SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
    private final ScheduledJobRunner runner = new ScheduledJobRunner(new ScheduledJobMetrics(meterRegistry));

    @Test
    @DisplayName("[NFR-09][PV-06] 로그인 기록 정리는 실패를 삼키고 작업 실패 수를 올린다")
    void loginHistoryCleanup() {
        LoginHistoryCleanupService service = mock(LoginHistoryCleanupService.class);
        LoginHistoryCleanupScheduler scheduler = new LoginHistoryCleanupScheduler(service, runner);

        scheduler.cleanUp();
        verify(service).deleteExpired();
        assertThat(failures("login-history-cleanup")).isZero();

        doThrow(FAILURE).when(service).deleteExpired();
        scheduler.cleanUp();
        assertThat(failures("login-history-cleanup")).isEqualTo(1);
    }

    private double failures(String job) {
        return meterRegistry
                .get("moewadeul.scheduled.job.failures")
                .tag("job", job)
                .counter()
                .count();
    }
}

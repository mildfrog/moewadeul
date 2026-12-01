package com.moewadeul.member.verification.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.moewadeul.common.scheduling.ScheduledJobMetrics;
import com.moewadeul.common.scheduling.ScheduledJobRunner;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VerificationCleanupSchedulerTest {

    private static final IllegalStateException FAILURE = new IllegalStateException("DB 연결 실패");

    private final SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
    private final ScheduledJobRunner runner = new ScheduledJobRunner(new ScheduledJobMetrics(meterRegistry));

    @Test
    @DisplayName("[NFR-09][PV-12] 인증 기록 정리는 실패를 삼키고 작업 실패 수를 올린다")
    void emailVerificationCleanup() {
        EmailVerificationCleanupService service = mock(EmailVerificationCleanupService.class);
        EmailVerificationCleanupScheduler scheduler = new EmailVerificationCleanupScheduler(service, runner);

        scheduler.cleanUp();
        verify(service).deleteExpired();
        assertThat(failures("email-verification-cleanup")).isZero();

        doThrow(FAILURE).when(service).deleteExpired();
        scheduler.cleanUp();
        assertThat(failures("email-verification-cleanup")).isEqualTo(1);
    }

    @Test
    @DisplayName("[NFR-09] 미인증 회원 정리가 예외로 끝나면 스케줄러는 예외를 삼키고 작업 실패 수를 1 올린다")
    void countsUnverifiedMemberCleanupFailure() {
        UnverifiedMemberCleanupService service = mock(UnverifiedMemberCleanupService.class);
        doThrow(new IllegalStateException("DB 연결 실패")).when(service).deleteExpiredUnverifiedMembers();

        new UnverifiedMemberCleanupScheduler(service, runner).cleanUp();

        assertThat(failures("unverified-member-cleanup")).isEqualTo(1);
    }

    private double failures(String job) {
        return meterRegistry
                .get("moewadeul.scheduled.job.failures")
                .tag("job", job)
                .counter()
                .count();
    }
}

package com.moewadeul.program.enrollment.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import com.moewadeul.common.event.TrustEvents;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.TestSequence;
import com.moewadeul.outbox.event.domain.OutboxLane;
import com.moewadeul.outbox.relay.application.OutboxFixture;
import com.moewadeul.program.enrollment.domain.ProgramCancelReason;
import com.moewadeul.trust.companion.application.CompanionReviewFixture;
import com.moewadeul.trust.report.application.MemberReportFixture;
import com.moewadeul.trust.report.application.MemberReportServiceFixture;
import com.moewadeul.trust.sanction.domain.SanctionFixture;
import com.moewadeul.trust.sanction.domain.SanctionType;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@IntegrationTest
class SanctionProgramCleanupReliabilityIntegrationTest {

    @MockitoBean
    private ProgramSanctionCleanupService programCleanupService;

    @Autowired
    private MemberReportServiceFixture memberReportActionService;

    @Autowired
    private OutboxFixture outbox;

    @Autowired
    private MemberRepositoryFixture memberRepository;

    @Autowired
    private MutableClock clock;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void resetMock() {
        reset(programCleanupService);
    }

    @Test
    @DisplayName("[SN-14][NFR-04] 행사 신청 정리가 실패해도 제재와 회원 정지는 유지되고, 같은 정지 확정의 베이스캠프 정리와 알림 행은 각자 끝나며 행사 행만 재시도된다")
    void programCleanupFailureKeepsSanctionAndRetriesEvent() {
        CompanionReviewFixture fixture = new CompanionReviewFixture(jdbc, memberRepository);
        long adminId = fixture.saveVerifiedMember(TestSequence.nickname());
        long targetId = fixture.saveVerifiedMember(TestSequence.nickname());
        SanctionFixture sanctionFixture =
                new SanctionFixture(fixture, new MemberReportFixture(jdbc), memberReportActionService, clock);
        doThrow(new IllegalStateException("simulated program cleanup failure"))
                .when(programCleanupService)
                .cleanUp(targetId, ProgramCancelReason.SANCTIONED);

        sanctionFixture.confirm(targetId, adminId, SanctionType.PERMANENT, "금전 요구");
        int processed = outbox.publishPending(OutboxLane.DEFAULT);

        assertThat(processed).isEqualTo(4);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sanction WHERE member_id = ?", Integer.class, targetId))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT status FROM member WHERE id = ?", String.class, targetId))
                .isEqualTo("SUSPENDED");
        assertThat(row(TrustEvents.SUSPENSION_CONFIRMED, "program"))
                .containsEntry("status", "PENDING")
                .containsEntry("attempt_count", 1);
        assertThat(row(TrustEvents.SUSPENSION_CONFIRMED, "basecamp"))
                .containsEntry("status", "PUBLISHED")
                .containsEntry("attempt_count", 0);
        assertThat(row(TrustEvents.SANCTION_CONFIRMED, "notification"))
                .containsEntry("status", "PUBLISHED")
                .containsEntry("attempt_count", 0);

        reset(programCleanupService);
        clock.advance(outbox.retryDelay());
        outbox.publishPending(OutboxLane.DEFAULT);

        assertThat(row(TrustEvents.SUSPENSION_CONFIRMED, "program")).containsEntry("status", "PUBLISHED");
        assertThat(row(TrustEvents.SUSPENSION_CONFIRMED, "basecamp")).containsEntry("attempt_count", 0);
        assertThat(row(TrustEvents.SANCTION_CONFIRMED, "notification")).containsEntry("attempt_count", 0);
    }

    private Map<String, Object> row(String eventType, String subscriber) {
        return jdbc.queryForMap(
                "SELECT status, attempt_count FROM outbox_event WHERE event_type = ? AND subscriber = ?",
                eventType,
                subscriber);
    }
}

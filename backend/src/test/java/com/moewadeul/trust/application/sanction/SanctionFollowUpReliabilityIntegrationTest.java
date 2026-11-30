package com.moewadeul.trust.application.sanction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

import com.moewadeul.basecamp.application.lifecycle.BasecampSanctionCleanupService;
import com.moewadeul.basecamp.domain.RemovalCause;
import com.moewadeul.common.event.TrustEvents;
import com.moewadeul.common.outbox.OutboxLane;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.TestSequence;
import com.moewadeul.member.infra.MemberJpaRepository;
import com.moewadeul.outbox.relay.OutboxProperties;
import com.moewadeul.outbox.relay.OutboxPublisher;
import com.moewadeul.program.application.enrollment.ProgramSanctionCleanupService;
import com.moewadeul.program.domain.ProgramCancelReason;
import com.moewadeul.trust.application.CompanionReviewFixture;
import com.moewadeul.trust.application.report.MemberReportActionService;
import com.moewadeul.trust.application.report.MemberReportFixture;
import com.moewadeul.trust.domain.sanction.SanctionType;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@IntegrationTest
class SanctionFollowUpReliabilityIntegrationTest {

    @MockitoBean
    private BasecampSanctionCleanupService cleanupService;

    @MockitoBean
    private ProgramSanctionCleanupService programCleanupService;

    @Autowired
    private MemberReportActionService memberReportActionService;

    @Autowired
    private OutboxPublisher outboxPublisher;

    @Autowired
    private OutboxProperties outboxProperties;

    @Autowired
    private MemberJpaRepository memberRepository;

    @Autowired
    private MutableClock clock;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void resetMock() {
        reset(cleanupService, programCleanupService);
    }

    @Test
    @DisplayName("[SN-13][NFR-04] 베이스캠프 정리가 실패해도 제재와 회원 정지는 유지되고, 아웃박스 행은 PENDING으로 남아 재시도 뒤 처리된다")
    void followUpFailureKeepsSanctionAndRetriesEvent() {
        CompanionReviewFixture fixture = new CompanionReviewFixture(jdbc, memberRepository);
        long adminId = fixture.saveVerifiedMember(TestSequence.nickname());
        long targetId = fixture.saveVerifiedMember(TestSequence.nickname());
        SanctionFixture sanctionFixture =
                new SanctionFixture(fixture, new MemberReportFixture(jdbc), memberReportActionService, clock);
        doThrow(new IllegalStateException("simulated cleanup failure"))
                .when(cleanupService)
                .cleanUp(targetId, RemovalCause.SANCTION);

        sanctionFixture.confirm(targetId, adminId, SanctionType.PERMANENT, "금전 요구");
        int processed = outboxPublisher.publishPending(OutboxLane.DEFAULT);

        assertThat(processed).isEqualTo(4);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sanction WHERE member_id = ?", Integer.class, targetId))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT status FROM member WHERE id = ?", String.class, targetId))
                .isEqualTo("SUSPENDED");
        Map<String, Object> event = jdbc.queryForMap(
                "SELECT status, attempt_count FROM outbox_event WHERE event_type = ?",
                TrustEvents.SANCTION_BASECAMP_CLEANUP);
        assertThat(event.get("status")).isEqualTo("PENDING");
        assertThat(event.get("attempt_count")).isEqualTo(1);

        reset(cleanupService);
        clock.advance(outboxProperties.retryDelay());
        outboxPublisher.publishPending(OutboxLane.DEFAULT);

        assertThat(jdbc.queryForObject(
                        "SELECT status FROM outbox_event WHERE event_type = ?",
                        String.class,
                        TrustEvents.SANCTION_BASECAMP_CLEANUP))
                .isEqualTo("PUBLISHED");
    }

    @Test
    @DisplayName("[SN-14][NFR-04] 행사 신청 정리가 실패해도 제재와 회원 정지는 유지되고, 아웃박스 행은 PENDING으로 남아 재시도 뒤 처리된다")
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
        int processed = outboxPublisher.publishPending(OutboxLane.DEFAULT);

        assertThat(processed).isEqualTo(4);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sanction WHERE member_id = ?", Integer.class, targetId))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT status FROM member WHERE id = ?", String.class, targetId))
                .isEqualTo("SUSPENDED");
        Map<String, Object> event = jdbc.queryForMap(
                "SELECT status, attempt_count FROM outbox_event WHERE event_type = ?",
                TrustEvents.SANCTION_PROGRAM_CLEANUP);
        assertThat(event.get("status")).isEqualTo("PENDING");
        assertThat(event.get("attempt_count")).isEqualTo(1);

        reset(programCleanupService);
        clock.advance(outboxProperties.retryDelay());
        outboxPublisher.publishPending(OutboxLane.DEFAULT);

        assertThat(jdbc.queryForObject(
                        "SELECT status FROM outbox_event WHERE event_type = ?",
                        String.class,
                        TrustEvents.SANCTION_PROGRAM_CLEANUP))
                .isEqualTo("PUBLISHED");
    }
}

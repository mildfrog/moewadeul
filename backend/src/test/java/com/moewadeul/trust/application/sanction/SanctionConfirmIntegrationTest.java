package com.moewadeul.trust.application.sanction;

import static com.moewadeul.common.testsupport.SanctionRowFixture.aSanction;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.event.TrustEvents;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.SanctionRowFixture;
import com.moewadeul.common.testsupport.TestSequence;
import com.moewadeul.member.application.MemberSessionCleanup;
import com.moewadeul.member.infra.MemberJpaRepository;
import com.moewadeul.trust.application.CompanionReviewFixture;
import com.moewadeul.trust.application.report.MemberReportActionResult;
import com.moewadeul.trust.application.report.MemberReportActionService;
import com.moewadeul.trust.application.report.MemberReportFixture;
import com.moewadeul.trust.domain.sanction.SanctionType;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class SanctionConfirmIntegrationTest {

    @Autowired
    private MemberReportActionService memberReportActionService;

    @Autowired
    private MemberJpaRepository memberRepository;

    @Autowired
    private MutableClock clock;

    @Autowired
    private JdbcTemplate jdbc;

    private SanctionFixture sanctionFixture;
    private long adminId;
    private long targetId;

    @BeforeEach
    void setUp() {
        CompanionReviewFixture fixture = new CompanionReviewFixture(jdbc, memberRepository);
        sanctionFixture = new SanctionFixture(fixture, new MemberReportFixture(jdbc), memberReportActionService, clock);
        adminId = fixture.saveVerifiedMember(TestSequence.nickname());
        targetId = fixture.saveVerifiedMember(TestSequence.nickname());
    }

    @Test
    @DisplayName("[SN-10][SN-13] 7일 정지를 확정하면 제재 기록, 회원 정지, 베이스캠프 정리 이벤트가 하나씩 남는다")
    void sevenDaySuspensionRecordsSanctionSuspensionAndEvent() {
        confirm(SanctionType.WARNING);

        MemberReportActionResult result = confirm(SanctionType.SUSPEND_7D);

        assertThat(result.suspended()).isTrue();
        Map<String, Object> sanction = jdbc.queryForMap(
                "SELECT type, level, status, ends_at, created_by, reason, report_id FROM sanction WHERE id = ?",
                result.sanctionId());
        assertThat(sanction.get("type")).isEqualTo("SUSPEND_7D");
        assertThat(((Number) sanction.get("level")).intValue()).isEqualTo(2);
        assertThat(sanction.get("status")).isEqualTo("ACTIVE");
        assertThat(sanction.get("created_by")).isEqualTo(adminId);
        assertThat(sanction.get("report_id")).isEqualTo(result.reportId());
        assertThat(sanction.get("ends_at"))
                .isEqualTo(LocalDateTime.ofInstant(clock.instant().plus(Duration.ofDays(7)), ZoneOffset.UTC));
        Map<String, Object> member =
                jdbc.queryForMap("SELECT status, suspended_until FROM member WHERE id = ?", targetId);
        assertThat(member.get("status")).isEqualTo("SUSPENDED");
        assertThat(member.get("suspended_until")).isEqualTo(sanction.get("ends_at"));
        Map<String, Object> event = jdbc.queryForMap(
                "SELECT status, aggregate_type, aggregate_id FROM outbox_event WHERE event_type = ?",
                TrustEvents.SANCTION_BASECAMP_CLEANUP);
        assertThat(event.get("status")).isEqualTo("PENDING");
        assertThat(event.get("aggregate_type")).isEqualTo("MEMBER");
        assertThat(event.get("aggregate_id")).isEqualTo(targetId);
        assertThat(count("outbox_event")).isEqualTo(7);
        assertThat(countEvents(MemberSessionCleanup.EVENT_TYPE)).isEqualTo(1);
        assertThat(countEvents(TrustEvents.REPORT_RESOLVED)).isEqualTo(2);
        assertThat(countEvents(TrustEvents.SANCTION_BASECAMP_CLEANUP)).isEqualTo(1);
        assertThat(countEvents(TrustEvents.SANCTION_PROGRAM_CLEANUP)).isEqualTo(1);
        Map<String, Object> programEvent = jdbc.queryForMap(
                "SELECT status, aggregate_type, aggregate_id FROM outbox_event WHERE event_type = ?",
                TrustEvents.SANCTION_PROGRAM_CLEANUP);
        assertThat(programEvent.get("status")).isEqualTo("PENDING");
        assertThat(programEvent.get("aggregate_type")).isEqualTo("MEMBER");
        assertThat(programEvent.get("aggregate_id")).isEqualTo(targetId);
        assertThat(countEvents(TrustEvents.SANCTION_CONFIRMED)).isEqualTo(2);
    }

    @Test
    @DisplayName("[SN-10] 경고는 제재 기록과 제재 알림 이벤트만 남기고 회원 상태는 그대로이며 베이스캠프 정리 이벤트는 없다")
    void warningOnlyRecordsSanction() {
        MemberReportActionResult result = confirm(SanctionType.WARNING);

        assertThat(result.suspended()).isFalse();
        assertThat(jdbc.queryForObject("SELECT ends_at FROM sanction", LocalDateTime.class))
                .isNull();
        assertThat(jdbc.queryForObject("SELECT status FROM member WHERE id = ?", String.class, targetId))
                .isEqualTo("UNVERIFIED");
        assertThat(count("outbox_event")).isEqualTo(2);
        assertThat(countEvents(TrustEvents.REPORT_RESOLVED)).isEqualTo(1);
        assertThat(countEvents(TrustEvents.SANCTION_BASECAMP_CLEANUP)).isZero();
        assertThat(countEvents(TrustEvents.SANCTION_PROGRAM_CLEANUP)).isZero();
        assertThat(countEvents(TrustEvents.SANCTION_CONFIRMED)).isEqualTo(1);
    }

    @Test
    @DisplayName("[SN-10] 제재는 경고, 7일, 30일, 영구 순서로 단계가 오르고 영구 정지는 종료 시각이 없다")
    void levelsRiseInOrder() {
        confirm(SanctionType.WARNING);
        confirm(SanctionType.SUSPEND_7D);
        confirm(SanctionType.SUSPEND_30D);
        confirm(SanctionType.PERMANENT);

        assertThat(jdbc.queryForList("SELECT CONCAT(type, ':', level) FROM sanction ORDER BY id", String.class))
                .containsExactly("WARNING:1", "SUSPEND_7D:2", "SUSPEND_30D:3", "PERMANENT:4");
        Map<String, Object> member =
                jdbc.queryForMap("SELECT status, suspended_until FROM member WHERE id = ?", targetId);
        assertThat(member.get("status")).isEqualTo("SUSPENDED");
        assertThat(member.get("suspended_until")).isNull();
    }

    @Test
    @DisplayName("[SN-10] 계산된 다음 단계와 다른 종류를 요청하면 INVALID_INPUT이고 아무것도 저장하지 않는다")
    void rejectsWrongType() {
        assertThatThrownBy(() -> confirm(SanctionType.SUSPEND_30D))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT));
        assertThatThrownBy(() -> confirm(SanctionType.TEMPORARY_72H)).isInstanceOf(BusinessException.class);

        assertThat(count("sanction")).isZero();
        assertThat(count("outbox_event")).isZero();
    }

    @Test
    @DisplayName("[SN-11] 심각한 위반이면 첫 제재로 영구 정지를 곧바로 내릴 수 있다")
    void permanentCanSkipLevels() {
        confirm(SanctionType.PERMANENT);

        assertThat(jdbc.queryForObject("SELECT level FROM sanction", Integer.class))
                .isEqualTo(4);
    }

    @Test
    @DisplayName("[SN-10] 다음 단계 계산에서 처분 취소된 제재와 임시 정지는 빼고, 기간이 끝난 제재는 넣는다")
    void nextLevelIgnoresRevokedAndTemporaryButCountsExpired() {
        insertSanction("TEMPORARY_72H", null, "ACTIVE");
        insertSanction("SUSPEND_7D", 2, "REVOKED");
        confirm(SanctionType.WARNING);
        insertSanction("SUSPEND_7D", 2, "EXPIRED");

        assertThatThrownBy(() -> confirm(SanctionType.SUSPEND_7D)).isInstanceOf(BusinessException.class);
        confirm(SanctionType.SUSPEND_30D);

        assertThat(jdbc.queryForObject("SELECT MAX(level) FROM sanction WHERE type = 'SUSPEND_30D'", Integer.class))
                .isEqualTo(3);
    }

    @Test
    @DisplayName("[SN-10] 조기 종료한 제재도 다음 단계 계산에 넣는다")
    void nextLevelCountsEndedEarly() {
        insertSanction("SUSPEND_7D", 2, "ENDED_EARLY");

        assertThatThrownBy(() -> confirm(SanctionType.WARNING)).isInstanceOf(BusinessException.class);
        confirm(SanctionType.SUSPEND_30D);

        assertThat(jdbc.queryForObject("SELECT MAX(level) FROM sanction WHERE type = 'SUSPEND_30D'", Integer.class))
                .isEqualTo(3);
    }

    @Test
    @DisplayName("[SN-05] 이미 더 늦게 끝나는 정지가 있으면 7일 정지가 종료 시각을 줄이지 않는다")
    void keepsLaterSuspensionEnd() {
        confirm(SanctionType.WARNING);
        jdbc.update(
                "UPDATE member SET status = 'SUSPENDED', suspended_until = ? WHERE id = ?",
                LocalDateTime.ofInstant(clock.instant().plus(Duration.ofDays(20)), ZoneOffset.UTC),
                targetId);

        confirm(SanctionType.SUSPEND_7D);

        assertThat(jdbc.queryForObject(
                        "SELECT suspended_until FROM member WHERE id = ?", LocalDateTime.class, targetId))
                .isEqualTo(LocalDateTime.ofInstant(clock.instant().plus(Duration.ofDays(20)), ZoneOffset.UTC));
    }

    private MemberReportActionResult confirm(SanctionType type) {
        return sanctionFixture.confirm(targetId, adminId, type, "반복 위반");
    }

    private void insertSanction(String type, Integer level, String status) {
        new SanctionRowFixture(jdbc)
                .insert(aSanction(targetId).type(type).level(level).status(status));
    }

    private int countEvents(String eventType) {
        Integer count =
                jdbc.queryForObject("SELECT COUNT(*) FROM outbox_event WHERE event_type = ?", Integer.class, eventType);
        return count == null ? 0 : count;
    }

    private int count(String table) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
        return count == null ? 0 : count;
    }
}

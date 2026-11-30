package com.moewadeul.basecamp.application.lifecycle;

import static com.moewadeul.common.testsupport.SpotFixture.aSpot;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.basecamp.domain.BasecampStatus;
import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.SpotFixture;
import com.moewadeul.common.testsupport.TestSequence;
import com.moewadeul.member.infra.MemberJpaRepository;
import com.moewadeul.trust.application.CompanionReviewFixture;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class BasecampOpenSanctionIntegrationTest {

    private static final Instant NOW = MutableClock.DEFAULT_INSTANT;

    @Autowired
    private SpotFixture spotFixture;

    @Autowired
    private BasecampOpenService basecampOpenService;

    @Autowired
    private MemberJpaRepository memberRepository;

    @Autowired
    private JdbcTemplate jdbc;

    private long leaderId;
    private long spotId;

    @BeforeEach
    void setUp() {
        CompanionReviewFixture fixture = new CompanionReviewFixture(jdbc, memberRepository);
        leaderId = fixture.saveVerifiedMember(TestSequence.nickname());
        spotId = spotFixture.insert(aSpot().name("개머리언덕"));
    }

    @Test
    @DisplayName("[BC-01][SN-10] 지금 적용 중인 정지가 있는 회원이 베이스캠프를 열면 ACCESS_DENIED이고 베이스캠프가 만들어지지 않는다")
    void activeSuspensionBlocksOpening() {
        insertSanction("SUSPEND_7D", "ACTIVE", NOW.plus(Duration.ofDays(3)));

        assertThatThrownBy(this::open)
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.ACCESS_DENIED));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM basecamp", Integer.class))
                .isZero();
    }

    @Test
    @DisplayName("[BC-01][SN-10] 영구 정지와 임시 정지가 적용 중이어도 베이스캠프를 열 수 없다")
    void permanentAndTemporarySuspensionBlockOpening() {
        insertSanction("PERMANENT", "ACTIVE", null);
        assertThatThrownBy(this::open).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("[BC-01][SN-10] 경고, 기간이 끝난 정지, 해제된 정지는 베이스캠프 열기를 막지 않는다")
    void warningExpiredAndLiftedDoNotBlock() {
        insertSanction("WARNING", "ACTIVE", null);
        insertSanction("SUSPEND_7D", "EXPIRED", NOW.minus(Duration.ofDays(1)));
        insertSanction("SUSPEND_30D", "ENDED_EARLY", NOW.plus(Duration.ofDays(20)));
        insertSanction("SUSPEND_30D", "REVOKED", NOW.plus(Duration.ofDays(20)));
        insertSanction("SUSPEND_7D", "ACTIVE", NOW.minusSeconds(1));

        BasecampOpenResult result = open();

        assertThat(result.status()).isEqualTo(BasecampStatus.RECRUITING);
    }

    private BasecampOpenResult open() {
        LocalDate start = LocalDate.of(2026, 10, 20);
        return basecampOpenService.open(
                leaderId, new BasecampOpenCommand(spotId, "굴업도 1박", "함께 가요", start, start.plusDays(2), 4, null));
    }

    private void insertSanction(String type, String status, Instant endsAt) {
        jdbc.update(
                "INSERT INTO sanction (member_id, type, level, reason, starts_at, ends_at, status, created_at, updated_at)"
                        + " VALUES (?, ?, 1, '테스트', ?, ?, ?, NOW(6), NOW(6))",
                leaderId,
                type,
                LocalDateTime.ofInstant(NOW.minus(Duration.ofDays(10)), ZoneOffset.UTC),
                endsAt == null ? null : LocalDateTime.ofInstant(endsAt, ZoneOffset.UTC),
                status);
    }
}

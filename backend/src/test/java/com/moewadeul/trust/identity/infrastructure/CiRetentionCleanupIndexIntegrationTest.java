package com.moewadeul.trust.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MapperExplain;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.program.enrollment.application.ProgramApplyFixture;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class CiRetentionCleanupIndexIntegrationTest {

    private static final Instant NOW = MutableClock.DEFAULT_INSTANT;
    private static final Instant PAST = NOW.minus(Duration.ofDays(30));
    private static final int KEPT_ROWS = 300;
    private static final int LIMIT = 500;

    @Autowired
    private CiRetentionCleanupMapper ciRetentionMapper;

    @Autowired
    private MemberRepositoryFixture memberRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    private List<Long> memberIds;
    private long dueMemberId;

    @BeforeEach
    void saveMembers() {
        ProgramApplyFixture fixture = new ProgramApplyFixture(jdbc, memberRepository);
        memberIds = fixture.saveEmailVerifiedMembers(KEPT_ROWS);
        dueMemberId = fixture.saveMember();
    }

    @Test
    @DisplayName("[F-01] CI 보관 만료 정리는 ci_retained_until 인덱스로 기한이 지난 행만 읽고 지운다")
    void ciRetentionCleanupUsesRetainedUntilIndex() {
        // given
        List<Object[]> rows = new ArrayList<>();
        for (long memberId : memberIds) {
            rows.add(new Object[] {memberId, "%064d".formatted(memberId), utc(NOW), utc(NOW), utc(NOW)});
        }
        jdbc.batchUpdate(
                "INSERT INTO identity_verification (member_id, birth_year, gender, ci_hash, provider, verified_at,"
                        + " created_at, updated_at) VALUES (?, 2007, 'MALE', ?, 'FAKE', ?, ?, ?)",
                rows);
        jdbc.update(
                "INSERT INTO identity_verification (member_id, ci_hash, provider, verified_at, ci_retained_until,"
                        + " created_at, updated_at) VALUES (?, ?, 'FAKE', ?, ?, ?, ?)",
                dueMemberId,
                "%064d".formatted(dueMemberId),
                utc(PAST),
                utc(PAST),
                utc(PAST),
                utc(PAST));
        jdbc.execute("ANALYZE TABLE identity_verification");

        // when
        String key = explainKey(
                CiRetentionCleanupMapper.class, "deleteRetentionExpired", Map.of("now", NOW, "limit", LIMIT));
        int deleted = ciRetentionMapper.deleteRetentionExpired(NOW, LIMIT);

        // then
        assertThat(key).isEqualTo("idx_identity_verification_ci_retained_until");
        assertThat(deleted).isEqualTo(1);
    }

    private String explainKey(Class<?> mapper, String method, Map<String, Object> params) {
        return (String) new MapperExplain(sqlSessionFactory, jdbc)
                .plan(mapper, method, params)
                .getFirst()
                .get("key");
    }

    private static LocalDateTime utc(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}

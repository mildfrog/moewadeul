package com.moewadeul.member.verification.infrastructure;

import static com.moewadeul.common.testsupport.EmailVerificationRowFixture.anEmailVerification;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.EmailVerificationRowFixture;
import com.moewadeul.common.testsupport.EmailVerificationRowFixture.NewEmailVerification;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MapperExplain;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.program.enrollment.application.ProgramApplyFixture;
import java.time.Duration;
import java.time.Instant;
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
class EmailVerificationCleanupIndexIntegrationTest {

    private static final Instant NOW = MutableClock.DEFAULT_INSTANT;
    private static final Instant PAST = NOW.minus(Duration.ofDays(30));
    private static final Instant FUTURE = NOW.plus(Duration.ofDays(30));
    private static final int KEPT_ROWS = 300;
    private static final int LIMIT = 500;

    @Autowired
    private EmailVerificationCleanupMapper emailVerificationMapper;

    @Autowired
    private MemberRepositoryFixture memberRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EmailVerificationRowFixture verificationFixture;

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
    @DisplayName("[F-01] 인증 코드 정리는 created_at 인덱스로 기한이 지난 행만 읽고 지운다")
    void emailVerificationCleanupUsesCreatedAtIndex() {
        // given
        List<NewEmailVerification> rows = new ArrayList<>();
        for (long memberId : memberIds) {
            rows.add(anEmailVerification(memberId, FUTURE).createdAt(NOW));
        }
        verificationFixture.insertAll(rows);
        verificationFixture.insert(
                anEmailVerification(dueMemberId, PAST).codeHash("b".repeat(64)).createdAt(PAST));
        jdbc.execute("ANALYZE TABLE email_verification");

        // when
        String key = explainKey(
                EmailVerificationCleanupMapper.class,
                "deleteOlderThan",
                Map.of("cutoff", NOW.minusSeconds(1), "limit", LIMIT));
        int deleted = emailVerificationMapper.deleteOlderThan(NOW.minusSeconds(1), LIMIT);

        // then
        assertThat(key).isEqualTo("idx_email_verification_created_at");
        assertThat(deleted).isEqualTo(1);
    }

    private String explainKey(Class<?> mapper, String method, Map<String, Object> params) {
        return (String) new MapperExplain(sqlSessionFactory, jdbc)
                .plan(mapper, method, params)
                .getFirst()
                .get("key");
    }
}

package com.moewadeul.common.persistence;

import static com.moewadeul.common.testsupport.PasswordResetTokenRowFixture.aPasswordResetToken;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MapperExplain;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.PasswordResetTokenRowFixture;
import com.moewadeul.common.testsupport.PasswordResetTokenRowFixture.NewPasswordResetToken;
import com.moewadeul.member.password.infrastructure.PasswordResetTokenMapper;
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
class RetentionCleanupIndexIntegrationTest {

    private static final Instant NOW = MutableClock.DEFAULT_INSTANT;
    private static final Instant PAST = NOW.minus(Duration.ofDays(30));
    private static final Instant FUTURE = NOW.plus(Duration.ofDays(30));
    private static final int KEPT_ROWS = 300;
    private static final int LIMIT = 500;

    @Autowired
    private PasswordResetTokenMapper passwordResetTokenMapper;

    @Autowired
    private MemberRepositoryFixture memberRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordResetTokenRowFixture tokenFixture;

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
    @DisplayName("[F-01] 비밀번호 재설정 토큰 정리는 expires_at 인덱스로 만료된 행만 읽고 지운다")
    void passwordResetTokenCleanupUsesExpiresAtIndex() {
        // given
        List<NewPasswordResetToken> rows = new ArrayList<>();
        int sequence = 0;
        for (long memberId : memberIds) {
            rows.add(aPasswordResetToken(memberId, "%064d".formatted(sequence++), FUTURE)
                    .createdAt(NOW));
        }
        tokenFixture.insertAll(rows);
        tokenFixture.insert(aPasswordResetToken(dueMemberId, "%064d".formatted(sequence), PAST)
                .createdAt(PAST));
        jdbc.execute("ANALYZE TABLE password_reset_token");

        // when
        String key = explainKey(
                PasswordResetTokenMapper.class, "deleteExpiredBefore", Map.of("cutoff", NOW, "limit", LIMIT));
        int deleted = passwordResetTokenMapper.deleteExpiredBefore(NOW, LIMIT);

        // then
        assertThat(key).isEqualTo("idx_password_reset_token_expires_at");
        assertThat(deleted).isEqualTo(1);
    }

    private String explainKey(Class<?> mapper, String method, Map<String, Object> params) {
        return (String) new MapperExplain(sqlSessionFactory, jdbc)
                .plan(mapper, method, params)
                .getFirst()
                .get("key");
    }
}

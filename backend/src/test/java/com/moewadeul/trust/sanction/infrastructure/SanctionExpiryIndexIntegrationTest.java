package com.moewadeul.trust.sanction.infrastructure;

import static com.moewadeul.common.testsupport.SanctionRowFixture.aSanction;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MapperExplain;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.SanctionRowFixture;
import com.moewadeul.program.enrollment.application.ProgramApplyFixture;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class SanctionExpiryIndexIntegrationTest {

    private static final Instant NOW = MutableClock.DEFAULT_INSTANT;
    private static final Instant PAST = NOW.minus(Duration.ofDays(30));
    private static final Instant FUTURE = NOW.plus(Duration.ofDays(30));
    private static final int KEPT_ROWS = 300;

    @Autowired
    private SanctionExpiryMapper sanctionMapper;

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
    @DisplayName("[F-01] 제재 만료 처리는 (status, ends_at) 인덱스로 기한이 지난 활성 제재만 읽고 만료시킨다")
    void sanctionExpiryUsesStatusEndsAtIndex() {
        // given
        SanctionRowFixture sanctions = new SanctionRowFixture(jdbc);
        sanctions.insertAll(memberIds.stream()
                .map(memberId -> aSanction(memberId)
                        .type("SUSPEND_7D")
                        .level(1)
                        .startsAt(PAST)
                        .endsAt(FUTURE))
                .toList());
        sanctions.insert(aSanction(dueMemberId)
                .type("SUSPEND_7D")
                .level(1)
                .startsAt(PAST)
                .endsAt(PAST));
        jdbc.execute("ANALYZE TABLE sanction");

        // when
        String key = explainKey(SanctionExpiryMapper.class, "expireEnded", Map.of("now", NOW));
        int expired = sanctionMapper.expireEnded(NOW);

        // then
        assertThat(key).isEqualTo("idx_sanction_status_ends_at");
        assertThat(expired).isEqualTo(1);
    }

    private String explainKey(Class<?> mapper, String method, Map<String, Object> params) {
        return (String) new MapperExplain(sqlSessionFactory, jdbc)
                .plan(mapper, method, params)
                .getFirst()
                .get("key");
    }
}

package com.moewadeul.outbox.cleanup.infrastructure;

import static com.moewadeul.common.testsupport.OutboxEventRowFixture.anOutboxEvent;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MapperExplain;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.OutboxEventRowFixture;
import com.moewadeul.common.testsupport.OutboxEventRowFixture.NewOutboxEvent;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class OutboxEventCleanupIndexIntegrationTest {

    private static final Instant NOW = MutableClock.DEFAULT_INSTANT;
    private static final Instant PAST = NOW.minus(Duration.ofDays(30));
    private static final int KEPT_ROWS = 300;
    private static final int LIMIT = 500;

    @Autowired
    private OutboxEventCleanupMapper outboxMapper;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private OutboxEventRowFixture outboxFixture;

    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    @Test
    @DisplayName("[F-01] 발행 완료 이벤트 정리는 (status, published_at) 인덱스로 기한이 지난 행만 읽고 지운다")
    void outboxCleanupUsesStatusPublishedAtIndex() {
        // given
        List<NewOutboxEvent> rows = new ArrayList<>();
        for (int i = 0; i < KEPT_ROWS; i++) {
            rows.add(anOutboxEvent().status("PUBLISHED").publishedAt(NOW).createdAt(NOW));
        }
        outboxFixture.insertAll(rows);
        outboxFixture.insert(
                anOutboxEvent().status("PUBLISHED").publishedAt(PAST).createdAt(PAST));
        jdbc.execute("ANALYZE TABLE outbox_event");

        // when
        String key = explainKey(
                OutboxEventCleanupMapper.class,
                "deletePublishedBefore",
                Map.of("cutoff", NOW.minusSeconds(1), "limit", LIMIT));
        int deleted = outboxMapper.deletePublishedBefore(NOW.minusSeconds(1), LIMIT);

        // then
        assertThat(key).isEqualTo("idx_outbox_event_status_published_at");
        assertThat(deleted).isEqualTo(1);
    }

    private String explainKey(Class<?> mapper, String method, Map<String, Object> params) {
        return (String) new MapperExplain(sqlSessionFactory, jdbc)
                .plan(mapper, method, params)
                .getFirst()
                .get("key");
    }
}

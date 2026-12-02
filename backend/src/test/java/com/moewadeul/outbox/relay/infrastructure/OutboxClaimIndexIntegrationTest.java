package com.moewadeul.outbox.relay.infrastructure;

import static com.moewadeul.common.testsupport.OutboxEventRowFixture.anOutboxEvent;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MapperExplain;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.OutboxEventRowFixture;
import com.moewadeul.common.testsupport.OutboxEventRowFixture.NewOutboxEvent;
import com.moewadeul.outbox.event.domain.OutboxLane;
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
class OutboxClaimIndexIntegrationTest {

    private static final Instant NOW = MutableClock.DEFAULT_INSTANT;
    private static final int PUBLISHED_ROWS = 300;
    private static final int PENDING_ROWS_PER_LANE = 20;
    private static final int LIMIT = 25;

    @Autowired
    private OutboxEventMapper mapper;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private OutboxEventRowFixture outboxFixture;

    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    @Test
    @DisplayName("[NFR-04] 발행기가 줄의 PENDING 행을 집는 쿼리는 (status, lane, id) 인덱스를 id 순서로 읽어 정렬하지 않는다")
    void claimUsesStatusLaneIdIndexWithoutFilesort() {
        // given
        List<NewOutboxEvent> rows = new ArrayList<>();
        for (int i = 0; i < PUBLISHED_ROWS; i++) {
            rows.add(anOutboxEvent().status("PUBLISHED").publishedAt(NOW).createdAt(NOW));
        }
        for (int i = 0; i < PENDING_ROWS_PER_LANE; i++) {
            rows.add(anOutboxEvent().lane("MAIL").subscriber("member").createdAt(NOW));
            rows.add(anOutboxEvent().createdAt(NOW));
        }
        outboxFixture.insertAll(rows);
        jdbc.execute("ANALYZE TABLE outbox_event");

        // when
        Map<String, Object> plan = new MapperExplain(sqlSessionFactory, jdbc)
                .rowOf(
                        "outbox_event",
                        OutboxEventMapper.class,
                        "selectClaimableIds",
                        Map.of("now", NOW, "limit", LIMIT, "lane", OutboxLane.DEFAULT));
        List<Long> claimable = mapper.selectClaimableIds(NOW, LIMIT, OutboxLane.DEFAULT);

        // then
        assertThat(plan.get("key")).isEqualTo("idx_outbox_event_status_lane_id");
        assertThat(String.valueOf(plan.get("Extra"))).doesNotContain("filesort");
        assertThat(claimable).hasSize(PENDING_ROWS_PER_LANE).isSorted();
    }
}

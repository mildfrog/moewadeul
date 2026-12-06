package com.moewadeul.moderation.review.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MapperExplain;
import com.moewadeul.moderation.review.domain.ReportTargetKind;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.mysql.MySQLContainer;

@IntegrationTest
class ReportTargetLockIndexIntegrationTest {

    private static final long TARGET_ID = 42L;
    private static final int OTHER_TARGETS = 50;

    @Autowired
    private ReportTargetLockMapper mapper;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private MySQLContainer mysql;

    @Test
    @DisplayName("같은 대상으로 다시 줄을 서면 새 행 없이 그 대상의 기본 키 레코드 하나만 간격 없이 잠그고, 이웃 대상은 잠그지 않는다")
    void repeatedLockTakesOnlyThatTargetsPrimaryKeyRecord() {
        // given
        for (long id = 1; id <= OTHER_TARGETS; id++) {
            mapper.lock(ReportTargetKind.MEMORY, id);
        }
        mapper.lock(ReportTargetKind.BAKJI, TARGET_ID);

        // when
        Map<String, Object> plan = new MapperExplain(sqlSessionFactory, jdbc)
                .rowOf(
                        "report_target_lock",
                        ReportTargetLockMapper.class,
                        "lock",
                        Map.of("targetType", ReportTargetKind.BAKJI, "targetId", TARGET_ID));
        List<Map<String, Object>> recordLocks = transactionTemplate.execute(status -> {
            mapper.lock(ReportTargetKind.BAKJI, TARGET_ID);
            return recordLocksOnReportTargetLock();
        });

        // then
        assertThat(plan.get("select_type")).isEqualTo("INSERT");
        assertThat(recordLocks).singleElement().satisfies(lock -> {
            assertThat(lock.get("INDEX_NAME")).isEqualTo("PRIMARY");
            assertThat(lock.get("LOCK_MODE")).isEqualTo("X,REC_NOT_GAP");
            assertThat(lock.get("LOCK_DATA")).isEqualTo("'BAKJI', " + TARGET_ID);
        });
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM report_target_lock", Integer.class))
                .isEqualTo(OTHER_TARGETS + 1);
    }

    private List<Map<String, Object>> recordLocksOnReportTargetLock() {
        try (Connection root = DriverManager.getConnection(mysql.getJdbcUrl(), "root", mysql.getPassword())) {
            return new JdbcTemplate(new SingleConnectionDataSource(root, true))
                    .queryForList("SELECT INDEX_NAME, LOCK_MODE, LOCK_DATA FROM performance_schema.data_locks"
                            + " WHERE OBJECT_NAME = 'report_target_lock' AND LOCK_TYPE = 'RECORD'");
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}

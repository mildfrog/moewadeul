package com.moewadeul.outbox.relay.application;

import static com.moewadeul.common.testsupport.OutboxEventRowFixture.anOutboxEvent;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.OutboxEventRowFixture;
import com.moewadeul.outbox.event.domain.OutboxLane;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.mysql.MySQLContainer;

// 공유 DB는 이미 최신 버전이라 V78 직전 상태를 만들 수 없다. 그래서 같은 컨테이너에 빈 스키마를 따로 만들어 V77까지 올린다.
@IntegrationTest
class OutboxSubscriberMigrationIntegrationTest {

    private static final String SCHEMA = "outbox_subscriber_migration";
    private static final String MIGRATION = "db/migration/V78__outbox_event_subscriber.sql";
    private static final Instant CREATED_AT = MutableClock.DEFAULT_INSTANT;
    private static final Instant RETRY_AT = CREATED_AT.plus(Duration.ofMinutes(5));

    @Autowired
    MySQLContainer mysql;

    @Autowired
    JdbcTemplate sharedJdbc;

    @Autowired
    OutboxEventRowFixture sharedOutbox;

    @Autowired
    OutboxFixture outbox;

    JdbcTemplate root;
    DriverManagerDataSource dataSource;
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void createSchema() {
        root = new JdbcTemplate(dataSourceFor(""));
        root.execute("DROP DATABASE IF EXISTS " + SCHEMA);
        root.execute("CREATE DATABASE " + SCHEMA);
        dataSource = dataSourceFor(SCHEMA);
        jdbcTemplate = new JdbcTemplate(dataSource);
        migrateTo("77");
    }

    @AfterEach
    void dropSchema() {
        root.execute("DROP DATABASE IF EXISTS " + SCHEMA);
    }

    @Test
    @DisplayName("[NFR-04] 소비자별 옛 이름의 미처리 행은 사건 이름과 구독 모듈로 옮겨지고 시도 횟수와 재시도 시각은 그대로 남는다")
    void pendingAndFailedRowsMoveToEventNameAndSubscriber() {
        // given
        long sanctionBasecamp = insertOld("SANCTION_BASECAMP_CLEANUP", "PENDING", 2, RETRY_AT);
        long sanctionProgram = insertOld("SANCTION_PROGRAM_CLEANUP", "FAILED", 10, null);
        long withdrawalBasecamp = insertOld("WITHDRAWAL_BASECAMP_CLEANUP", "PENDING", 0, null);
        long withdrawalProgram = insertOld("WITHDRAWAL_PROGRAM_CLEANUP", "PENDING", 0, null);
        long withdrawalMemory = insertOld("WITHDRAWAL_MEMORY_CLEANUP", "PENDING", 1, RETRY_AT);
        long emailVerification = insertOld("EMAIL_VERIFICATION_REQUESTED", "PENDING", 0, null);
        long sanctionNotice = insertOld("SANCTION_CONFIRMED", "PENDING", 0, null);
        long published = insertOld("WITHDRAWAL_MEMORY_CLEANUP", "PUBLISHED", 0, null);
        long unknown = insertOld("UNKNOWN_EVENT", "PENDING", 0, null);

        // when
        migrateTo("78");

        // then
        assertRow(sanctionBasecamp, "SUSPENSION_CONFIRMED", "basecamp", "DEFAULT", 2, RETRY_AT);
        assertRow(sanctionProgram, "SUSPENSION_CONFIRMED", "program", "DEFAULT", 10, null);
        assertRow(withdrawalBasecamp, "MEMBER_WITHDRAWN", "basecamp", "DEFAULT", 0, null);
        assertRow(withdrawalProgram, "MEMBER_WITHDRAWN", "program", "DEFAULT", 0, null);
        assertRow(withdrawalMemory, "MEMBER_WITHDRAWN", "content", "DEFAULT", 1, RETRY_AT);
        assertRow(emailVerification, "EMAIL_VERIFICATION_REQUESTED", "member", "MAIL", 0, null);
        assertRow(sanctionNotice, "SANCTION_CONFIRMED", "notification", "DEFAULT", 0, null);
        assertRow(published, "WITHDRAWAL_MEMORY_CLEANUP", "", "DEFAULT", 0, null);
        assertRow(unknown, "UNKNOWN_EVENT", "", "DEFAULT", 0, null);
        assertThat(row(sanctionProgram).get("status")).isEqualTo("FAILED");
    }

    @Test
    @DisplayName("[NFR-04] 직전 버전으로 되돌린 동안 쓴 옛 이름 행은 같은 UPDATE를 다시 돌려 옮기고, 이미 옮긴 행은 다시 바뀌지 않는다")
    void rerunningUpdateMovesOnlyRowsWrittenByOldCode() throws IOException {
        // given
        long migrated = insertOld("SANCTION_BASECAMP_CLEANUP", "PENDING", 3, RETRY_AT);
        migrateTo("78");
        long writtenAfterRollback = insertOld("WITHDRAWAL_PROGRAM_CLEANUP", "PENDING", 0, null);

        // when
        jdbcTemplate.update(updateStatementOfMigration());

        // then
        assertRow(migrated, "SUSPENSION_CONFIRMED", "basecamp", "DEFAULT", 3, RETRY_AT);
        assertRow(writtenAfterRollback, "MEMBER_WITHDRAWN", "program", "DEFAULT", 0, null);
    }

    @Test
    @DisplayName("[NFR-04] 옮긴 옛 탈퇴 정리 행은 구독 모듈의 새 처리기가 처리한다")
    void movedRowsAreHandledBySubscriberHandlers() throws IOException {
        // given
        List.of("WITHDRAWAL_BASECAMP_CLEANUP", "WITHDRAWAL_PROGRAM_CLEANUP", "WITHDRAWAL_MEMORY_CLEANUP")
                .forEach(eventType -> sharedOutbox.insert(anOutboxEvent()
                        .eventType(eventType)
                        .subscriber("")
                        .aggregateType("MEMBER")
                        .aggregateId(7)
                        .payload("{\"memberId\":7}")));
        sharedJdbc.update(updateStatementOfMigration());

        // when
        int processed = outbox.publishPending(OutboxLane.DEFAULT);

        // then
        assertThat(processed).isEqualTo(3);
        assertThat(sharedJdbc.queryForList(
                        "SELECT CONCAT(event_type, ':', subscriber, ':', status) FROM outbox_event ORDER BY id",
                        String.class))
                .containsExactly(
                        "MEMBER_WITHDRAWN:basecamp:PUBLISHED",
                        "MEMBER_WITHDRAWN:program:PUBLISHED",
                        "MEMBER_WITHDRAWN:content:PUBLISHED");
    }

    private long insertOld(String eventType, String status, int attemptCount, Instant lockedUntil) {
        jdbcTemplate.update(
                "INSERT INTO outbox_event (event_type, aggregate_type, aggregate_id, payload, status, attempt_count,"
                        + " locked_until, created_at, updated_at) VALUES (?, 'MEMBER', 7, ?, ?, ?, ?, ?, ?)",
                eventType,
                "{\"memberId\":7}",
                status,
                attemptCount,
                utc(lockedUntil),
                utc(CREATED_AT),
                utc(CREATED_AT));
        return jdbcTemplate.queryForObject("SELECT MAX(id) FROM outbox_event", Long.class);
    }

    private void assertRow(
            long id, String eventType, String subscriber, String lane, int attemptCount, Instant lockedUntil) {
        Map<String, Object> row = row(id);
        assertThat(row.get("event_type")).isEqualTo(eventType);
        assertThat(row.get("subscriber")).isEqualTo(subscriber);
        assertThat(row.get("lane")).isEqualTo(lane);
        assertThat(row.get("attempt_count")).isEqualTo(attemptCount);
        assertThat(row.get("locked_until")).isEqualTo(utc(lockedUntil));
        assertThat(row.get("payload")).isEqualTo("{\"memberId\": 7}");
    }

    private Map<String, Object> row(long id) {
        return jdbcTemplate.queryForMap(
                "SELECT event_type, subscriber, lane, status, attempt_count, locked_until, CAST(payload AS CHAR) AS"
                        + " payload FROM outbox_event WHERE id = ?",
                id);
    }

    private static String updateStatementOfMigration() throws IOException {
        try (InputStream in =
                OutboxSubscriberMigrationIntegrationTest.class.getClassLoader().getResourceAsStream(MIGRATION)) {
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            int start = sql.indexOf("UPDATE outbox_event");
            return sql.substring(start, sql.indexOf(';', start));
        }
    }

    private static LocalDateTime utc(Instant instant) {
        return instant == null ? null : LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private DriverManagerDataSource dataSourceFor(String schema) {
        return new DriverManagerDataSource(
                "jdbc:mysql://" + mysql.getHost() + ":" + mysql.getMappedPort(MySQLContainer.MYSQL_PORT) + "/" + schema
                        + "?useSSL=false&allowPublicKeyRetrieval=true",
                "root",
                mysql.getPassword());
    }

    private void migrateTo(String version) {
        Flyway.configure().dataSource(dataSource).target(version).load().migrate();
    }
}

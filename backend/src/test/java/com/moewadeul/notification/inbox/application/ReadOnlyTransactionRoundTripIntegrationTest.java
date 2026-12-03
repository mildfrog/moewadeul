package com.moewadeul.notification.inbox.application;

import static com.moewadeul.member.account.domain.MemberBuilder.aMember;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.mysql.MySQLContainer;

@IntegrationTest
class ReadOnlyTransactionRoundTripIntegrationTest {

    private static final int CALLS = 20;
    private static final String READ_ONLY_DIGEST =
            "SELECT COALESCE(SUM(COUNT_STAR), 0) FROM performance_schema.events_statements_summary_by_digest"
                    + " WHERE DIGEST_TEXT LIKE 'SET SESSION TRANSACTION READ %'";

    @Autowired
    private NotificationQueryService notificationQueryService;

    @Autowired
    private MemberRepositoryFixture memberRepository;

    @Autowired
    private MySQLContainer mysql;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    @DisplayName("[NFR-01] readOnly 트랜잭션은 MySQL에 읽기 전용 전환 SET 문을 보내지 않는다")
    void readOnlyTransactionSkipsSessionReadOnlyStatements() throws Exception {
        // given
        long memberId = memberRepository.saveAndFlush(aMember().build()).getId();
        long before = readOnlyStatements();

        // when
        for (int i = 0; i < CALLS; i++) {
            notificationQueryService.countUnread(memberId);
        }

        // then
        assertThat(readOnlyStatements() - before).isZero();
    }

    @Test
    @DisplayName("[NFR-01] SET 문을 보내지 않아도 readOnly 트랜잭션 안의 쓰기는 거절된다")
    void readOnlyTransactionStillRejectsWrites() {
        // given
        long memberId = memberRepository.saveAndFlush(aMember().build()).getId();
        TransactionTemplate readOnly = new TransactionTemplate(transactionManager);
        readOnly.setReadOnly(true);

        // when & then
        assertThatThrownBy(() -> readOnly.executeWithoutResult(status -> jdbcTemplate.update(
                        "UPDATE member SET nickname = ? WHERE id = ?", "readonly" + memberId, memberId)))
                .rootCause()
                .isInstanceOf(SQLException.class)
                .hasMessageStartingWith("Connection is read-only");
        assertThat(jdbcTemplate.queryForObject("SELECT nickname FROM member WHERE id = ?", String.class, memberId))
                .isNotEqualTo("readonly" + memberId);
    }

    private long readOnlyStatements() throws Exception {
        try (Connection admin = DriverManager.getConnection(mysql.getJdbcUrl(), "root", mysql.getPassword());
                Statement statement = admin.createStatement();
                ResultSet rs = statement.executeQuery(READ_ONLY_DIGEST)) {
            rs.next();
            return rs.getLong(1);
        }
    }
}

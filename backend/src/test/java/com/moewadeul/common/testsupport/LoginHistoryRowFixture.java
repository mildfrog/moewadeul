package com.moewadeul.common.testsupport;

import static com.moewadeul.common.testsupport.RowInserts.insertReturningId;
import static com.moewadeul.common.testsupport.RowInserts.utc;

import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

public class LoginHistoryRowFixture {

    private static final String INSERT =
            "INSERT INTO login_history (member_id, attempted_email, ip, success, created_at)"
                    + " VALUES (?, ?, ?, ?, COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public LoginHistoryRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewLoginHistory aLoginHistory() {
        return new NewLoginHistory();
    }

    public long insert(NewLoginHistory history) {
        return insertReturningId(jdbc, INSERT, history.args());
    }

    public void insertAll(List<NewLoginHistory> histories) {
        jdbc.batchUpdate(INSERT, histories.stream().map(NewLoginHistory::args).toList());
    }

    public static final class NewLoginHistory {

        private String attemptedEmail = "attempt@example.com";
        private String ip = "127.0.0.1";
        private boolean success;
        private Instant createdAt;

        private NewLoginHistory() {}

        public NewLoginHistory attemptedEmail(String attemptedEmail) {
            this.attemptedEmail = attemptedEmail;
            return this;
        }

        public NewLoginHistory ip(String ip) {
            this.ip = ip;
            return this;
        }

        public NewLoginHistory success(boolean success) {
            this.success = success;
            return this;
        }

        public NewLoginHistory createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        private Object[] args() {
            return new Object[] {null, attemptedEmail, ip, success, utc(createdAt)};
        }
    }
}

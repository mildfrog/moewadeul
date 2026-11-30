package com.moewadeul.common.testsupport;

import static com.moewadeul.common.testsupport.RowInserts.insertReturningId;
import static com.moewadeul.common.testsupport.RowInserts.utc;

import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

public class EmailVerificationRowFixture {

    private static final String INSERT =
            "INSERT INTO email_verification (member_id, code_hash, request_ip, attempt_count, expires_at, created_at,"
                    + " updated_at) VALUES (?, ?, ?, ?, ?, COALESCE(?, NOW(6)), COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public EmailVerificationRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewEmailVerification anEmailVerification(long memberId, Instant expiresAt) {
        return new NewEmailVerification(memberId, expiresAt);
    }

    public long insert(NewEmailVerification verification) {
        return insertReturningId(jdbc, INSERT, verification.args());
    }

    public void insertAll(List<NewEmailVerification> verifications) {
        jdbc.batchUpdate(
                INSERT, verifications.stream().map(NewEmailVerification::args).toList());
    }

    public static final class NewEmailVerification {

        private final long memberId;
        private final Instant expiresAt;
        private String codeHash = "a".repeat(64);
        private String requestIp = "127.0.0.1";
        private int attemptCount;
        private Instant createdAt;

        private NewEmailVerification(long memberId, Instant expiresAt) {
            this.memberId = memberId;
            this.expiresAt = expiresAt;
        }

        public NewEmailVerification codeHash(String codeHash) {
            this.codeHash = codeHash;
            return this;
        }

        public NewEmailVerification requestIp(String requestIp) {
            this.requestIp = requestIp;
            return this;
        }

        public NewEmailVerification attemptCount(int attemptCount) {
            this.attemptCount = attemptCount;
            return this;
        }

        public NewEmailVerification createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        private Object[] args() {
            return new Object[] {
                memberId, codeHash, requestIp, attemptCount, utc(expiresAt), utc(createdAt), utc(createdAt)
            };
        }
    }
}

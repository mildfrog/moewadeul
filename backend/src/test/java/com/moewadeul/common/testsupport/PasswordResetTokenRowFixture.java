package com.moewadeul.common.testsupport;

import static com.moewadeul.common.testsupport.RowInserts.insertReturningId;
import static com.moewadeul.common.testsupport.RowInserts.utc;

import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

public class PasswordResetTokenRowFixture {

    private static final String INSERT =
            "INSERT INTO password_reset_token (member_id, token_hash, expires_at, used_at, created_at, updated_at)"
                    + " VALUES (?, ?, ?, ?, COALESCE(?, NOW(6)), COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public PasswordResetTokenRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewPasswordResetToken aPasswordResetToken(long memberId, String tokenHash, Instant expiresAt) {
        return new NewPasswordResetToken(memberId, tokenHash, expiresAt);
    }

    public long insert(NewPasswordResetToken token) {
        return insertReturningId(jdbc, INSERT, token.args());
    }

    public void insertAll(List<NewPasswordResetToken> tokens) {
        jdbc.batchUpdate(
                INSERT, tokens.stream().map(NewPasswordResetToken::args).toList());
    }

    public static final class NewPasswordResetToken {

        private final long memberId;
        private final String tokenHash;
        private final Instant expiresAt;
        private Instant usedAt;
        private Instant createdAt;

        private NewPasswordResetToken(long memberId, String tokenHash, Instant expiresAt) {
            this.memberId = memberId;
            this.tokenHash = tokenHash;
            this.expiresAt = expiresAt;
        }

        public NewPasswordResetToken usedAt(Instant usedAt) {
            this.usedAt = usedAt;
            return this;
        }

        public NewPasswordResetToken createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        private Object[] args() {
            return new Object[] {memberId, tokenHash, utc(expiresAt), utc(usedAt), utc(createdAt), utc(createdAt)};
        }
    }
}

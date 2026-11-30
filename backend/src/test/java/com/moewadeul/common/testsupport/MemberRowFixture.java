package com.moewadeul.common.testsupport;

import static com.moewadeul.common.testsupport.RowInserts.insertReturningId;
import static com.moewadeul.common.testsupport.RowInserts.utc;

import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

public class MemberRowFixture {

    private static final String INSERT =
            "INSERT INTO member (email, password_hash, nickname, status, role, email_verified_at, created_at,"
                    + " updated_at) VALUES (?, ?, ?, ?, ?, ?, COALESCE(?, NOW(6)), COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public MemberRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewMemberRow aMemberRow() {
        return new NewMemberRow();
    }

    public long insert(NewMemberRow member) {
        return insertReturningId(jdbc, INSERT, member.args());
    }

    public void insertAll(List<NewMemberRow> members) {
        jdbc.batchUpdate(INSERT, members.stream().map(NewMemberRow::args).toList());
    }

    public static final class NewMemberRow {

        private String email = TestSequence.email();
        private String passwordHash;
        private String nickname = TestSequence.nickname();
        private String status = "ACTIVE";
        private Instant emailVerifiedAt;
        private Instant createdAt;

        private NewMemberRow() {}

        public NewMemberRow email(String email) {
            this.email = email;
            return this;
        }

        public NewMemberRow passwordHash(String passwordHash) {
            this.passwordHash = passwordHash;
            return this;
        }

        public NewMemberRow nickname(String nickname) {
            this.nickname = nickname;
            return this;
        }

        public NewMemberRow status(String status) {
            this.status = status;
            return this;
        }

        public NewMemberRow emailVerifiedAt(Instant emailVerifiedAt) {
            this.emailVerifiedAt = emailVerifiedAt;
            return this;
        }

        public NewMemberRow createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        private Object[] args() {
            return new Object[] {
                email, passwordHash, nickname, status, "USER", utc(emailVerifiedAt), utc(createdAt), utc(createdAt)
            };
        }
    }
}

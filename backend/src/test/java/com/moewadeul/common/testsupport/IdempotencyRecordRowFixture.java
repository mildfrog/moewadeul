package com.moewadeul.common.testsupport;

import static com.moewadeul.common.testsupport.RowInserts.utc;

import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;

public class IdempotencyRecordRowFixture {

    private static final String INSERT =
            "INSERT INTO idempotency_record (member_id, idempotency_key, request_hash, created_at)"
                    + " VALUES (?, ?, ?, COALESCE(?, UTC_TIMESTAMP(6)))";

    private final JdbcTemplate jdbc;

    public IdempotencyRecordRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewIdempotencyRecord anIdempotencyRecord(long memberId, String key) {
        return new NewIdempotencyRecord(memberId, key);
    }

    public void insert(NewIdempotencyRecord record) {
        jdbc.update(INSERT, record.memberId, record.key, record.requestHash, utc(record.createdAt));
    }

    public static final class NewIdempotencyRecord {

        private final long memberId;
        private final String key;
        private final String requestHash = "a".repeat(64);
        private Instant createdAt;

        private NewIdempotencyRecord(long memberId, String key) {
            this.memberId = memberId;
            this.key = key;
        }

        public NewIdempotencyRecord createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }
    }
}

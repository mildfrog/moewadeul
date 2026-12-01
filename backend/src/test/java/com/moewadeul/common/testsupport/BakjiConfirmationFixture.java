package com.moewadeul.common.testsupport;

import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;

public class BakjiConfirmationFixture {

    private final JdbcTemplate jdbc;

    public BakjiConfirmationFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(long spotId, long memberId) {
        insert(spotId, memberId, null);
    }

    public void insert(long spotId, long memberId, Instant createdAt) {
        jdbc.update(
                "INSERT INTO bakji_confirmation (spot_id, member_id, created_at) VALUES (?, ?, COALESCE(?, NOW(6)))",
                spotId,
                memberId,
                createdAt == null ? null : Timestamp.from(createdAt));
    }
}

package com.moewadeul.common.testsupport;

import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;

public class IdentityVerificationFixture {

    private static final int ADULT_BIRTH_YEAR = 2007;

    private final JdbcTemplate jdbc;

    public IdentityVerificationFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void verify(long memberId, Instant at) {
        verify(memberId, ADULT_BIRTH_YEAR, "MALE", at);
    }

    public void verify(long memberId, int birthYear, String gender, Instant at) {
        Timestamp time = Timestamp.from(at);
        jdbc.update(
                "INSERT INTO identity_verification (member_id, birth_year, gender, ci_hash, provider, verified_at,"
                        + " created_at, updated_at) VALUES (?, ?, ?, ?, 'FAKE', ?, ?, ?)",
                memberId,
                birthYear,
                gender,
                "%064d".formatted(memberId),
                time,
                time,
                time);
    }
}

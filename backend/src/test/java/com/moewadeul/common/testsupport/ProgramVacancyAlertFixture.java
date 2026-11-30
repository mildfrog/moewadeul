package com.moewadeul.common.testsupport;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

public class ProgramVacancyAlertFixture {

    private static final String INSERT =
            "INSERT INTO program_vacancy_alert (program_id, member_id, created_at) VALUES (?, ?, ?)";

    private final JdbcTemplate jdbc;

    public ProgramVacancyAlertFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(long programId, long memberId) {
        jdbc.update(INSERT, programId, memberId, utc(MutableClock.DEFAULT_INSTANT));
    }

    public void insertAll(long programId, List<Long> memberIds) {
        LocalDateTime createdAt = utc(MutableClock.DEFAULT_INSTANT);
        jdbc.batchUpdate(
                INSERT,
                memberIds.stream()
                        .map(memberId -> new Object[] {programId, memberId, createdAt})
                        .toList());
    }

    private static LocalDateTime utc(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}

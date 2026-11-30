package com.moewadeul.common.testsupport;

import java.sql.Timestamp;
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
        jdbc.update(INSERT, programId, memberId, Timestamp.from(MutableClock.DEFAULT_INSTANT));
    }

    public void insertAll(long programId, List<Long> memberIds) {
        Timestamp createdAt = Timestamp.from(MutableClock.DEFAULT_INSTANT);
        jdbc.batchUpdate(
                INSERT,
                memberIds.stream()
                        .map(memberId -> new Object[] {programId, memberId, createdAt})
                        .toList());
    }
}

package com.moewadeul.common.testsupport;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

public class ProgramFixture {

    private static final String INSERT =
            "INSERT INTO program (title, description, spot_id, location_text, start_at, end_at, capacity, fee,"
                    + " apply_open_at, apply_close_at, payment_deadline_minutes, overnight, status, created_by,"
                    + " created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,"
                    + " COALESCE(?, NOW(6)), COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public ProgramFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewProgram aProgram(long createdBy) {
        return new NewProgram(createdBy);
    }

    public long insert(NewProgram program) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(
                connection -> {
                    PreparedStatement statement = connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS);
                    bind(statement, program);
                    return statement;
                },
                keyHolder);
        return keyHolder.getKey().longValue();
    }

    private static void bind(PreparedStatement statement, NewProgram program) throws SQLException {
        statement.setString(1, program.title);
        statement.setString(2, program.description);
        if (program.spotId == null) {
            statement.setNull(3, Types.BIGINT);
        } else {
            statement.setLong(3, program.spotId);
        }
        statement.setString(4, program.locationText);
        statement.setObject(5, utc(program.startAt));
        statement.setObject(6, utc(program.endAt));
        statement.setInt(7, program.capacity);
        statement.setInt(8, program.fee);
        statement.setObject(9, utc(program.applyOpenAt));
        statement.setObject(10, utc(program.applyCloseAt));
        statement.setInt(11, program.paymentDeadlineMinutes);
        statement.setBoolean(12, program.overnight);
        statement.setString(13, program.status);
        statement.setLong(14, program.createdBy);
        LocalDateTime createdAt = program.createdAt == null ? null : utc(program.createdAt);
        statement.setObject(15, createdAt);
        statement.setObject(16, createdAt);
    }

    public static final class NewProgram {

        private final long createdBy;
        private String title = "가을 백패킹";
        private String description = "설명";
        private Long spotId;
        private String locationText = "설악산 입구";
        private Instant startAt = MutableClock.DEFAULT_INSTANT.plus(Duration.ofDays(7));
        private Instant endAt = MutableClock.DEFAULT_INSTANT.plus(Duration.ofDays(8));
        private int capacity = 5;
        private int fee = 30000;
        private Instant applyOpenAt = MutableClock.DEFAULT_INSTANT.minus(Duration.ofHours(1));
        private Instant applyCloseAt = MutableClock.DEFAULT_INSTANT.plus(Duration.ofDays(5));
        private int paymentDeadlineMinutes = 15;
        private boolean overnight;
        private String status = "SCHEDULED";
        private Instant createdAt;

        private NewProgram(long createdBy) {
            this.createdBy = createdBy;
        }

        public NewProgram title(String title) {
            this.title = title;
            return this;
        }

        public NewProgram spotId(Long spotId) {
            this.spotId = spotId;
            return this;
        }

        public NewProgram locationText(String locationText) {
            this.locationText = locationText;
            return this;
        }

        public NewProgram period(Instant startAt, Instant endAt) {
            this.startAt = startAt;
            this.endAt = endAt;
            return this;
        }

        public NewProgram capacity(int capacity) {
            this.capacity = capacity;
            return this;
        }

        public NewProgram applyPeriod(Instant applyOpenAt, Instant applyCloseAt) {
            this.applyOpenAt = applyOpenAt;
            this.applyCloseAt = applyCloseAt;
            return this;
        }

        public NewProgram overnight(boolean overnight) {
            this.overnight = overnight;
            return this;
        }

        public NewProgram status(String status) {
            this.status = status;
            return this;
        }

        public NewProgram createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }
    }

    private static LocalDateTime utc(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}

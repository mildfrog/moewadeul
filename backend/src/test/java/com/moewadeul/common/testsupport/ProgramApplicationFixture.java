package com.moewadeul.common.testsupport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

public class ProgramApplicationFixture {

    private static final String INSERT =
            "INSERT INTO program_application (program_id, member_id, status, payment_due_at, created_at, updated_at)"
                    + " VALUES (?, ?, ?, ?, ?, ?)";

    private final JdbcTemplate jdbc;

    public ProgramApplicationFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewApplication anApplication(long programId, long memberId) {
        return new NewApplication(programId, memberId);
    }

    public long insert(NewApplication application) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(
                connection -> {
                    PreparedStatement statement = connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS);
                    bind(statement, application);
                    return statement;
                },
                keyHolder);
        return keyHolder.getKey().longValue();
    }

    public void insert(Connection connection, NewApplication application) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT)) {
            bind(statement, application);
            statement.executeUpdate();
        }
    }

    public void insertAll(List<NewApplication> applications) {
        jdbc.batchUpdate(INSERT, applications, applications.size(), ProgramApplicationFixture::bind);
    }

    private static void bind(PreparedStatement statement, NewApplication application) throws SQLException {
        statement.setLong(1, application.programId);
        statement.setLong(2, application.memberId);
        statement.setString(3, application.status);
        statement.setObject(4, utc(application.paymentDueAt));
        statement.setObject(5, utc(application.createdAt));
        statement.setObject(6, utc(application.createdAt));
    }

    public static final class NewApplication {

        private final long programId;
        private final long memberId;
        private String status = "PENDING_PAYMENT";
        private Instant paymentDueAt = MutableClock.DEFAULT_INSTANT.plus(Duration.ofMinutes(15));
        private Instant createdAt = MutableClock.DEFAULT_INSTANT;

        private NewApplication(long programId, long memberId) {
            this.programId = programId;
            this.memberId = memberId;
        }

        public NewApplication status(String status) {
            this.status = status;
            return this;
        }

        public NewApplication paymentDueAt(Instant paymentDueAt) {
            this.paymentDueAt = paymentDueAt;
            return this;
        }

        public NewApplication createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }
    }

    private static LocalDateTime utc(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}

package com.moewadeul.common.testsupport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.jdbc.core.JdbcTemplate;

public class PaymentFixture {

    private static final String INSERT =
            "INSERT INTO payment (program_application_id, amount, status, paid_at, created_at, updated_at)"
                    + " VALUES (?, ?, ?, ?, ?, ?)";

    private final JdbcTemplate jdbc;

    public PaymentFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewPayment aPayment(long applicationId) {
        return new NewPayment(applicationId);
    }

    public void insert(NewPayment payment) {
        LocalDateTime at = utc(payment.at);
        jdbc.update(INSERT, payment.applicationId, payment.amount, payment.status, at, at, at);
    }

    public void insert(Connection connection, NewPayment payment) throws SQLException {
        LocalDateTime at = utc(payment.at);
        try (PreparedStatement statement = connection.prepareStatement(INSERT)) {
            statement.setLong(1, payment.applicationId);
            statement.setInt(2, payment.amount);
            statement.setString(3, payment.status);
            statement.setObject(4, at);
            statement.setObject(5, at);
            statement.setObject(6, at);
            statement.executeUpdate();
        }
    }

    public static final class NewPayment {

        private final long applicationId;
        private int amount = 30000;
        private String status = "PAID";
        private Instant at = MutableClock.DEFAULT_INSTANT;

        private NewPayment(long applicationId) {
            this.applicationId = applicationId;
        }

        public NewPayment status(String status) {
            this.status = status;
            return this;
        }

        public NewPayment at(Instant at) {
            this.at = at;
            return this;
        }
    }

    private static LocalDateTime utc(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}

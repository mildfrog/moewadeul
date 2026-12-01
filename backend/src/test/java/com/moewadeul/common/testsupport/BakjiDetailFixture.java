package com.moewadeul.common.testsupport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.jdbc.core.JdbcTemplate;

public class BakjiDetailFixture {

    private static final String INSERT =
            "INSERT INTO bakji_detail (spot_id, reporter_id, description, has_water, has_toilet, signal_level,"
                    + " created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, COALESCE(?, NOW(6)), COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public BakjiDetailFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewBakjiDetail aBakjiDetail(long spotId, long reporterId) {
        return new NewBakjiDetail(spotId, reporterId);
    }

    public void insert(NewBakjiDetail detail) {
        jdbc.update(connection -> prepare(connection, detail));
    }

    public int insert(Connection connection, NewBakjiDetail detail) throws SQLException {
        try (PreparedStatement statement = prepare(connection, detail)) {
            return statement.executeUpdate();
        }
    }

    private static PreparedStatement prepare(Connection connection, NewBakjiDetail detail) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(INSERT);
        statement.setLong(1, detail.spotId);
        statement.setLong(2, detail.reporterId);
        statement.setString(3, detail.description);
        statement.setBoolean(4, detail.hasWater);
        statement.setBoolean(5, detail.hasToilet);
        statement.setString(6, detail.signalLevel);
        statement.setObject(7, utc(detail.createdAt));
        statement.setObject(8, utc(detail.updatedAt != null ? detail.updatedAt : detail.createdAt));
        return statement;
    }

    private static LocalDateTime utc(Instant instant) {
        return instant == null ? null : LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    public static final class NewBakjiDetail {

        private final long spotId;
        private final long reporterId;
        private String description;
        private boolean hasWater;
        private boolean hasToilet;
        private String signalLevel;
        private Instant createdAt;
        private Instant updatedAt;

        private NewBakjiDetail(long spotId, long reporterId) {
            this.spotId = spotId;
            this.reporterId = reporterId;
        }

        public NewBakjiDetail description(String description) {
            this.description = description;
            return this;
        }

        public NewBakjiDetail hasWater(boolean hasWater) {
            this.hasWater = hasWater;
            return this;
        }

        public NewBakjiDetail hasToilet(boolean hasToilet) {
            this.hasToilet = hasToilet;
            return this;
        }

        public NewBakjiDetail signalLevel(String signalLevel) {
            this.signalLevel = signalLevel;
            return this;
        }

        public NewBakjiDetail createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public NewBakjiDetail updatedAt(Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }
    }
}

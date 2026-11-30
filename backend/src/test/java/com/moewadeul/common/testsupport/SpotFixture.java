package com.moewadeul.common.testsupport;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

public class SpotFixture {

    private static final int COLUMNS = 10;
    private static final int INSERT_CHUNK = 500;
    private static final String INSERT_PREFIX =
            "INSERT INTO spot (type, name, location, address, weather_nx, weather_ny, park_warning,"
                    + " protected_area_id, status, created_at, updated_at) VALUES ";
    private static final String ROW =
            "(?, ?, ST_GeomFromText(?, ?), ?, 60, 127, ?, ?, ?, COALESCE(?, NOW(6)), COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public SpotFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewSpot aSpot() {
        return new NewSpot();
    }

    public long insert() {
        return insert(aSpot());
    }

    public long insert(NewSpot spot) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> prepare(connection, spot), keyHolder);
        return keyHolder.getKey().longValue();
    }

    public long insert(Connection connection, NewSpot spot) throws SQLException {
        try (PreparedStatement statement = prepare(connection, spot)) {
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    public void insertAll(List<NewSpot> spots) {
        for (int from = 0; from < spots.size(); from += INSERT_CHUNK) {
            List<NewSpot> chunk = spots.subList(from, Math.min(from + INSERT_CHUNK, spots.size()));
            String sql = INSERT_PREFIX + String.join(", ", Collections.nCopies(chunk.size(), ROW));
            jdbc.update(sql, statement -> {
                for (int i = 0; i < chunk.size(); i++) {
                    bind(statement, chunk.get(i), i * COLUMNS);
                }
            });
        }
    }

    private static PreparedStatement prepare(Connection connection, NewSpot spot) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(INSERT_PREFIX + ROW, Statement.RETURN_GENERATED_KEYS);
        bind(statement, spot, 0);
        return statement;
    }

    private static void bind(PreparedStatement statement, NewSpot spot, int offset) throws SQLException {
        statement.setString(offset + 1, spot.type);
        statement.setString(offset + 2, spot.name == null ? TestSequence.unique("장소") : spot.name);
        statement.setString(offset + 3, spot.locationWkt());
        statement.setInt(offset + 4, spot.srid);
        statement.setString(offset + 5, spot.address);
        statement.setBoolean(offset + 6, spot.parkWarning);
        if (spot.protectedAreaId == null) {
            statement.setNull(offset + 7, Types.BIGINT);
        } else {
            statement.setLong(offset + 7, spot.protectedAreaId);
        }
        statement.setString(offset + 8, spot.status);
        Timestamp createdAt = spot.createdAt == null ? null : Timestamp.from(spot.createdAt);
        Instant updated = spot.updatedAt != null ? spot.updatedAt : spot.createdAt;
        statement.setTimestamp(offset + 9, createdAt);
        statement.setTimestamp(offset + 10, updated == null ? null : Timestamp.from(updated));
    }

    public static final class NewSpot {

        private String type = "BAKJI";
        private String name;
        private double latitude = 37.25;
        private double longitude = 127.25;
        private String address;
        private boolean parkWarning;
        private Long protectedAreaId;
        private String status = "ACTIVE";
        private Instant createdAt;
        private Instant updatedAt;
        private String rawWkt;
        private boolean withoutLocation;
        private int srid = 4326;

        private NewSpot() {}

        public NewSpot type(String type) {
            this.type = type;
            return this;
        }

        public NewSpot name(String name) {
            this.name = name;
            return this;
        }

        public NewSpot at(double latitude, double longitude) {
            this.latitude = latitude;
            this.longitude = longitude;
            return this;
        }

        public NewSpot address(String address) {
            this.address = address;
            return this;
        }

        public NewSpot parkWarning(boolean parkWarning) {
            this.parkWarning = parkWarning;
            return this;
        }

        public NewSpot protectedAreaId(long protectedAreaId) {
            this.protectedAreaId = protectedAreaId;
            return this;
        }

        public NewSpot status(String status) {
            this.status = status;
            return this;
        }

        public NewSpot createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public NewSpot updatedAt(Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public NewSpot locationWkt(String wkt, int srid) {
            this.rawWkt = wkt;
            this.srid = srid;
            return this;
        }

        public NewSpot withoutLocation() {
            this.withoutLocation = true;
            return this;
        }

        private String locationWkt() {
            if (withoutLocation) {
                return null;
            }
            if (rawWkt != null) {
                return rawWkt;
            }
            return "POINT(" + BigDecimal.valueOf(latitude).toPlainString() + " "
                    + BigDecimal.valueOf(longitude).toPlainString() + ")";
        }
    }
}

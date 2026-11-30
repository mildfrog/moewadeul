package com.moewadeul.common.testsupport;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

public class BasecampFixture {

    private static final int COLUMNS = 18;
    private static final int INSERT_CHUNK = 500;
    private static final String INSERT_PREFIX =
            "INSERT INTO basecamp (leader_id, spot_id, title, description, start_date, end_date, capacity, status,"
                    + " closed_reason, min_trust_level, age_group_min, age_group_max, same_gender_only,"
                    + " required_gender, contact_info, completed_at, created_at, updated_at) VALUES ";
    private static final String ROW =
            "(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?," + " COALESCE(?, NOW(6)), COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public BasecampFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewBasecamp aBasecamp(long leaderId, long spotId) {
        return new NewBasecamp(leaderId, spotId);
    }

    public long insert(NewBasecamp basecamp) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(
                connection -> {
                    PreparedStatement statement =
                            connection.prepareStatement(INSERT_PREFIX + ROW, Statement.RETURN_GENERATED_KEYS);
                    bind(statement, basecamp, 0);
                    return statement;
                },
                keyHolder);
        return keyHolder.getKey().longValue();
    }

    public void insertAll(List<NewBasecamp> basecamps) {
        for (int from = 0; from < basecamps.size(); from += INSERT_CHUNK) {
            List<NewBasecamp> chunk = basecamps.subList(from, Math.min(from + INSERT_CHUNK, basecamps.size()));
            String sql = INSERT_PREFIX + String.join(", ", Collections.nCopies(chunk.size(), ROW));
            jdbc.update(sql, statement -> {
                for (int i = 0; i < chunk.size(); i++) {
                    bind(statement, chunk.get(i), i * COLUMNS);
                }
            });
        }
    }

    public void insertMember(long basecampId, long memberId, String role, String status, Instant at) {
        insertMember(basecampId, memberId, role, status, at, "ACTIVE".equals(status) ? null : at);
    }

    public void insertMember(
            long basecampId, long memberId, String role, String status, Instant joinedAt, Instant leftAt) {
        insertMember(basecampId, memberId, role, status, joinedAt, leftAt, false);
    }

    public void insertMember(
            long basecampId,
            long memberId,
            String role,
            String status,
            Instant joinedAt,
            Instant leftAt,
            boolean earlyLeave) {
        jdbc.update(
                "INSERT INTO basecamp_member (basecamp_id, member_id, role, status, joined_at, left_at, early_leave,"
                        + " created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                basecampId,
                memberId,
                role,
                status,
                timestamp(joinedAt),
                timestamp(leftAt),
                earlyLeave,
                timestamp(joinedAt),
                timestamp(joinedAt));
    }

    public long insertApplication(long basecampId, long applicantId, String status, Instant at) {
        Timestamp time = Timestamp.from(at);
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(
                connection -> {
                    PreparedStatement statement = connection.prepareStatement(
                            "INSERT INTO basecamp_application (basecamp_id, applicant_id, status, applied_at,"
                                    + " created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?)",
                            Statement.RETURN_GENERATED_KEYS);
                    statement.setLong(1, basecampId);
                    statement.setLong(2, applicantId);
                    statement.setString(3, status);
                    statement.setTimestamp(4, time);
                    statement.setTimestamp(5, time);
                    statement.setTimestamp(6, time);
                    return statement;
                },
                keyHolder);
        return keyHolder.getKey().longValue();
    }

    private static void bind(PreparedStatement statement, NewBasecamp basecamp, int offset) throws SQLException {
        LocalDate endDate = basecamp.endDate != null ? basecamp.endDate : basecamp.startDate.plusDays(2);
        statement.setLong(offset + 1, basecamp.leaderId);
        statement.setLong(offset + 2, basecamp.spotId);
        statement.setString(offset + 3, basecamp.title);
        statement.setString(offset + 4, basecamp.description);
        statement.setObject(offset + 5, basecamp.startDate);
        statement.setObject(offset + 6, endDate);
        statement.setInt(offset + 7, basecamp.capacity);
        statement.setString(offset + 8, basecamp.status);
        statement.setString(offset + 9, basecamp.closedReason);
        statement.setObject(offset + 10, basecamp.minTrustLevel);
        statement.setObject(offset + 11, basecamp.ageGroupMin);
        statement.setObject(offset + 12, basecamp.ageGroupMax);
        statement.setBoolean(offset + 13, basecamp.sameGenderOnly);
        statement.setString(offset + 14, basecamp.requiredGender);
        statement.setString(offset + 15, basecamp.contactInfo);
        statement.setTimestamp(offset + 16, timestamp(basecamp.completedAt));
        statement.setTimestamp(offset + 17, timestamp(basecamp.createdAt));
        statement.setTimestamp(offset + 18, timestamp(basecamp.createdAt));
    }

    private static Timestamp timestamp(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }

    public static final class NewBasecamp {

        private final long leaderId;
        private final long spotId;
        private String title = "굴업도 주말 1박";
        private String description = "함께 가요";
        private LocalDate startDate = LocalDate.of(2026, 10, 20);
        private LocalDate endDate;
        private int capacity = 4;
        private String status = "RECRUITING";
        private String closedReason;
        private Integer minTrustLevel;
        private Integer ageGroupMin;
        private Integer ageGroupMax;
        private boolean sameGenderOnly;
        private String requiredGender;
        private String contactInfo;
        private Instant completedAt;
        private Instant createdAt;

        private NewBasecamp(long leaderId, long spotId) {
            this.leaderId = leaderId;
            this.spotId = spotId;
        }

        public NewBasecamp title(String title) {
            this.title = title;
            return this;
        }

        public NewBasecamp description(String description) {
            this.description = description;
            return this;
        }

        public NewBasecamp startDate(LocalDate startDate) {
            this.startDate = startDate;
            return this;
        }

        public NewBasecamp dates(LocalDate startDate, LocalDate endDate) {
            this.startDate = startDate;
            this.endDate = endDate;
            return this;
        }

        public NewBasecamp capacity(int capacity) {
            this.capacity = capacity;
            return this;
        }

        public NewBasecamp status(String status) {
            this.status = status;
            return this;
        }

        public NewBasecamp closedReason(String closedReason) {
            this.closedReason = closedReason;
            return this;
        }

        public NewBasecamp minTrustLevel(Integer minTrustLevel) {
            this.minTrustLevel = minTrustLevel;
            return this;
        }

        public NewBasecamp ageGroup(Integer min, Integer max) {
            this.ageGroupMin = min;
            this.ageGroupMax = max;
            return this;
        }

        public NewBasecamp sameGenderOnly(String requiredGender) {
            this.sameGenderOnly = requiredGender != null;
            this.requiredGender = requiredGender;
            return this;
        }

        public NewBasecamp contactInfo(String contactInfo) {
            this.contactInfo = contactInfo;
            return this;
        }

        public NewBasecamp completedAt(Instant completedAt) {
            this.completedAt = completedAt;
            return this;
        }

        public NewBasecamp createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }
    }
}

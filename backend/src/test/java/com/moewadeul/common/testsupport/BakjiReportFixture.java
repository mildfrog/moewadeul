package com.moewadeul.common.testsupport;

import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;

public class BakjiReportFixture {

    private static final String INSERT = "INSERT INTO bakji_report (spot_id, reporter_id, reason, content,"
            + " created_at, reviewed_at) VALUES (?, ?, ?, ?, COALESCE(?, NOW(6)), ?)";

    private final JdbcTemplate jdbc;

    public BakjiReportFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewBakjiReport aBakjiReport(long spotId, long reporterId) {
        return new NewBakjiReport(spotId, reporterId);
    }

    public void insert(NewBakjiReport report) {
        jdbc.update(
                INSERT,
                report.spotId,
                report.reporterId,
                report.reason,
                report.content,
                timestamp(report.createdAt),
                timestamp(report.reviewedAt));
    }

    private static Timestamp timestamp(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }

    public static final class NewBakjiReport {

        private final long spotId;
        private final long reporterId;
        private String reason = "FALSE_INFO";
        private String content;
        private Instant createdAt;
        private Instant reviewedAt;

        private NewBakjiReport(long spotId, long reporterId) {
            this.spotId = spotId;
            this.reporterId = reporterId;
        }

        public NewBakjiReport reason(String reason) {
            this.reason = reason;
            return this;
        }

        public NewBakjiReport content(String content) {
            this.content = content;
            return this;
        }

        public NewBakjiReport createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public NewBakjiReport reviewedAt(Instant reviewedAt) {
            this.reviewedAt = reviewedAt;
            return this;
        }
    }
}

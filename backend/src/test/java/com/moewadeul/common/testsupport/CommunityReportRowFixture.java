package com.moewadeul.common.testsupport;

import static com.moewadeul.common.testsupport.RowInserts.insertReturningId;
import static com.moewadeul.common.testsupport.RowInserts.utc;

import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;

public class CommunityReportRowFixture {

    private static final String INSERT =
            "INSERT INTO community_report (target_type, target_id, reporter_id, reason, content, reviewed_at,"
                    + " created_at) VALUES (?, ?, ?, ?, ?, ?, COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public CommunityReportRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewCommunityReport aCommunityReport(String targetType, long targetId, long reporterId) {
        return new NewCommunityReport(targetType, targetId, reporterId);
    }

    public long insert(NewCommunityReport report) {
        return insertReturningId(jdbc, INSERT, new Object[] {
            report.targetType,
            report.targetId,
            report.reporterId,
            report.reason,
            report.content,
            utc(report.reviewedAt),
            utc(report.createdAt)
        });
    }

    public static final class NewCommunityReport {

        private final String targetType;
        private final long targetId;
        private final long reporterId;
        private String reason = "OTHER";
        private String content = "신고 내용";
        private Instant reviewedAt;
        private Instant createdAt;

        private NewCommunityReport(String targetType, long targetId, long reporterId) {
            this.targetType = targetType;
            this.targetId = targetId;
            this.reporterId = reporterId;
        }

        public NewCommunityReport reason(String reason) {
            this.reason = reason;
            return this;
        }

        public NewCommunityReport content(String content) {
            this.content = content;
            return this;
        }

        public NewCommunityReport reviewedAt(Instant reviewedAt) {
            this.reviewedAt = reviewedAt;
            return this;
        }

        public NewCommunityReport createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }
    }
}

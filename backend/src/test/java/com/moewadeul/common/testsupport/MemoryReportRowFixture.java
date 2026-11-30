package com.moewadeul.common.testsupport;

import static com.moewadeul.common.testsupport.RowInserts.insertReturningId;
import static com.moewadeul.common.testsupport.RowInserts.utc;

import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;

public class MemoryReportRowFixture {

    private static final String INSERT =
            "INSERT INTO memory_report (memory_id, reporter_id, reason, content, reviewed_at, created_at)"
                    + " VALUES (?, ?, ?, ?, ?, COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public MemoryReportRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewMemoryReport aMemoryReport(long memoryId, long reporterId) {
        return new NewMemoryReport(memoryId, reporterId);
    }

    public long insert(NewMemoryReport report) {
        return insertReturningId(jdbc, INSERT, new Object[] {
            report.memoryId,
            report.reporterId,
            report.reason,
            report.content,
            utc(report.reviewedAt),
            utc(report.createdAt)
        });
    }

    public static final class NewMemoryReport {

        private final long memoryId;
        private final long reporterId;
        private String reason = "OTHER";
        private String content = "신고 내용";
        private Instant reviewedAt;
        private Instant createdAt;

        private NewMemoryReport(long memoryId, long reporterId) {
            this.memoryId = memoryId;
            this.reporterId = reporterId;
        }

        public NewMemoryReport reason(String reason) {
            this.reason = reason;
            return this;
        }

        public NewMemoryReport content(String content) {
            this.content = content;
            return this;
        }

        public NewMemoryReport reviewedAt(Instant reviewedAt) {
            this.reviewedAt = reviewedAt;
            return this;
        }

        public NewMemoryReport createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }
    }
}

package com.moewadeul.common.testsupport;

import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;

public class SyncJobRunFixture {

    private final JdbcTemplate jdbc;

    public SyncJobRunFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewSyncJobRun aSyncJobRun(String jobType) {
        return new NewSyncJobRun(jobType);
    }

    public long insert(NewSyncJobRun run) {
        jdbc.update(
                "INSERT INTO sync_job_run (job_type, status, progress_cursor, processed_count, skipped_count,"
                        + " started_at, finished_at, created_at, updated_at)"
                        + " VALUES (?, ?, ?, ?, 0, COALESCE(?, NOW(6)), ?, COALESCE(?, NOW(6)), COALESCE(?, NOW(6)))",
                run.jobType,
                run.status,
                run.progressCursor,
                run.processedCount,
                timestamp(run.startedAt),
                timestamp(run.finishedAt),
                timestamp(run.createdAt),
                timestamp(run.updatedAt));
        return jdbc.queryForObject("SELECT MAX(id) FROM sync_job_run", Long.class);
    }

    private static Timestamp timestamp(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }

    public static final class NewSyncJobRun {

        private final String jobType;
        private String status = "RUNNING";
        private String progressCursor;
        private int processedCount;
        private Instant startedAt;
        private Instant finishedAt;
        private Instant createdAt;
        private Instant updatedAt;

        private NewSyncJobRun(String jobType) {
            this.jobType = jobType;
        }

        public NewSyncJobRun status(String status) {
            this.status = status;
            return this;
        }

        public NewSyncJobRun progress(String cursor, int processedCount) {
            this.progressCursor = cursor;
            this.processedCount = processedCount;
            return this;
        }

        public NewSyncJobRun startedAt(Instant startedAt) {
            this.startedAt = startedAt;
            return this;
        }

        public NewSyncJobRun finishedAt(Instant finishedAt) {
            this.finishedAt = finishedAt;
            return this;
        }

        public NewSyncJobRun allTimestamps(Instant instant) {
            this.startedAt = instant;
            this.createdAt = instant;
            this.updatedAt = instant;
            return this;
        }
    }
}

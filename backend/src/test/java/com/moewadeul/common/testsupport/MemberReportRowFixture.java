package com.moewadeul.common.testsupport;

import static com.moewadeul.common.testsupport.RowInserts.insertReturningId;
import static com.moewadeul.common.testsupport.RowInserts.utc;

import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;

public class MemberReportRowFixture {

    private static final String INSERT =
            "INSERT INTO member_report (reporter_id, target_member_id, basecamp_id, kind, companion_review_id, type,"
                    + " content, urgent, status, handled_by, handled_at, result_note, created_at, updated_at)"
                    + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, COALESCE(?, NOW(6)), COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public MemberReportRowFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewMemberReport aMemberReport(long reporterId, long targetMemberId, long basecampId) {
        return new NewMemberReport(reporterId, targetMemberId, basecampId);
    }

    public long insert(NewMemberReport report) {
        return insertReturningId(jdbc, INSERT, report.args());
    }

    public static final class NewMemberReport {

        private final long reporterId;
        private final long targetMemberId;
        private final long basecampId;
        private String kind = "MEMBER";
        private Long companionReviewId;
        private String type = "NO_SHOW";
        private String content = "신고 내용";
        private boolean urgent;
        private String status = "RECEIVED";
        private Long handledBy;
        private Instant handledAt;
        private String resultNote;
        private Instant createdAt;

        private NewMemberReport(long reporterId, long targetMemberId, long basecampId) {
            this.reporterId = reporterId;
            this.targetMemberId = targetMemberId;
            this.basecampId = basecampId;
        }

        public NewMemberReport kind(String kind) {
            this.kind = kind;
            return this;
        }

        public NewMemberReport companionReviewId(Long companionReviewId) {
            this.companionReviewId = companionReviewId;
            return this;
        }

        public NewMemberReport type(String type) {
            this.type = type;
            return this;
        }

        public NewMemberReport content(String content) {
            this.content = content;
            return this;
        }

        public NewMemberReport urgent(boolean urgent) {
            this.urgent = urgent;
            return this;
        }

        public NewMemberReport status(String status) {
            this.status = status;
            return this;
        }

        public NewMemberReport handledBy(Long handledBy) {
            this.handledBy = handledBy;
            return this;
        }

        public NewMemberReport handledAt(Instant handledAt) {
            this.handledAt = handledAt;
            return this;
        }

        public NewMemberReport resultNote(String resultNote) {
            this.resultNote = resultNote;
            return this;
        }

        public NewMemberReport createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        private Object[] args() {
            return new Object[] {
                reporterId,
                targetMemberId,
                basecampId,
                kind,
                companionReviewId,
                type,
                content,
                urgent,
                status,
                handledBy,
                utc(handledAt),
                resultNote,
                utc(createdAt),
                utc(createdAt)
            };
        }
    }
}

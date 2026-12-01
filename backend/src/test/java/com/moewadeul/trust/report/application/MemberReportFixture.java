package com.moewadeul.trust.report.application;

import static com.moewadeul.common.testsupport.MemberReportRowFixture.aMemberReport;

import com.moewadeul.common.testsupport.MemberReportRowFixture;
import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;

public final class MemberReportFixture {

    private final JdbcTemplate jdbc;

    public MemberReportFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long insertMemberReport(
            long reporterId, long targetId, long basecampId, String type, String status, Instant createdAt) {
        return insert(reporterId, targetId, basecampId, "MEMBER", null, type, status, createdAt);
    }

    public long insertReviewReport(
            long reporterId, long targetId, long basecampId, long reviewId, String status, Instant createdAt) {
        return insert(reporterId, targetId, basecampId, "REVIEW", reviewId, "INAPPROPRIATE_REVIEW", status, createdAt);
    }

    private long insert(
            long reporterId,
            long targetId,
            long basecampId,
            String kind,
            Long reviewId,
            String type,
            String status,
            Instant createdAt) {
        return new MemberReportRowFixture(jdbc)
                .insert(aMemberReport(reporterId, targetId, basecampId)
                        .kind(kind)
                        .companionReviewId(reviewId)
                        .type(type)
                        .content("신고 내용 " + type)
                        .urgent("HARASSMENT_OR_THREAT".equals(type))
                        .status(status)
                        .createdAt(createdAt));
    }
}

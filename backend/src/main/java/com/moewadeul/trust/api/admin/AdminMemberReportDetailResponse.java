package com.moewadeul.trust.api.admin;

import com.moewadeul.trust.api.admin.AdminMemberReportSummaryResponse.MemberRef;
import com.moewadeul.trust.application.report.AdminMemberReportDetail;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.jspecify.annotations.Nullable;

record AdminMemberReportDetailResponse(
        long reportId,
        String kind,
        String type,
        boolean urgent,
        String status,
        MemberRef reporter,
        MemberRef target,
        long basecampId,
        Instant createdAt,
        String content,
        @Nullable String resultNote,
        @Nullable Long handledBy,
        @Nullable Instant handledAt,
        BasecampResponse basecamp,
        @Nullable CompanionReviewResponse companionReview,
        List<SanctionHistoryResponse> sanctionHistory) {

    public record BasecampResponse(long basecampId, String title, String status, LocalDate startDate) {}

    public record CompanionReviewResponse(
            @Nullable String comment, List<String> tags, boolean rejoinWanted, boolean hidden) {}

    public record SanctionHistoryResponse(
            long sanctionId,
            String type,
            @Nullable Integer level,
            String status,
            String reason,
            Instant startsAt,
            @Nullable Instant endsAt,
            @Nullable Instant liftedAt) {}

    static AdminMemberReportDetailResponse from(AdminMemberReportDetail detail) {
        var summary = detail.summary();
        return new AdminMemberReportDetailResponse(
                summary.reportId(),
                summary.kind(),
                summary.type(),
                summary.urgent(),
                summary.status(),
                new MemberRef(summary.reporterId(), summary.reporterNickname()),
                new MemberRef(summary.targetId(), summary.targetNickname()),
                summary.basecampId(),
                summary.createdAt(),
                detail.content(),
                detail.resultNote(),
                detail.handledBy(),
                detail.handledAt(),
                toBasecamp(detail.basecamp()),
                toReview(detail.companionReview()),
                detail.sanctionHistory().stream()
                        .map(AdminMemberReportDetailResponse::toHistory)
                        .toList());
    }

    private static BasecampResponse toBasecamp(AdminMemberReportDetail.Basecamp basecamp) {
        return new BasecampResponse(basecamp.basecampId(), basecamp.title(), basecamp.status(), basecamp.startDate());
    }

    private static CompanionReviewResponse toReview(AdminMemberReportDetail.Review review) {
        if (review == null) {
            return null;
        }
        return new CompanionReviewResponse(review.comment(), review.tags(), review.rejoinWanted(), review.hidden());
    }

    private static SanctionHistoryResponse toHistory(AdminMemberReportDetail.SanctionHistory history) {
        return new SanctionHistoryResponse(
                history.sanctionId(),
                history.type(),
                history.level(),
                history.status(),
                history.reason(),
                history.startsAt(),
                history.endsAt(),
                history.liftedAt());
    }
}

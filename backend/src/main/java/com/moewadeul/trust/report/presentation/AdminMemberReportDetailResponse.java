package com.moewadeul.trust.report.presentation;

import com.moewadeul.trust.report.application.AdminMemberReportDetailView;
import com.moewadeul.trust.report.presentation.AdminMemberReportSummaryResponse.MemberRef;
import com.moewadeul.trust.sanction.domain.SanctionStatus;
import com.moewadeul.trust.sanction.domain.SanctionType;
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
            SanctionType type,
            @Nullable Integer level,
            SanctionStatus status,
            String reason,
            Instant startsAt,
            @Nullable Instant endsAt,
            @Nullable Instant liftedAt) {}

    static AdminMemberReportDetailResponse from(AdminMemberReportDetailView detail) {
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

    private static BasecampResponse toBasecamp(AdminMemberReportDetailView.Basecamp basecamp) {
        return new BasecampResponse(basecamp.basecampId(), basecamp.title(), basecamp.status(), basecamp.startDate());
    }

    private static CompanionReviewResponse toReview(AdminMemberReportDetailView.Review review) {
        if (review == null) {
            return null;
        }
        return new CompanionReviewResponse(review.comment(), review.tags(), review.rejoinWanted(), review.hidden());
    }

    private static SanctionHistoryResponse toHistory(AdminMemberReportDetailView.SanctionHistory history) {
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

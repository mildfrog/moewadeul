package com.moewadeul.trust.report.application;

import com.moewadeul.trust.sanction.domain.SanctionStatus;
import com.moewadeul.trust.sanction.domain.SanctionType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record AdminMemberReportDetailView(
        AdminMemberReportSummary summary,
        String content,
        String resultNote,
        Long handledBy,
        Instant handledAt,
        Basecamp basecamp,
        Review companionReview,
        List<SanctionHistory> sanctionHistory) {

    public record Basecamp(long basecampId, String title, String status, LocalDate startDate) {}

    public record Review(String comment, List<String> tags, boolean rejoinWanted, boolean hidden) {}

    public record SanctionHistory(
            long sanctionId,
            SanctionType type,
            Integer level,
            SanctionStatus status,
            String reason,
            Instant startsAt,
            Instant endsAt,
            Instant liftedAt) {}
}

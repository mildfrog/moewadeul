package com.moewadeul.moderation.review.domain;

import com.moewadeul.common.module.ModuleApi;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

@ModuleApi
public final class AdminModerationReports {

    private AdminModerationReports() {}

    public record Member(long memberId, String nickname) {}

    public record RecentReport(String reason, @Nullable String content, Instant createdAt) {

        public static List<RecentReport> fromAll(List<com.moewadeul.moderation.review.domain.RecentReport> reports) {
            return reports.stream()
                    .map(report -> new RecentReport(report.reason(), report.content(), report.createdAt()))
                    .toList();
        }
    }
}

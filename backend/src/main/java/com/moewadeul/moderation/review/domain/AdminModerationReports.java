package com.moewadeul.moderation.review.domain;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public final class AdminModerationReports {

    private AdminModerationReports() {}

    @NamedInterface(name = "api", propagate = false)
    public record Member(long memberId, String nickname) {}

    @NamedInterface(name = "api", propagate = false)
    public record RecentReport(String reason, @Nullable String content, Instant createdAt) {

        public static List<RecentReport> fromAll(List<com.moewadeul.moderation.review.domain.RecentReport> reports) {
            return reports.stream()
                    .map(report -> new RecentReport(report.reason(), report.content(), report.createdAt()))
                    .toList();
        }
    }
}

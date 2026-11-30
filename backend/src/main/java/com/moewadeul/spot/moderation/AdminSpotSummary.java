package com.moewadeul.spot.moderation;

import com.moewadeul.common.moderation.RecentReport;
import com.moewadeul.spot.place.SpotStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;

record AdminSpotSummary(
        long spotId,
        String type,
        String name,
        SpotStatus status,
        double lat,
        double lng,
        boolean parkWarning,
        Reporter reporter,
        long reportCount,
        Map<String, Long> reasonCounts,
        List<RecentReport> recentReports,
        Instant statusChangedAt) {

    public record Reporter(long memberId, String nickname) {}
}

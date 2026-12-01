package com.moewadeul.trust.profile.presentation;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.moewadeul.common.profile.TrustLevel;
import com.moewadeul.trust.profile.domain.CompanionRecord;
import com.moewadeul.trust.profile.domain.TrustDetail;
import org.jspecify.annotations.Nullable;

record MyTrustResponse(
        int trustLevel,
        boolean identityVerified,
        @JsonInclude(JsonInclude.Include.NON_NULL) NextLevel nextLevel) {

    private static final TrustLevel MAX_LEVEL = TrustLevel.TRUSTED;

    public static MyTrustResponse from(TrustDetail detail) {
        NextLevel nextLevel = null;
        if (detail.trustLevel() != MAX_LEVEL) {
            nextLevel = new NextLevel(
                    MAX_LEVEL.level(),
                    new Progress(detail.completedCompanions(), CompanionRecord.REQUIRED_COMPLETED_COMPANIONS),
                    new RateProgress(detail.rejoinRate(), CompanionRecord.REQUIRED_REJOIN_PERCENT),
                    new Limit(detail.recentEarlyLeaves(), CompanionRecord.EARLY_LEAVE_LIMIT),
                    detail.noRecentSanction());
        }
        return new MyTrustResponse(detail.trustLevel().level(), detail.identityVerified(), nextLevel);
    }

    public record NextLevel(
            int level,
            Progress completedCompanions,
            RateProgress rejoinRate,
            Limit recentEarlyLeaves,
            boolean noRecentSanction) {}

    public record Progress(int current, int required) {}

    public record RateProgress(@Nullable Integer current, int required) {}

    public record Limit(int current, int limit) {}
}

package com.moewadeul.common.profile;

import java.util.List;

public record TrustDetail(
        boolean identityVerified,
        boolean adult,
        TrustLevel trustLevel,
        int completedCompanions,
        Integer rejoinRate,
        int recentEarlyLeaves,
        boolean noRecentSanction,
        List<String> topTags,
        AgeGroup verifiedAgeGroup,
        Gender verifiedGender) {}

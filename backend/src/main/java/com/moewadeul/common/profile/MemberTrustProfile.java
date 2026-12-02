package com.moewadeul.common.profile;

import java.util.List;

public record MemberTrustProfile(
        long memberId,
        String nickname,
        AgeGroup ageGroup,
        boolean ageGroupVerified,
        Gender gender,
        boolean genderVerified,
        TrustLevel trustLevel,
        int completedCompanions,
        Integer rejoinRate,
        List<String> topTags) {}

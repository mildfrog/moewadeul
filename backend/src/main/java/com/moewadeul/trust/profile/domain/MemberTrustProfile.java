package com.moewadeul.trust.profile.domain;

import com.moewadeul.common.module.ModuleApi;
import com.moewadeul.common.profile.AgeGroup;
import com.moewadeul.common.profile.Gender;
import com.moewadeul.common.profile.TrustLevel;
import java.util.List;

@ModuleApi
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

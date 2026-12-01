package com.moewadeul.trust.profile.presentation;

import com.moewadeul.common.profile.AgeGroup;
import com.moewadeul.common.profile.Gender;
import com.moewadeul.trust.profile.domain.MemberTrustProfile;
import java.util.List;
import org.jspecify.annotations.Nullable;

sealed interface MemberProfileResponse {

    record Anonymous(long memberId, String nickname) implements MemberProfileResponse {}

    record Member(
            long memberId,
            String nickname,
            @Nullable AgeGroup ageGroup,
            boolean ageGroupVerified,
            @Nullable Gender gender,
            boolean genderVerified,
            int trustLevel,
            int completedCompanions,
            CompanionReviewSummary companionReviewSummary)
            implements MemberProfileResponse {

        static Member from(MemberTrustProfile profile) {
            return new Member(
                    profile.memberId(),
                    profile.nickname(),
                    profile.ageGroup(),
                    profile.ageGroupVerified(),
                    profile.gender(),
                    profile.genderVerified(),
                    profile.trustLevel().level(),
                    profile.completedCompanions(),
                    new CompanionReviewSummary(profile.rejoinRate(), profile.topTags()));
        }
    }

    record CompanionReviewSummary(@Nullable Integer rejoinRate, List<String> topTags) {}
}

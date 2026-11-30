package com.moewadeul.trust.api.profile;

import com.moewadeul.common.profile.AgeGroup;
import com.moewadeul.common.profile.Gender;
import com.moewadeul.member.application.profile.MyInfo;
import com.moewadeul.trust.application.profile.TrustSummary;
import org.jspecify.annotations.Nullable;

record MeResponse(
        long memberId,
        String email,
        String nickname,
        String status,
        String role,
        @Nullable AgeGroup selfAgeGroup,
        @Nullable Gender selfGender,
        boolean identityVerified,
        int trustLevel) {

    public static MeResponse of(MyInfo myInfo, TrustSummary trustSummary) {
        return new MeResponse(
                myInfo.memberId(),
                myInfo.email(),
                myInfo.nickname(),
                myInfo.status(),
                myInfo.role(),
                myInfo.selfAgeGroup(),
                myInfo.selfGender(),
                trustSummary.identityVerified(),
                trustSummary.trustLevel().level());
    }

    @Override
    public String toString() {
        return "MeResponse[memberId=" + memberId + ", nickname=" + nickname + ", status=" + status + ", role=" + role
                + ", selfAgeGroup=" + selfAgeGroup + ", selfGender=" + selfGender + ", identityVerified="
                + identityVerified + ", trustLevel=" + trustLevel + "]";
    }
}

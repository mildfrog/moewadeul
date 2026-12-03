package com.moewadeul.trust.profile.application;

import com.moewadeul.basecamp.lifecycle.domain.MemberProfileLookup;
import com.moewadeul.common.profile.MemberTrustProfile;
import com.moewadeul.common.profile.TrustDetail;
import com.moewadeul.member.profile.application.MemberProfileService;
import com.moewadeul.member.profile.domain.MemberProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.modulith.NamedInterface;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@NamedInterface(name = "api", propagate = false)
public class MemberProfileQueryService implements MemberProfileLookup {

    private final MemberProfileService memberProfileService;
    private final TrustSummaryService trustSummaryService;

    public MemberTrustProfile find(long memberId) {
        return merge(memberProfileService.find(memberId));
    }

    @Override
    public MemberTrustProfile findIncludingWithdrawn(long memberId) {
        return merge(memberProfileService.findIncludingWithdrawn(memberId));
    }

    private MemberTrustProfile merge(MemberProfile profile) {
        long memberId = profile.memberId();
        TrustDetail detail = trustSummaryService.detail(memberId);
        return new MemberTrustProfile(
                profile.memberId(),
                profile.nickname(),
                firstNonNull(detail.verifiedAgeGroup(), profile.selfAgeGroup()),
                detail.verifiedAgeGroup() != null,
                firstNonNull(detail.verifiedGender(), profile.selfGender()),
                detail.verifiedGender() != null,
                detail.trustLevel(),
                detail.completedCompanions(),
                detail.rejoinRate(),
                detail.topTags());
    }

    private static <T> T firstNonNull(T verified, T selfReported) {
        if (verified != null) {
            return verified;
        }
        return selfReported;
    }
}

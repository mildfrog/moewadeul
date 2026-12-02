package com.moewadeul.basecamp.query.domain;

import com.moewadeul.basecamp.query.domain.JoinEligibilityPolicy.Applicant;
import com.moewadeul.trust.profile.domain.TrustDetail;

public final class JoinApplicants {

    private JoinApplicants() {}

    public static Applicant from(TrustDetail trust) {
        return new Applicant(trust.trustLevel(), trust.verifiedAgeGroup(), trust.verifiedGender());
    }
}

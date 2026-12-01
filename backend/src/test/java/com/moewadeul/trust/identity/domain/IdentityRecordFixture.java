package com.moewadeul.trust.identity.domain;

import com.moewadeul.common.profile.Gender;
import java.time.Instant;

public final class IdentityRecordFixture {

    private IdentityRecordFixture() {}

    public static IdentityVerification verified(long memberId, int birthYear, Gender gender, Instant at) {
        return IdentityVerification.verify(
                memberId,
                new VerifiedIdentity("ci", birthYear, gender),
                new CiHash("b".repeat(64)),
                IdentityProviderType.FAKE,
                at);
    }
}

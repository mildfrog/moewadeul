package com.moewadeul.trust.identity.application;

import com.moewadeul.common.profile.Gender;

public class IdentityVerifyFixture {

    private final IdentityVerificationService service;

    IdentityVerifyFixture(IdentityVerificationService service) {
        this.service = service;
    }

    public boolean verify(long memberId, int birthYear, Gender gender, String ci) {
        return service.verify(memberId, new IdentityVerifyCommand(birthYear, gender, ci))
                .identityVerified();
    }
}

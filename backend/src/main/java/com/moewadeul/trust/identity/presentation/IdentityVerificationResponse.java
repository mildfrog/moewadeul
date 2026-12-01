package com.moewadeul.trust.identity.presentation;

import com.moewadeul.trust.identity.application.IdentityVerificationResult;

record IdentityVerificationResponse(boolean identityVerified, boolean adult, int trustLevel) {

    static IdentityVerificationResponse from(IdentityVerificationResult result) {
        return new IdentityVerificationResponse(
                result.identityVerified(), result.adult(), result.trustLevel().level());
    }
}

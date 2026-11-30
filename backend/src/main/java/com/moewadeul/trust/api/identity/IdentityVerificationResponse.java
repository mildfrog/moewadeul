package com.moewadeul.trust.api.identity;

import com.moewadeul.trust.application.identity.IdentityVerificationResult;

record IdentityVerificationResponse(boolean identityVerified, boolean adult, int trustLevel) {

    static IdentityVerificationResponse from(IdentityVerificationResult result) {
        return new IdentityVerificationResponse(
                result.identityVerified(), result.adult(), result.trustLevel().level());
    }
}

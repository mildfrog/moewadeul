package com.moewadeul.trust.identity.application;

import com.moewadeul.common.profile.TrustLevel;

public record IdentityVerificationResult(boolean identityVerified, boolean adult, TrustLevel trustLevel) {}

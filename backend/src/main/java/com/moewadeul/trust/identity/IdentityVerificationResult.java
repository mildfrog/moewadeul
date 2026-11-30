package com.moewadeul.trust.identity;

import com.moewadeul.common.profile.TrustLevel;

public record IdentityVerificationResult(boolean identityVerified, boolean adult, TrustLevel trustLevel) {}

package com.moewadeul.trust.identity;

import com.moewadeul.common.profile.TrustLevel;

record IdentityVerificationResult(boolean identityVerified, boolean adult, TrustLevel trustLevel) {}

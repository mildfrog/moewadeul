package com.moewadeul.trust.identity;

interface IdentityProvider {

    VerifiedIdentity verify(IdentityClaim claim);

    IdentityProviderType type();
}

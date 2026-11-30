package com.moewadeul.trust.identity;

public interface IdentityProvider {

    VerifiedIdentity verify(IdentityClaim claim);

    IdentityProviderType type();
}

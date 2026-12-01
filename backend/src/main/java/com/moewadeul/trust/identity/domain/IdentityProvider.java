package com.moewadeul.trust.identity.domain;

public interface IdentityProvider {

    VerifiedIdentity verify(IdentityClaim claim);

    IdentityProviderType type();
}

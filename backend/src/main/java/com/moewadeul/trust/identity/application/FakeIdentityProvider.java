package com.moewadeul.trust.identity.application;

import com.moewadeul.trust.identity.domain.IdentityClaim;
import com.moewadeul.trust.identity.domain.IdentityProvider;
import com.moewadeul.trust.identity.domain.IdentityProviderType;
import com.moewadeul.trust.identity.domain.VerifiedIdentity;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "moewadeul.identity.fake-provider",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true)
class FakeIdentityProvider implements IdentityProvider {

    private static final String CI_SEED_PREFIX = "moewadeul-fake-ci:";

    @Override
    public VerifiedIdentity verify(IdentityClaim claim) {
        return new VerifiedIdentity(deriveCi(claim.demoIdentityKey()), claim.birthYear(), claim.gender());
    }

    @Override
    public IdentityProviderType type() {
        return IdentityProviderType.FAKE;
    }

    private static String deriveCi(String demoIdentityKey) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((CI_SEED_PREFIX + demoIdentityKey).getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("JVM이 SHA-256을 지원하지 않습니다.", e);
        }
    }
}

package com.moewadeul.trust.identity.domain;

import java.util.Optional;

public interface IdentityVerificationRepository {

    Optional<IdentityVerification> findByMemberId(long memberId);

    boolean existsByMemberId(long memberId);

    boolean existsByCiHash(CiHash ciHash);
}

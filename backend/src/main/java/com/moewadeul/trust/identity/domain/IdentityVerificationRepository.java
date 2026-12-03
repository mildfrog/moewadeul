package com.moewadeul.trust.identity.domain;

import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface IdentityVerificationRepository extends Repository<IdentityVerification, Long> {

    Optional<IdentityVerification> findByMemberId(long memberId);

    boolean existsByMemberId(long memberId);

    boolean existsByCiHash(CiHash ciHash);
}

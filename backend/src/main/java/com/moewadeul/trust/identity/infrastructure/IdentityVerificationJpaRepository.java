package com.moewadeul.trust.identity.infrastructure;

import com.moewadeul.trust.identity.domain.CiHash;
import com.moewadeul.trust.identity.domain.IdentityVerification;
import com.moewadeul.trust.identity.domain.IdentityVerificationRepository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface IdentityVerificationJpaRepository
        extends JpaRepository<IdentityVerification, Long>, IdentityVerificationRepository {

    @Override
    Optional<IdentityVerification> findByMemberId(long memberId);

    @Override
    boolean existsByMemberId(long memberId);

    @Override
    boolean existsByCiHash(CiHash ciHash);
}

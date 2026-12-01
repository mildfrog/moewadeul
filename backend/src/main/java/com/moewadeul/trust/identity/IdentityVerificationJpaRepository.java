package com.moewadeul.trust.identity;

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

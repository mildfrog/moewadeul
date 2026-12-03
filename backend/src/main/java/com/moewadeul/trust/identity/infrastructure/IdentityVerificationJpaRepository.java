package com.moewadeul.trust.identity.infrastructure;

import com.moewadeul.trust.identity.domain.IdentityVerification;
import com.moewadeul.trust.identity.domain.IdentityVerificationRepository;
import org.springframework.data.jpa.repository.JpaRepository;

interface IdentityVerificationJpaRepository
        extends JpaRepository<IdentityVerification, Long>, IdentityVerificationRepository {}

package com.moewadeul.member.signup.infrastructure;

import com.moewadeul.member.signup.domain.AdminDisposableEmailDomain;
import com.moewadeul.member.signup.domain.AdminDisposableEmailDomainRepository;
import org.springframework.data.jpa.repository.JpaRepository;

interface AdminDisposableEmailDomainJpaRepository
        extends JpaRepository<AdminDisposableEmailDomain, Long>, AdminDisposableEmailDomainRepository {}

package com.moewadeul.member.signup;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface AdminDisposableEmailDomainJpaRepository
        extends JpaRepository<AdminDisposableEmailDomain, Long>, AdminDisposableEmailDomainRepository {

    @Override
    AdminDisposableEmailDomain save(AdminDisposableEmailDomain domain);

    @Override
    Optional<AdminDisposableEmailDomain> findById(Long id);

    @Override
    void delete(AdminDisposableEmailDomain domain);
}

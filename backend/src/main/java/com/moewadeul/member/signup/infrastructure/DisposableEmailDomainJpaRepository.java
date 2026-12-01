package com.moewadeul.member.signup.infrastructure;

import com.moewadeul.member.signup.domain.DisposableEmailDomain;
import com.moewadeul.member.signup.domain.DisposableEmailDomainRepository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DisposableEmailDomainJpaRepository
        extends JpaRepository<DisposableEmailDomain, String>, DisposableEmailDomainRepository {

    @Override
    DisposableEmailDomain save(DisposableEmailDomain domain);

    @Override
    Optional<DisposableEmailDomain> findById(String domain);
}

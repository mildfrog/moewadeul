package com.moewadeul.member.signup.domain;

import java.util.Collection;
import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface DisposableEmailDomainRepository extends Repository<DisposableEmailDomain, String> {

    boolean existsByDomainIn(Collection<String> domains);

    DisposableEmailDomain save(DisposableEmailDomain domain);

    Optional<DisposableEmailDomain> findById(String domain);

    long count();
}

package com.moewadeul.member.signup;

import java.util.Collection;
import java.util.Optional;

interface DisposableEmailDomainRepository {

    boolean existsByDomainIn(Collection<String> domains);

    DisposableEmailDomain save(DisposableEmailDomain domain);

    Optional<DisposableEmailDomain> findById(String domain);

    long count();
}

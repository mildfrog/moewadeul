package com.moewadeul.member.signup.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface AdminDisposableEmailDomainRepository extends Repository<AdminDisposableEmailDomain, Long> {

    boolean existsByDomainIn(Collection<String> domains);

    boolean existsByDomain(String domain);

    List<AdminDisposableEmailDomain> findAllByOrderByIdDesc();

    Optional<AdminDisposableEmailDomain> findById(Long id);

    AdminDisposableEmailDomain save(AdminDisposableEmailDomain domain);

    void delete(AdminDisposableEmailDomain domain);
}
